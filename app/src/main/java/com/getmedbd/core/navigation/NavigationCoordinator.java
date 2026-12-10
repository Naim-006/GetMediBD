package com.getmedbd.core.navigation;

import android.content.Context;
import android.content.Intent;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.adb.auth.AccountStatusActivity;
import com.getmedbd.adb.auth.LoginActivity;
import com.getmedbd.adb.auth.MfaChallengeActivity;
import com.getmedbd.adb.auth.VerifyEmailActivity;
import com.getmedbd.core.auth.AuthResolution;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.errors.ErrorMapper;
import com.getmedbd.core.permissions.PermissionManager;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.session.RoleMembership;
import com.getmedbd.portals.admin.dashboard.AdminDashboardActivity;
import com.getmedbd.portals.customer.home.MainActivity;
import com.getmedbd.portals.customer.onboarding.WelcomeActivity;
import com.getmedbd.portals.pharmacy.dashboard.PharmacyDashboardActivity;
import com.getmedbd.portals.rider.dashboard.RiderDashboardActivity;
import com.getmedbd.portals.superintendent.dashboard.SuperAdminDashboardActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;

/**
 * Centralized Navigation Coordinator enforcing server-authoritative portal routing
 * and unauthorized deep-link / cross-portal rejection.
 */
public final class NavigationCoordinator {

    private NavigationCoordinator() {}

    public static void routeToWelcome(@NonNull Context context) {
        Intent intent = new Intent(context, WelcomeActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }

    public static void routeToRoleLogin(@NonNull Context context, @NonNull PortalRole expectedRole, boolean clearBackStack) {
        Intent intent = new Intent(context, LoginActivity.class);
        intent.putExtra(LoginActivity.EXTRA_EXPECTED_ROLE, expectedRole.name());
        if (clearBackStack) {
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        }
        context.startActivity(intent);
    }

    public static void routeForSession(@NonNull Context context, @NonNull CurrentSession session) {
        Class<?> target;
        switch (session.getRole()) {
            case PHARMACY:
                target = PharmacyDashboardActivity.class;
                break;
            case RIDER:
                target = RiderDashboardActivity.class;
                break;
            case ADMIN:
                target = AdminDashboardActivity.class;
                break;
            case SUPER_ADMIN:
                target = SuperAdminDashboardActivity.class;
                break;
            case GUEST:
            case CUSTOMER:
            default:
                target = MainActivity.class;
                break;
        }
        Intent intent = new Intent(context, target);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }

    /**
     * Guards every protected Activity or deep-link entry against unauthorized role hops or guest escalation.
     * Returns true if authorized; false if denied (redirects cleanly).
     */
    public static boolean enforceAccessOrRedirect(
            @NonNull Context context,
            @Nullable PortalRole requiredRole,
            boolean allowGuest
    ) {
        if (requiredRole == null) return true;

        AuthSessionManager auth = AuthSessionManager.getInstance(context);
        CurrentSession session = auth.getSession();
        long now = System.currentTimeMillis();

        if (session == null) {
            Toast.makeText(context, ErrorMapper.forExpiredSession(), Toast.LENGTH_SHORT).show();
            routeToWelcome(context);
            return false;
        }

        if (!session.getStatus().canAccessPortal()) {
            Toast.makeText(context, ErrorMapper.forAccountStatus(session.getStatus()), Toast.LENGTH_LONG).show();
            auth.signOut(false);
            routeToWelcome(context);
            return false;
        }

        if (PermissionManager.canAccessPortal(session, requiredRole, allowGuest, now)) {
            return true;
        }

        // Guest attempting a protected Customer route -> prompt Customer Sign-In preserving guest cart
        if (session.isGuest() && requiredRole == PortalRole.CUSTOMER && !allowGuest) {
            Toast.makeText(context, "Sign in with your Customer account to continue.", Toast.LENGTH_SHORT).show();
            routeToRoleLogin(context, PortalRole.CUSTOMER, false);
            return false;
        }

        // Cross-portal violation -> reject cleanly and keep user in their authorized portal
        Toast.makeText(context, ErrorMapper.forUnauthorizedRoute(requiredRole), Toast.LENGTH_LONG).show();
        routeForSession(context, session);
        return false;
    }

    public static void routeForResolution(@NonNull Context context, @NonNull AuthResolution res) {
        switch (res.outcome) {
            case AUTHORIZED:
                if (res.session != null) {
                    routeForSession(context, res.session);
                }
                break;

            case EMAIL_UNVERIFIED: {
                Intent i = new Intent(context, VerifyEmailActivity.class);
                if (res.emailForVerification != null) {
                    i.putExtra(VerifyEmailActivity.EXTRA_EMAIL, res.emailForVerification);
                }
                if (res.requestedPortal != null) {
                    i.putExtra(VerifyEmailActivity.EXTRA_PORTAL_ROLE, res.requestedPortal.name());
                }
                context.startActivity(i);
                break;
            }

            case MFA_REQUIRED: {
                Intent i = new Intent(context, MfaChallengeActivity.class);
                i.putExtra(MfaChallengeActivity.EXTRA_FACTOR_ID, res.mfaFactorId);
                i.putExtra(MfaChallengeActivity.EXTRA_PENDING_SESSION, res.session);
                context.startActivity(i);
                break;
            }

            case MULTI_ROLE_SELECT:
                showWorkspacePicker(context, res);
                break;

            case PENDING_APPROVAL:
            case ACTION_REQUIRED:
            case SUSPENDED_OR_RESTRICTED:
            case ROLE_DENIED:
            default: {
                Intent i = new Intent(context, AccountStatusActivity.class);
                i.putExtra(AccountStatusActivity.EXTRA_OUTCOME, res.outcome.name());
                if (res.requestedPortal != null) {
                    i.putExtra(AccountStatusActivity.EXTRA_PORTAL_ROLE, res.requestedPortal.name());
                }
                if (res.message != null) {
                    i.putExtra(AccountStatusActivity.EXTRA_MESSAGE, res.message);
                }
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                context.startActivity(i);
                break;
            }
        }
    }

    private static void showWorkspacePicker(@NonNull Context context, @NonNull AuthResolution res) {
        List<RoleMembership> active = new ArrayList<>();
        if (res.availableRoles != null) {
            for (RoleMembership rm : res.availableRoles) {
                if (rm.isActive()) active.add(rm);
            }
        }
        if (active.isEmpty() && res.session != null) {
            routeForSession(context, res.session);
            return;
        }
        String[] labels = new String[active.size()];
        for (int i = 0; i < active.size(); i++) {
            labels[i] = active.get(i).getRole().getDisplayName() + " Workspace";
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle("Select Workspace")
                .setItems(labels, (d, which) -> {
                    PortalRole chosen = active.get(which).getRole();
                    AuthSessionManager auth = AuthSessionManager.getInstance(context);
                    auth.switchWorkspace(chosen);
                    CurrentSession s = auth.getSession();
                    if (s != null) routeForSession(context, s);
                })
                .setCancelable(false)
                .show();
    }
}
