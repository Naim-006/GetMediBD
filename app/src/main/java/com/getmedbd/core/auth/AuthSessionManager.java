package com.getmedbd.core.auth;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.errors.ErrorMapper;
import com.getmedbd.core.permissions.PermissionManager;
import com.getmedbd.core.session.AccountStatus;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.session.RoleMembership;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.models.User;
import com.google.gson.Gson;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Centralized Authentication, Authoritative Role Resolution, Encrypted Session Storage & Lifecycle Manager.
 * Uses Supabase GoTrue + Access Registry RPCs when configured, with testable resolver hook.
 */
public final class AuthSessionManager {

    public interface AuthCallback {
        void onSuccess(@NonNull CurrentSession session);
        void onError(@NonNull String message);
    }

    public interface DetailedAuthCallback {
        void onResolved(@NonNull AuthResolution resolution);
        void onError(@NonNull String message);
    }

    public interface SimpleCallback {
        void onSuccess(@NonNull String message);
        void onError(@NonNull String message);
    }

    /**
     * Authoritative account record interface designed for Supabase GoTrue/PostgREST replacement.
     */
    public interface AccountResolver {
        @Nullable ResolvedAccount resolve(@NonNull String identifier, @NonNull String password);
    }

    public static class ResolvedAccount {
        public final String userId;
        public final String fullName;
        public final String email;
        public final String phone;
        public final PortalRole role;
        public final AccountStatus status;
        public final String scopedEntityId;
        public final Set<String> permissions;

        public ResolvedAccount(
                @NonNull String userId, @NonNull String fullName, @NonNull String email, @NonNull String phone,
                @NonNull PortalRole role, @NonNull AccountStatus status,
                @Nullable String scopedEntityId, @Nullable Set<String> permissions
        ) {
            this.userId = userId;
            this.fullName = fullName;
            this.email = email;
            this.phone = phone;
            this.role = role;
            this.status = status;
            this.scopedEntityId = scopedEntityId;
            this.permissions = permissions;
        }
    }

    private static final long SESSION_TTL_MS = 24L * 60L * 60L * 1000L; // 24 hours

    private static volatile AuthSessionManager instance;
    private final EncryptedSessionStore secureStore;
    private final Gson gson = new Gson();
    private CurrentSession activeSession;
    private AccountResolver customResolver;
    private SupabaseAuthHelper supabaseHelper;

    private AuthSessionManager(@NonNull Context context) {
        DemoEcosystemRepository.getInstance().attachContext(context);
        this.secureStore = new EncryptedSessionStore(context);
        restoreSavedSession();
    }

    @NonNull
    private SupabaseAuthHelper remote() {
        if (supabaseHelper == null) {
            supabaseHelper = new SupabaseAuthHelper();
        }
        return supabaseHelper;
    }

    public static AuthSessionManager getInstance(@NonNull Context context) {
        if (instance == null) {
            synchronized (AuthSessionManager.class) {
                if (instance == null) {
                    instance = new AuthSessionManager(context);
                }
            }
        }
        return instance;
    }

    public void setAccountResolver(@Nullable AccountResolver resolver) {
        this.customResolver = resolver;
    }

    @Nullable
    public CurrentSession getSession() {
        if (activeSession != null && activeSession.isExpired(System.currentTimeMillis())) {
            clearSavedTokenOnly();
            return null;
        }
        return activeSession;
    }

    @Nullable
    public CurrentSession restoreValidSession() {
        restoreSavedSession();
        CurrentSession s = getSession();
        if (s != null && !s.isGuest() && !s.isValidNow(System.currentTimeMillis())) {
            signOut(false);
            return null;
        }
        return s;
    }

    public boolean verifyRouteAccess(@NonNull PortalRole requiredRole, boolean allowGuest) {
        CurrentSession s = getSession();
        return PermissionManager.canAccessPortal(s, requiredRole, allowGuest, System.currentTimeMillis());
    }

    public boolean hasPermission(@NonNull String permission) {
        return PermissionManager.hasPermission(getSession(), permission);
    }

    @NonNull
    public CurrentSession startGuestSession() {
        CurrentSession guest = new CurrentSession(
                "guest_session",
                "Guest Visitor",
                "",
                "",
                PortalRole.GUEST,
                AccountStatus.ACTIVE,
                null,
                null,
                null,
                0L
        );
        this.activeSession = guest;
        DemoEcosystemRepository.getInstance().setGuestMode(true);
        return guest;
    }

    /**
     * Authenticates credentials, resolves authoritative role + account status,
     * verifies expected portal match, and preserves Guest cart during Customer sign-in.
     */
    public void authenticate(
            @NonNull String identifier,
            @NonNull String password,
            @NonNull PortalRole expectedPortalRole,
            @NonNull AuthCallback callback
    ) {
        authenticateDetailed(identifier, password, expectedPortalRole, new DetailedAuthCallback() {
            @Override
            public void onResolved(@NonNull AuthResolution resolution) {
                if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                    callback.onSuccess(resolution.session);
                } else {
                    callback.onError(resolution.message != null ? resolution.message : "Authentication incomplete.");
                }
            }

            @Override
            public void onError(@NonNull String message) {
                callback.onError(message);
            }
        });
    }

    public void authenticateDetailed(
            @NonNull String identifier,
            @NonNull String password,
            @Nullable PortalRole expectedPortalRole,
            @NonNull DetailedAuthCallback callback
    ) {
        String idTrim = identifier.trim();
        String passTrim = password.trim();
        if (idTrim.isEmpty() || passTrim.length() < 6) {
            callback.onError("Enter valid credentials (password min 6 characters).");
            return;
        }

        if (customResolver == null && SupabaseAccessService.isConfigured()) {
            remote().signInAndResolve(idTrim, passTrim, expectedPortalRole, new SupabaseAuthHelper.DetailedCallback() {
                @Override
                public void onResolved(@NonNull AuthResolution resolution) {
                    if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                        boolean upgradingGuest = activeSession != null && activeSession.isGuest()
                                && resolution.session.getRole() == PortalRole.CUSTOMER;
                        activateSession(resolution.session, upgradingGuest);
                    }
                    callback.onResolved(resolution);
                }

                @Override
                public void onError(@NonNull String message) {
                    callback.onError(message);
                }
            });
            return;
        }

        AccountResolver resolver = customResolver != null ? customResolver : new LocalDirectoryResolver();
        ResolvedAccount resolved = resolver.resolve(idTrim, passTrim);
        if (resolved == null) {
            callback.onError("Invalid credentials. Please verify your email/phone and password.");
            return;
        }

        if (!resolved.status.canAccessPortal()) {
            AuthResolution.Outcome out = resolved.status == AccountStatus.PENDING_KYC
                    ? AuthResolution.Outcome.PENDING_APPROVAL
                    : AuthResolution.Outcome.SUSPENDED_OR_RESTRICTED;
            callback.onResolved(new AuthResolution(out, null, expectedPortalRole, resolved.status,
                    ErrorMapper.forAccountStatus(resolved.status), resolved.email, null, null));
            return;
        }

        if (expectedPortalRole != null && resolved.role != expectedPortalRole) {
            callback.onResolved(new AuthResolution(AuthResolution.Outcome.ROLE_DENIED, null, expectedPortalRole,
                    AccountStatus.RESTRICTED, ErrorMapper.forRoleMismatch(resolved.role, expectedPortalRole),
                    resolved.email, null, null));
            return;
        }

        boolean upgradingGuest = activeSession != null && activeSession.isGuest() && resolved.role == PortalRole.CUSTOMER;
        CurrentSession newSession = new CurrentSession(
                resolved.userId,
                resolved.fullName,
                resolved.email,
                resolved.phone,
                resolved.role,
                resolved.status,
                resolved.scopedEntityId,
                resolved.permissions != null ? resolved.permissions : PermissionManager.defaultPermissionsForRole(resolved.role),
                "tok_" + UUID.randomUUID().toString(),
                System.currentTimeMillis() + SESSION_TTL_MS
        );

        activateSession(newSession, upgradingGuest);
        callback.onResolved(AuthResolution.authorized(newSession));
    }

    /**
     * Public registration for Customer, Pharmacy applicant, or Rider applicant.
     * Always enforces email normalization, Bangladesh E.164 normalization, and email confirmation gate.
     */
    public void registerAccount(
            @NonNull String fullName,
            @NonNull String rawPhone,
            @NonNull String rawEmail,
            @NonNull String password,
            @NonNull PortalRole signupPortal,
            @NonNull DetailedAuthCallback callback
    ) {
        String name = fullName.trim();
        String e164Phone = Validator.normalizeBangladeshE164(rawPhone);
        String email = Validator.normalizeEmail(rawEmail);
        if (name.length() < 2 || e164Phone == null || !Validator.isValidEmail(email) || !Validator.isValidPassword(password)) {
            callback.onError("Provide full name, valid +880 mobile number, email, and 6+ character password.");
            return;
        }

        if (customResolver == null && SupabaseAccessService.isConfigured()) {
            remote().signUpPublic(name, e164Phone, email, password, signupPortal, new SupabaseAuthHelper.DetailedCallback() {
                @Override
                public void onResolved(@NonNull AuthResolution resolution) {
                    if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                        boolean preserveGuest = activeSession != null && activeSession.isGuest();
                        activateSession(resolution.session, preserveGuest);
                    }
                    callback.onResolved(resolution);
                }

                @Override
                public void onError(@NonNull String message) {
                    callback.onError(message);
                }
            });
            return;
        }

        boolean preserveGuestCart = activeSession != null && activeSession.isGuest();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        User customer = repo.getCurrentCustomer();
        customer.setName(name);
        customer.setPhone(e164Phone);
        customer.setEmail(email);
        customer.setRole("Customer");

        CurrentSession newSession = new CurrentSession(
                customer.getId() != null ? customer.getId() : "u_cust_new",
                name, email, e164Phone,
                PortalRole.CUSTOMER, AccountStatus.ACTIVE, customer.getId(),
                PermissionManager.defaultPermissionsForRole(PortalRole.CUSTOMER),
                "tok_" + UUID.randomUUID().toString(),
                System.currentTimeMillis() + SESSION_TTL_MS
        );
        activateSession(newSession, preserveGuestCart);
        callback.onResolved(AuthResolution.authorized(newSession));
    }

    public void registerCustomer(
            @NonNull String fullName,
            @NonNull String phone,
            @NonNull String email,
            @NonNull String password,
            @NonNull AuthCallback callback
    ) {
        registerAccount(fullName, phone, email, password, PortalRole.CUSTOMER, new DetailedAuthCallback() {
            @Override
            public void onResolved(@NonNull AuthResolution resolution) {
                if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                    callback.onSuccess(resolution.session);
                } else {
                    callback.onError(resolution.message != null ? resolution.message : "Verify your email to continue.");
                }
            }

            @Override
            public void onError(@NonNull String message) {
                callback.onError(message);
            }
        });
    }

    public void switchWorkspace(@NonNull PortalRole targetRole) {
        if (activeSession == null || activeSession.isGuest()) return;
        for (RoleMembership rm : activeSession.getRoleMemberships()) {
            if (rm.getRole() == targetRole && rm.isActive()) {
                CurrentSession switched = new CurrentSession(
                        activeSession.getUserId(),
                        activeSession.getFullName(),
                        activeSession.getEmail(),
                        activeSession.getPhone(),
                        targetRole,
                        AccountStatus.ACTIVE,
                        rm.getScopedEntityId() != null ? rm.getScopedEntityId() : activeSession.getUserId(),
                        PermissionManager.defaultPermissionsForRole(targetRole),
                        activeSession.getAccessToken(),
                        activeSession.getExpiresAtEpochMs(),
                        activeSession.getRefreshToken(),
                        activeSession.isEmailVerified(),
                        activeSession.isPhoneVerified(),
                        activeSession.getAal(),
                        activeSession.getRoleMemberships()
                );
                activateSession(switched, false);
                return;
            }
        }
    }

    public void refreshActiveSession(@Nullable PortalRole preferredRole, @NonNull DetailedAuthCallback callback) {
        if (activeSession == null || activeSession.getRefreshToken() == null || !SupabaseAccessService.isConfigured()) {
            callback.onError(ErrorMapper.forExpiredSession());
            return;
        }
        remote().refreshAndResolve(activeSession.getRefreshToken(), preferredRole != null ? preferredRole : activeSession.getRole(),
                new SupabaseAuthHelper.DetailedCallback() {
                    @Override
                    public void onResolved(@NonNull AuthResolution resolution) {
                        if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                            activateSession(resolution.session, false);
                        }
                        callback.onResolved(resolution);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        callback.onError(message);
                    }
                });
    }

    public void resolveDeepLinkSession(
            @NonNull String accessToken,
            @Nullable String refreshToken,
            long expiresInSec,
            @NonNull DetailedAuthCallback callback
    ) {
        remote().resolveAccessToken(accessToken, refreshToken, expiresInSec, null, new SupabaseAuthHelper.DetailedCallback() {
            @Override
            public void onResolved(@NonNull AuthResolution resolution) {
                if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                    activateSession(resolution.session, activeSession != null && activeSession.isGuest());
                }
                callback.onResolved(resolution);
            }

            @Override
            public void onError(@NonNull String message) {
                callback.onError(message);
            }
        });
    }

    public void verifyAdminMfaChallenge(
            @NonNull CurrentSession pendingSession,
            @NonNull String factorId,
            @NonNull String code,
            @NonNull DetailedAuthCallback callback
    ) {
        remote().verifyMfa(pendingSession, factorId, code, new SupabaseAuthHelper.DetailedCallback() {
            @Override
            public void onResolved(@NonNull AuthResolution resolution) {
                if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                    activateSession(resolution.session, false);
                }
                callback.onResolved(resolution);
            }

            @Override
            public void onError(@NonNull String message) {
                callback.onError(message);
            }
        });
    }

    public void resendVerificationEmail(@NonNull String email, @NonNull SimpleCallback callback) {
        remote().resendEmailConfirmation(email, new SupabaseAuthHelper.SimpleCallback() {
            @Override public void onSuccess(@NonNull String message) { callback.onSuccess(message); }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    public void sendPasswordRecoveryEmail(@NonNull String email, @NonNull SimpleCallback callback) {
        remote().sendPasswordRecovery(email, new SupabaseAuthHelper.SimpleCallback() {
            @Override public void onSuccess(@NonNull String message) { callback.onSuccess(message); }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    public void updateRecoveryPassword(@NonNull String recoveryAccessToken, @NonNull String newPassword, @NonNull SimpleCallback callback) {
        remote().updatePassword(recoveryAccessToken, newPassword, new SupabaseAuthHelper.SimpleCallback() {
            @Override public void onSuccess(@NonNull String message) { callback.onSuccess(message); }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    public void updatePassword(@NonNull String newPassword, @NonNull SimpleCallback callback) {
        if (activeSession == null || activeSession.getAccessToken() == null) {
            callback.onError(ErrorMapper.forExpiredSession());
            return;
        }
        remote().updatePassword(activeSession.getAccessToken(), newPassword, new SupabaseAuthHelper.SimpleCallback() {
            @Override public void onSuccess(@NonNull String message) { callback.onSuccess(message); }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    public void requestEmailChange(@NonNull String newEmail, @NonNull SimpleCallback callback) {
        if (activeSession == null || activeSession.getAccessToken() == null) {
            callback.onError(ErrorMapper.forExpiredSession());
            return;
        }
        remote().requestEmailChange(activeSession.getAccessToken(), newEmail, new SupabaseAuthHelper.SimpleCallback() {
            @Override public void onSuccess(@NonNull String message) { callback.onSuccess(message); }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    public void requestPhoneLink(@NonNull String rawPhone, @NonNull SimpleCallback callback) {
        String e164 = Validator.normalizeBangladeshE164(rawPhone);
        if (e164 == null) {
            callback.onError("Enter a valid Bangladesh mobile number (+8801XXXXXXXXX).");
            return;
        }
        if (activeSession == null || activeSession.getAccessToken() == null) {
            callback.onError(ErrorMapper.forExpiredSession());
            return;
        }
        remote().requestPhoneLink(activeSession.getAccessToken(), e164, new SupabaseAuthHelper.SimpleCallback() {
            @Override public void onSuccess(@NonNull String message) { callback.onSuccess(message); }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    public void confirmPhoneLinkOtp(@NonNull String rawPhone, @NonNull String otpCode, @NonNull SimpleCallback callback) {
        String e164 = Validator.normalizeBangladeshE164(rawPhone);
        if (e164 == null || otpCode.trim().length() < 4) {
            callback.onError("Enter a valid mobile number and verification code.");
            return;
        }
        String token = activeSession != null ? activeSession.getAccessToken() : null;
        remote().confirmPhoneLink(token, e164, otpCode, new SupabaseAuthHelper.SimpleCallback() {
            @Override
            public void onSuccess(@NonNull String message) {
                refreshActiveSession(activeSession != null ? activeSession.getRole() : null,
                        new DetailedAuthCallback() {
                            @Override public void onResolved(@NonNull AuthResolution resolution) { callback.onSuccess(message); }
                            @Override public void onError(@NonNull String err) { callback.onSuccess(message); }
                        });
            }

            @Override
            public void onError(@NonNull String message) {
                callback.onError(message);
            }
        });
    }

    /**
     * Thread-safe blocking token guard for repository calls. Refreshes automatically when
     * within 60s of expiry and clears stale credentials if refresh fails.
     */
    @Nullable
    public synchronized String getValidAccessTokenSync() {
        CurrentSession s = activeSession;
        if (s == null || s.isGuest()) return null;
        long now = System.currentTimeMillis();
        if (!s.isExpired(now + 60_000L) && s.getAccessToken() != null) {
            return s.getAccessToken();
        }
        String rt = s.getRefreshToken();
        if (rt == null || rt.isEmpty() || !SupabaseAccessService.isConfigured()) {
            return s.isExpired(now) ? null : s.getAccessToken();
        }
        CurrentSession refreshed = remote().refreshTokenSync(rt, s.getRole());
        if (refreshed != null) {
            activateSession(refreshed, false);
            return refreshed.getAccessToken();
        }
        if (s.isExpired(now)) {
            clearSavedTokenOnly();
            return null;
        }
        return s.getAccessToken();
    }

    @Nullable
    public String getSavedRefreshToken() {
        String raw = secureStore.load();
        if (raw == null || raw.isEmpty()) return null;
        try {
            CurrentSession s = gson.fromJson(raw, CurrentSession.class);
            return s != null ? s.getRefreshToken() : null;
        } catch (Exception ignored) {
            return null;
        }
    }

    public void refreshSavedSession(@NonNull String refreshToken, @NonNull DetailedAuthCallback callback) {
        remote().refreshAndResolve(refreshToken, null, new SupabaseAuthHelper.DetailedCallback() {
            @Override
            public void onResolved(@NonNull AuthResolution resolution) {
                if (resolution.outcome == AuthResolution.Outcome.AUTHORIZED && resolution.session != null) {
                    activateSession(resolution.session, false);
                }
                callback.onResolved(resolution);
            }

            @Override
            public void onError(@NonNull String message) {
                clearSavedTokenOnly();
                callback.onError(message);
            }
        });
    }

    public void signOut(boolean preserveGuestCart) {
        String token = activeSession != null ? activeSession.getAccessToken() : null;
        if (token != null) remote().signOutAsync(token);
        com.getmedbd.db.remote.supabase.SupabaseRealtimeClient.getInstance().disconnect();
        clearSavedTokenOnly();
        DemoEcosystemRepository.getInstance().clearPrivateSessionState(preserveGuestCart);
    }

    private void clearSavedTokenOnly() {
        this.activeSession = null;
        secureStore.clear();
    }

    private void activateSession(@NonNull CurrentSession session, boolean preserveGuestCart) {
        this.activeSession = session;
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        if (!preserveGuestCart && session.getRole() != PortalRole.CUSTOMER) {
            repo.clearPrivateSessionState(false);
        }
        repo.setGuestMode(false);
        if (session.getRole() == PortalRole.PHARMACY && session.getScopedEntityId() != null) {
            repo.setActivePharmacyPortalId(session.getScopedEntityId());
        } else if (session.getRole() == PortalRole.CUSTOMER) {
            User u = repo.getCurrentCustomer();
            u.setId(session.getUserId());
            u.setName(session.getFullName());
            u.setPhone(session.getPhone());
            u.setEmail(session.getEmail());
        }
        secureStore.save(gson.toJson(session));
        repo.refreshFromRemote(true);
    }

    private void restoreSavedSession() {
        String raw = secureStore.load();
        if (raw == null || raw.isEmpty()) {
            activeSession = null;
            return;
        }
        try {
            CurrentSession restored = gson.fromJson(raw, CurrentSession.class);
            if (restored != null && restored.isValidNow(System.currentTimeMillis())) {
                activeSession = restored;
                if (restored.getRole() == PortalRole.PHARMACY && restored.getScopedEntityId() != null) {
                    DemoEcosystemRepository.getInstance().setActivePharmacyPortalId(restored.getScopedEntityId());
                }
            } else {
                clearSavedTokenOnly();
            }
        } catch (Exception e) {
            clearSavedTokenOnly();
        }
    }

    /**
     * Local account resolution synced with DemoEcosystemRepository status/suspensions
     * until remote Supabase Auth/PostgREST endpoints are configured.
     */
    private static class LocalDirectoryResolver implements AccountResolver {
        private final Map<String, ResolvedAccount> directory = new HashMap<>();

        LocalDirectoryResolver() {
            DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();

            // Customer accounts (reflects live Admin suspension status)
            User cust = repo.getCurrentCustomer();
            AccountStatus custStatus = "Restricted".equalsIgnoreCase(cust.getRole())
                    ? AccountStatus.RESTRICTED : AccountStatus.ACTIVE;
            ResolvedAccount c1 = new ResolvedAccount(
                    "u_naim", cust.getName(), "naim@getmedibd.com", cust.getPhone(),
                    PortalRole.CUSTOMER, custStatus, "u_naim",
                    PermissionManager.defaultPermissionsForRole(PortalRole.CUSTOMER));
            directory.put("naim@getmedibd.com", c1);
            directory.put("+880 1712-449820", c1);
            directory.put("01712449820", c1);

            ResolvedAccount cSuspended = new ResolvedAccount(
                    "u_susp", "Suspended Customer", "suspended@getmedibd.com", "+880 1700-000000",
                    PortalRole.CUSTOMER, AccountStatus.SUSPENDED, "u_susp",
                    PermissionManager.defaultPermissionsForRole(PortalRole.CUSTOMER));
            directory.put("suspended@getmedibd.com", cSuspended);

            // Pharmacy partners (scoped strictly to each partner's pharmacyId & live KYC/suspend state)
            Pharmacy p1 = repo.getPharmacyById("p1");
            AccountStatus p1Status = (p1 != null && !p1.isOpen()) ? AccountStatus.SUSPENDED : AccountStatus.ACTIVE;
            ResolvedAccount ph1 = new ResolvedAccount(
                    "ph_p1", "Lazz Pharma Mirpur", "lazz@getmedibd.com", "+880 1811-112233",
                    PortalRole.PHARMACY, p1Status, "p1",
                    PermissionManager.defaultPermissionsForRole(PortalRole.PHARMACY));
            directory.put("lazz@getmedibd.com", ph1);

            Pharmacy p2 = repo.getPharmacyById("p2");
            AccountStatus p2Status = (p2 != null && !p2.isOpen()) ? AccountStatus.SUSPENDED : AccountStatus.ACTIVE;
            ResolvedAccount ph2 = new ResolvedAccount(
                    "ph_p2", "Tamanna Pharmacy Dhanmondi", "tamanna@getmedibd.com", "+880 1811-223344",
                    PortalRole.PHARMACY, p2Status, "p2",
                    PermissionManager.defaultPermissionsForRole(PortalRole.PHARMACY));
            directory.put("tamanna@getmedibd.com", ph2);

            // Rider partner (scoped to RIDER-713 & live Admin KYC/suspend state)
            DemoModels.RiderApplicant r713 = !repo.getRiders().isEmpty() ? repo.getRiders().get(0) : null;
            AccountStatus rStatus = (r713 != null && "Suspended".equalsIgnoreCase(r713.status))
                    ? AccountStatus.SUSPENDED
                    : ((r713 != null && "Pending KYC".equalsIgnoreCase(r713.status)) ? AccountStatus.PENDING_KYC : AccountStatus.ACTIVE);
            ResolvedAccount rider = new ResolvedAccount(
                    "RIDER-713", "Jhuma (Tanvir Unit)", "jhuma@getmedbd.com", "+880 1712-345678",
                    PortalRole.RIDER, rStatus, "RIDER-713",
                    PermissionManager.defaultPermissionsForRole(PortalRole.RIDER));
            directory.put("jhuma@getmedbd.com", rider);
            directory.put("jhuma.rider@getmedbd.com", rider);

            // Admin & SuperAdmin accounts (checked dynamically from AdminAccount list)
            for (DemoModels.AdminAccount a : repo.getAdmins()) {
                AccountStatus st = a.active ? AccountStatus.ACTIVE : AccountStatus.DEACTIVATED;
                directory.put(a.email.toLowerCase(Locale.US), new ResolvedAccount(
                        a.id, a.name, a.email, "+880 1900-000101",
                        PortalRole.ADMIN, st, a.id,
                        PermissionManager.defaultPermissionsForRole(PortalRole.ADMIN)));
            }

            ResolvedAccount superAdmin = new ResolvedAccount(
                    "SUP-01", "Asha (Governance)", "asha@getmedibd.com", "+880 1900-000001",
                    PortalRole.SUPER_ADMIN, AccountStatus.ACTIVE, "SUP-01",
                    PermissionManager.defaultPermissionsForRole(PortalRole.SUPER_ADMIN));
            directory.put("asha@getmedibd.com", superAdmin);
        }

        @Nullable
        @Override
        public ResolvedAccount resolve(@NonNull String identifier, @NonNull String password) {
            String key = identifier.trim().toLowerCase(Locale.US);
            ResolvedAccount match = directory.get(key);
            if (match != null) return match;
            match = directory.get(identifier.trim());
            return match;
        }
    }
}
