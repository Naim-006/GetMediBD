package com.getmedbd.core.auth;

import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.BuildConfig;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.auth.supabase.SupabaseAuthApi;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels;
import com.getmedbd.core.errors.ErrorMapper;
import com.getmedbd.core.permissions.PermissionManager;
import com.getmedbd.core.session.AccountStatus;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.session.RoleMembership;
import com.getmedbd.core.validation.Validator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import retrofit2.Response;

/**
 * Pure Java network helper performing Supabase GoTrue Auth + PostgREST Access Resolution
 * on a dedicated background executor and dispatching results cleanly onto the UI thread.
 */
final class SupabaseAuthHelper {

    interface DetailedCallback {
        void onResolved(@NonNull AuthResolution resolution);
        void onError(@NonNull String message);
    }

    interface SimpleCallback {
        void onSuccess(@NonNull String message);
        void onError(@NonNull String message);
    }

    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final SupabaseAccessService service = SupabaseAccessService.getInstance();

    void signInAndResolve(
            @NonNull String identifier,
            @NonNull String password,
            @Nullable PortalRole expectedRole,
            @NonNull DetailedCallback callback
    ) {
        executor.execute(() -> {
            try {
                SupabaseAuthApi api = service.api();
                String normalizedEmail = Validator.isValidEmail(identifier) ? Validator.normalizeEmail(identifier) : null;
                String normalizedPhone = normalizedEmail == null ? Validator.normalizeBangladeshE164(identifier) : null;

                if (normalizedEmail == null && normalizedPhone == null) {
                    postError(callback, "Enter a valid email address or +880 mobile number.");
                    return;
                }

                Response<SupabaseAuthModels.AuthResponse> authResp = normalizedEmail != null
                        ? api.signInWithEmail(new SupabaseAuthModels.EmailSignInRequest(normalizedEmail, password)).execute()
                        : api.signInWithPhone(new SupabaseAuthModels.PhoneSignInRequest(normalizedPhone, password)).execute();

                if (!authResp.isSuccessful() || authResp.body() == null || authResp.body().accessToken == null) {
                    SupabaseAccessService.ParsedSupabaseError err = service.parseError(authResp);
                    if ("email_not_confirmed".equals(err.errorCode) && normalizedEmail != null) {
                        postResolved(callback, new AuthResolution(
                                AuthResolution.Outcome.EMAIL_UNVERIFIED, null, expectedRole,
                                AccountStatus.UNVERIFIED, err.userMessage, normalizedEmail, null, null
                        ));
                    } else {
                        postError(callback, err.userMessage);
                    }
                    return;
                }

                AuthResolution res = resolveAuthenticatedSession(authResp.body(), expectedRole, null);
                postResolved(callback, res);
            } catch (Exception e) {
                postError(callback, ErrorMapper.forUnexpectedFailure(e));
            }
        });
    }

    void signUpPublic(
            @NonNull String fullName,
            @NonNull String e164Phone,
            @NonNull String normalizedEmail,
            @NonNull String password,
            @NonNull PortalRole signupPortal,
            @NonNull DetailedCallback callback
    ) {
        executor.execute(() -> {
            try {
                // Public signup strictly limited to Customer, Pharmacy applicant, or Rider applicant
                String portalSlug = "customer";
                if (signupPortal == PortalRole.PHARMACY) portalSlug = "pharmacy";
                else if (signupPortal == PortalRole.RIDER) portalSlug = "rider";

                Map<String, Object> metadata = new HashMap<>();
                metadata.put("full_name", fullName.trim());
                metadata.put("contact_phone_e164", e164Phone);
                metadata.put("signup_portal", portalSlug);

                Response<SupabaseAuthModels.AuthResponse> resp = service.api()
                        .signUp(BuildConfig.AUTH_REDIRECT_URL, new SupabaseAuthModels.SignUpRequest(normalizedEmail, password, metadata))
                        .execute();

                if (!resp.isSuccessful() || resp.body() == null) {
                    postError(callback, service.parseError(resp).userMessage);
                    return;
                }

                SupabaseAuthModels.AuthResponse body = resp.body();

                // Supabase answers 200 with an empty identity list when the email is
                // already registered. Never treat that as a new account.
                if (body.user != null && body.user.identities != null
                        && body.user.identities.isEmpty()) {
                    postError(callback, "This email already has an account. Sign in instead, or use a different email.");
                    return;
                }

                boolean emailConfirmed = body.user != null
                        && body.user.emailConfirmedAt != null
                        && !body.user.emailConfirmedAt.isEmpty();

                if (!emailConfirmed || body.accessToken == null || body.accessToken.isEmpty()) {
                    postResolved(callback, new AuthResolution(
                            AuthResolution.Outcome.EMAIL_UNVERIFIED,
                            null,
                            signupPortal,
                            AccountStatus.UNVERIFIED,
                            "Verify your email address to activate your account.",
                            normalizedEmail,
                            null,
                            null
                    ));
                    return;
                }

                AuthResolution res = resolveAuthenticatedSession(body, signupPortal, null);
                postResolved(callback, res);
            } catch (Exception e) {
                postError(callback, ErrorMapper.forUnexpectedFailure(e));
            }
        });
    }

    void refreshAndResolve(
            @NonNull String refreshToken,
            @Nullable PortalRole preferredRole,
            @NonNull DetailedCallback callback
    ) {
        executor.execute(() -> {
            try {
                Response<SupabaseAuthModels.AuthResponse> resp = service.api()
                        .refreshSession(new SupabaseAuthModels.RefreshTokenRequest(refreshToken))
                        .execute();
                if (!resp.isSuccessful() || resp.body() == null || resp.body().accessToken == null) {
                    postError(callback, ErrorMapper.forExpiredSession());
                    return;
                }
                AuthResolution res = resolveAuthenticatedSession(resp.body(), preferredRole, null);
                postResolved(callback, res);
            } catch (Exception e) {
                postError(callback, ErrorMapper.forUnexpectedFailure(e));
            }
        });
    }

    void resolveAccessToken(
            @NonNull String accessToken,
            @Nullable String refreshToken,
            long expiresInSec,
            @Nullable PortalRole preferredRole,
            @NonNull DetailedCallback callback
    ) {
        executor.execute(() -> {
            try {
                Response<SupabaseAuthModels.UserDto> userResp = service.api()
                        .getCurrentUser(SupabaseAccessService.bearer(accessToken))
                        .execute();
                if (!userResp.isSuccessful() || userResp.body() == null) {
                    postError(callback, service.parseError(userResp).userMessage);
                    return;
                }
                SupabaseAuthModels.AuthResponse synthetic = new SupabaseAuthModels.AuthResponse();
                synthetic.accessToken = accessToken;
                synthetic.refreshToken = refreshToken;
                synthetic.expiresIn = expiresInSec > 0 ? expiresInSec : 3600L;
                synthetic.user = userResp.body();
                AuthResolution res = resolveAuthenticatedSession(synthetic, preferredRole, null);
                postResolved(callback, res);
            } catch (Exception e) {
                postError(callback, ErrorMapper.forUnexpectedFailure(e));
            }
        });
    }

    void verifyMfa(
            @NonNull CurrentSession pendingSession,
            @NonNull String factorId,
            @NonNull String code,
            @NonNull DetailedCallback callback
    ) {
        executor.execute(() -> {
            try {
                String bearer = SupabaseAccessService.bearer(pendingSession.getAccessToken());
                Response<SupabaseAuthModels.MfaChallengeResponse> chalResp = service.api()
                        .createMfaChallenge(bearer, factorId)
                        .execute();
                if (!chalResp.isSuccessful() || chalResp.body() == null) {
                    postError(callback, service.parseError(chalResp).userMessage);
                    return;
                }

                Response<SupabaseAuthModels.AuthResponse> verResp = service.api()
                        .verifyMfaChallenge(bearer, factorId, new SupabaseAuthModels.FactorVerifyRequest(chalResp.body().id, code.trim()))
                        .execute();
                if (!verResp.isSuccessful() || verResp.body() == null || verResp.body().accessToken == null) {
                    postError(callback, service.parseError(verResp).userMessage);
                    return;
                }

                AuthResolution res = resolveAuthenticatedSession(verResp.body(), pendingSession.getRole(), "aal2");
                postResolved(callback, res);
            } catch (Exception e) {
                postError(callback, ErrorMapper.forUnexpectedFailure(e));
            }
        });
    }

    void resendEmailConfirmation(@NonNull String email, @NonNull SimpleCallback callback) {
        executor.execute(() -> {
            try {
                Response<Void> resp = service.api()
                        .resendVerification(new SupabaseAuthModels.ResendRequest("signup", Validator.normalizeEmail(email), null))
                        .execute();
                if (resp.isSuccessful()) {
                    mainHandler.post(() -> callback.onSuccess("Verification email sent. Check your inbox."));
                } else {
                    mainHandler.post(() -> callback.onError(service.parseError(resp).userMessage));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(ErrorMapper.forNetworkFailure(e)));
            }
        });
    }

    void sendPasswordRecovery(@NonNull String email, @NonNull SimpleCallback callback) {
        executor.execute(() -> {
            try {
                Response<Void> resp = service.api()
                        .sendPasswordRecovery(BuildConfig.AUTH_REDIRECT_URL, new SupabaseAuthModels.RecoverRequest(Validator.normalizeEmail(email)))
                        .execute();
                if (resp.isSuccessful()) {
                    mainHandler.post(() -> callback.onSuccess("If an account exists for that email, a reset link has been sent."));
                } else {
                    mainHandler.post(() -> callback.onError(service.parseError(resp).userMessage));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(ErrorMapper.forNetworkFailure(e)));
            }
        });
    }

    void updatePassword(@NonNull String accessToken, @NonNull String newPassword, @NonNull SimpleCallback callback) {
        executor.execute(() -> {
            try {
                SupabaseAuthModels.UpdateUserRequest req = new SupabaseAuthModels.UpdateUserRequest();
                req.password = newPassword;
                Response<SupabaseAuthModels.UserDto> resp = service.api()
                        .updateUser(SupabaseAccessService.bearer(accessToken), req)
                        .execute();
                if (resp.isSuccessful()) {
                    logEventBestEffort(accessToken, "password_changed", null);
                    mainHandler.post(() -> callback.onSuccess("Password updated securely."));
                } else {
                    mainHandler.post(() -> callback.onError(service.parseError(resp).userMessage));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(ErrorMapper.forNetworkFailure(e)));
            }
        });
    }

    void requestEmailChange(@NonNull String accessToken, @NonNull String newEmail, @NonNull SimpleCallback callback) {
        executor.execute(() -> {
            try {
                SupabaseAuthModels.UpdateUserRequest req = new SupabaseAuthModels.UpdateUserRequest();
                req.email = Validator.normalizeEmail(newEmail);
                Response<SupabaseAuthModels.UserDto> resp = service.api()
                        .updateUser(SupabaseAccessService.bearer(accessToken), req)
                        .execute();
                if (resp.isSuccessful()) {
                    logEventBestEffort(accessToken, "email_change_requested", null);
                    mainHandler.post(() -> callback.onSuccess("Confirmation sent to " + Validator.maskEmail(req.email) + "."));
                } else {
                    mainHandler.post(() -> callback.onError(service.parseError(resp).userMessage));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(ErrorMapper.forNetworkFailure(e)));
            }
        });
    }

    void requestPhoneLink(@NonNull String accessToken, @NonNull String e164Phone, @NonNull SimpleCallback callback) {
        executor.execute(() -> {
            try {
                SupabaseAuthModels.UpdateUserRequest req = new SupabaseAuthModels.UpdateUserRequest();
                req.phone = e164Phone;
                Response<SupabaseAuthModels.UserDto> resp = service.api()
                        .updateUser(SupabaseAccessService.bearer(accessToken), req)
                        .execute();
                if (resp.isSuccessful()) {
                    logEventBestEffort(accessToken, "phone_link_requested", null);
                    mainHandler.post(() -> callback.onSuccess("Verification code sent to " + e164Phone + "."));
                } else {
                    mainHandler.post(() -> callback.onError(service.parseError(resp).userMessage));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(ErrorMapper.forNetworkFailure(e)));
            }
        });
    }

    void confirmPhoneLink(@Nullable String accessToken, @NonNull String e164Phone, @NonNull String otpCode, @NonNull SimpleCallback callback) {
        executor.execute(() -> {
            try {
                String authHeader = (accessToken != null && !accessToken.isEmpty())
                        ? SupabaseAccessService.bearer(accessToken)
                        : ("Bearer " + BuildConfig.SUPABASE_ANON_KEY);
                Response<SupabaseAuthModels.AuthResponse> resp = service.api()
                        .verifyOtp(authHeader, new SupabaseAuthModels.VerifyOtpRequest("phone_change", null, e164Phone, otpCode.trim()))
                        .execute();
                if (resp.isSuccessful()) {
                    mainHandler.post(() -> callback.onSuccess("Mobile number verified and linked for sign-in."));
                } else {
                    mainHandler.post(() -> callback.onError(service.parseError(resp).userMessage));
                }
            } catch (Exception e) {
                mainHandler.post(() -> callback.onError(ErrorMapper.forNetworkFailure(e)));
            }
        });
    }

    @Nullable
    CurrentSession refreshTokenSync(@NonNull String refreshToken, @Nullable PortalRole preferredRole) {
        try {
            Response<SupabaseAuthModels.AuthResponse> resp = service.api()
                    .refreshSession(new SupabaseAuthModels.RefreshTokenRequest(refreshToken))
                    .execute();
            if (!resp.isSuccessful() || resp.body() == null || resp.body().accessToken == null) {
                return null;
            }
            AuthResolution res = resolveAuthenticatedSession(resp.body(), preferredRole, null);
            return res.outcome == AuthResolution.Outcome.AUTHORIZED ? res.session : null;
        } catch (Exception e) {
            return null;
        }
    }

    void signOutAsync(@Nullable String accessToken) {
        if (accessToken == null || accessToken.isEmpty() || accessToken.startsWith("tok_")) return;
        executor.execute(() -> {
            try {
                logEventBestEffort(accessToken, "signed_out", null);
                service.api().signOut(SupabaseAccessService.bearer(accessToken)).execute();
            } catch (Exception ignored) {}
        });
    }

    @NonNull
    private AuthResolution resolveAuthenticatedSession(
            @NonNull SupabaseAuthModels.AuthResponse auth,
            @Nullable PortalRole requestedPortal,
            @Nullable String overrideAal
    ) throws Exception {
        String bearer = SupabaseAccessService.bearer(auth.accessToken);
        SupabaseAuthModels.UserDto user = auth.user;
        if (user == null) {
            Response<SupabaseAuthModels.UserDto> uResp = service.api().getCurrentUser(bearer).execute();
            if (uResp.isSuccessful()) user = uResp.body();
        }

        String uid = user != null && user.id != null ? user.id.trim() : "";
        String email = user != null && user.email != null ? user.email : "";
        boolean emailConfirmed = user != null && user.emailConfirmedAt != null && !user.emailConfirmedAt.isEmpty();

        if (uid.isEmpty()) {
            return new AuthResolution(
                    AuthResolution.Outcome.ROLE_DENIED, null, requestedPortal, AccountStatus.RESTRICTED,
                    "Unable to verify this account session. Please try again.", email, null, null
            );
        }

        if (!emailConfirmed) {
            return new AuthResolution(
                    AuthResolution.Outcome.EMAIL_UNVERIFIED, null, requestedPortal,
                    AccountStatus.UNVERIFIED, ErrorMapper.forAccountStatus(AccountStatus.UNVERIFIED),
                    email, null, null
            );
        }

        Response<SupabaseAuthModels.AccessContextResponse> ctxResp = service.api().getMyAccessContext(bearer).execute();
        if (!ctxResp.isSuccessful() || ctxResp.body() == null) {
            // Fallback safe customer denial if registry not initialized yet
            return new AuthResolution(
                    AuthResolution.Outcome.ROLE_DENIED, null, requestedPortal,
                    AccountStatus.RESTRICTED, "Account access profile unavailable. Run Phase 1 SQL setup.",
                    email, null, null
            );
        }

        SupabaseAuthModels.AccessContextResponse ctx = ctxResp.body();
        AccountStatus globalStatus = mapAccountStatus(ctx.accountStatus);
        String fullName = ctx.fullName != null && !ctx.fullName.isEmpty() ? ctx.fullName : email;
        String phone = ctx.phoneE164 != null ? ctx.phoneE164 : "";

        List<RoleMembership> memberships = new ArrayList<>();
        if (ctx.roles != null) {
            for (SupabaseAuthModels.RoleItemDto item : ctx.roles) {
                PortalRole pr = mapPortalRole(item.role);
                if (pr != null) {
                    memberships.add(new RoleMembership(pr, mapRoleStatus(item.status), item.scopedEntityId, item.statusReason));
                }
            }
        }

        if (globalStatus == AccountStatus.UNVERIFIED) {
            return new AuthResolution(
                    AuthResolution.Outcome.EMAIL_UNVERIFIED, null, requestedPortal,
                    globalStatus, ErrorMapper.forAccountStatus(globalStatus), email, null, memberships
            );
        }

        if (globalStatus == AccountStatus.SUSPENDED || globalStatus == AccountStatus.BLOCKED
                || globalStatus == AccountStatus.DEACTIVATED || globalStatus == AccountStatus.RESTRICTED) {
            return new AuthResolution(
                    AuthResolution.Outcome.SUSPENDED_OR_RESTRICTED, null, requestedPortal,
                    globalStatus, ErrorMapper.forAccountStatus(globalStatus), email, null, memberships
            );
        }

        // Match requested portal or choose single active membership
        RoleMembership matched = findMatchingRole(memberships, requestedPortal);
        if (matched == null) {
            if (requestedPortal == null && countActive(memberships) > 1) {
                CurrentSession base = buildSession(uid, fullName, email, phone, memberships.get(0),
                        auth, ctx.phoneVerified, overrideAal != null ? overrideAal : "aal1", memberships);
                return new AuthResolution(
                        AuthResolution.Outcome.MULTI_ROLE_SELECT, base, null,
                        AccountStatus.ACTIVE, "Select workspace to continue.", email, null, memberships
                );
            }
            if (requestedPortal == null && countActive(memberships) == 1) {
                for (RoleMembership rm : memberships) {
                    if (rm.isActive()) { matched = rm; break; }
                }
            }
        }

        if (matched == null) {
            String denialMessage = requestedPortal != null
                    ? ErrorMapper.forPortalCredentialMismatch(requestedPortal)
                    : "No active workspace is available for this account. Please contact support.";
            return new AuthResolution(
                    AuthResolution.Outcome.ROLE_DENIED, null, requestedPortal,
                    AccountStatus.RESTRICTED, denialMessage,
                    email, null, memberships
            );
        }

        if (matched.getStatus() == AccountStatus.PENDING_KYC) {
            CurrentSession pendingSess = buildSession(uid, fullName, email, phone, matched, AccountStatus.PENDING_KYC,
                    auth, ctx.phoneVerified, "aal1", memberships, null);
            return new AuthResolution(
                    AuthResolution.Outcome.PENDING_APPROVAL, pendingSess, matched.getRole(),
                    AccountStatus.PENDING_KYC,
                    matched.getStatusReason() != null ? matched.getStatusReason() : ErrorMapper.forAccountStatus(AccountStatus.PENDING_KYC),
                    email, null, memberships
            );
        }
        if (matched.getStatus() == AccountStatus.ACTION_REQUIRED || matched.getStatus() == AccountStatus.REJECTED) {
            CurrentSession actionSess = buildSession(uid, fullName, email, phone, matched, matched.getStatus(),
                    auth, ctx.phoneVerified, "aal1", memberships, null);
            return new AuthResolution(
                    AuthResolution.Outcome.ACTION_REQUIRED, actionSess, matched.getRole(),
                    matched.getStatus(),
                    matched.getStatusReason() != null ? matched.getStatusReason() : ErrorMapper.forAccountStatus(matched.getStatus()),
                    email, null, memberships
            );
        }
        if (!matched.isActive()) {
            return new AuthResolution(
                    AuthResolution.Outcome.SUSPENDED_OR_RESTRICTED, null, matched.getRole(),
                    matched.getStatus(), ErrorMapper.forAccountStatus(matched.getStatus()),
                    email, null, memberships
            );
        }

        // Admin & SuperAdmin server MFA check
        String aal = overrideAal != null ? overrideAal : "aal1";
        String verifiedTotpId = null;
        if (matched.getRole().isPrivilegedStaff() && !"aal2".equals(aal)) {
            Response<List<SupabaseAuthModels.FactorDto>> facResp = service.api().listFactors(bearer).execute();
            if (facResp.isSuccessful() && facResp.body() != null) {
                for (SupabaseAuthModels.FactorDto f : facResp.body()) {
                    if ("totp".equalsIgnoreCase(f.factorType) && "verified".equalsIgnoreCase(f.status)) {
                        verifiedTotpId = f.id;
                        break;
                    }
                }
            }
            if (verifiedTotpId != null) {
                CurrentSession mfaPending = buildSession(uid, fullName, email, phone, matched,
                        auth, ctx.phoneVerified, "aal1", memberships);
                return new AuthResolution(
                        AuthResolution.Outcome.MFA_REQUIRED, mfaPending, matched.getRole(),
                        AccountStatus.ACTIVE, "Enter your 6-digit authenticator MFA code.",
                        email, verifiedTotpId, memberships
                );
            }
        }

        CurrentSession ready = buildSession(uid, fullName, email, phone, matched, auth, ctx.phoneVerified, aal, memberships, ctx.permissions);
        return AuthResolution.authorized(ready);
    }

    private CurrentSession buildSession(
            String uid, String fullName, String email, String phone,
            RoleMembership activeRole, SupabaseAuthModels.AuthResponse auth,
            boolean phoneVerified, String aal, List<RoleMembership> memberships
    ) {
        return buildSession(uid, fullName, email, phone, activeRole, auth, phoneVerified, aal, memberships, null);
    }

    private CurrentSession buildSession(
            String uid, String fullName, String email, String phone,
            RoleMembership activeRole, SupabaseAuthModels.AuthResponse auth,
            boolean phoneVerified, String aal, List<RoleMembership> memberships,
            @Nullable List<String> serverPermissions
    ) {
        return buildSession(uid, fullName, email, phone, activeRole, AccountStatus.ACTIVE,
                auth, phoneVerified, aal, memberships, serverPermissions);
    }

    private CurrentSession buildSession(
            String uid, String fullName, String email, String phone,
            RoleMembership activeRole, AccountStatus resolvedStatus,
            SupabaseAuthModels.AuthResponse auth,
            boolean phoneVerified, String aal, List<RoleMembership> memberships,
            @Nullable List<String> serverPermissions
    ) {
        long ttlMs = (auth.expiresIn > 0 ? auth.expiresIn : 3600L) * 1000L;
        java.util.Set<String> perms = resolvedStatus.canAccessPortal()
                ? PermissionManager.defaultPermissionsForRole(activeRole.getRole())
                : java.util.Collections.emptySet();
        if (resolvedStatus.canAccessPortal() && serverPermissions != null && !serverPermissions.isEmpty()
                && (activeRole.getRole() == PortalRole.ADMIN || activeRole.getRole() == PortalRole.SUPER_ADMIN)) {
            perms = new java.util.HashSet<>(serverPermissions);
        }
        return new CurrentSession(
                uid,
                fullName,
                email,
                phone,
                activeRole.getRole(),
                resolvedStatus,
                activeRole.getScopedEntityId() != null ? activeRole.getScopedEntityId() : uid,
                perms,
                auth.accessToken,
                System.currentTimeMillis() + ttlMs,
                auth.refreshToken,
                true,
                phoneVerified,
                aal,
                memberships
        );
    }

    private RoleMembership findMatchingRole(List<RoleMembership> memberships, @Nullable PortalRole target) {
        if (target == null) return null;
        for (RoleMembership rm : memberships) {
            if (rm.getRole() == target) return rm;
        }
        return null;
    }

    private int countActive(List<RoleMembership> memberships) {
        int c = 0;
        for (RoleMembership rm : memberships) if (rm.isActive()) c++;
        return c;
    }

    private void logEventBestEffort(String accessToken, String eventType, @Nullable String role) {
        try {
            service.api().logAuthEvent(
                    SupabaseAccessService.bearer(accessToken),
                    new SupabaseAuthModels.LogEventRequest(eventType, role)
            ).execute();
        } catch (Exception ignored) {}
    }

    private AccountStatus mapAccountStatus(@Nullable String raw) {
        if (raw == null) return AccountStatus.UNVERIFIED;
        switch (raw.trim().toLowerCase(Locale.US)) {
            case "active": return AccountStatus.ACTIVE;
            case "pending":
            case "pending_kyc": return AccountStatus.PENDING_KYC;
            case "action_required": return AccountStatus.ACTION_REQUIRED;
            case "restricted": return AccountStatus.RESTRICTED;
            case "suspended": return AccountStatus.SUSPENDED;
            case "blocked": return AccountStatus.BLOCKED;
            case "rejected": return AccountStatus.REJECTED;
            case "deactivated": return AccountStatus.DEACTIVATED;
            case "unverified":
            default: return AccountStatus.UNVERIFIED;
        }
    }

    private AccountStatus mapRoleStatus(@Nullable String raw) {
        if (raw == null) return AccountStatus.PENDING_KYC;
        switch (raw.trim().toLowerCase(Locale.US)) {
            case "active": return AccountStatus.ACTIVE;
            case "action_required": return AccountStatus.ACTION_REQUIRED;
            case "rejected": return AccountStatus.REJECTED;
            case "suspended": return AccountStatus.SUSPENDED;
            case "pending":
            default: return AccountStatus.PENDING_KYC;
        }
    }

    @Nullable
    private PortalRole mapPortalRole(@Nullable String raw) {
        if (raw == null) return null;
        switch (raw.trim().toLowerCase(Locale.US)) {
            case "customer": return PortalRole.CUSTOMER;
            case "pharmacy": return PortalRole.PHARMACY;
            case "rider": return PortalRole.RIDER;
            case "admin": return PortalRole.ADMIN;
            case "super_admin": return PortalRole.SUPER_ADMIN;
            default: return null;
        }
    }

    private void postResolved(DetailedCallback cb, AuthResolution res) {
        mainHandler.post(() -> cb.onResolved(res));
    }

    private void postError(DetailedCallback cb, String msg) {
        mainHandler.post(() -> cb.onError(msg));
    }
}
