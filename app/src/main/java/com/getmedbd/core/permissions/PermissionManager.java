package com.getmedbd.core.permissions;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Centralized Permission Manager enforcing portal and feature-level authorization.
 */
public final class PermissionManager {

    public static final String PERM_VIEW_ORDERS = "perm.orders.view";
    public static final String PERM_MANAGE_KYC = "perm.kyc.manage";
    public static final String PERM_RESOLVE_DISPUTES = "perm.disputes.resolve";
    public static final String PERM_REASSIGN_ORDERS = "perm.orders.reassign";
    public static final String PERM_VIEW_USERS = "perm.users.view";
    public static final String PERM_MANAGE_CATALOG = "perm.catalog.manage";
    public static final String PERM_VIEW_REPORTS = "perm.reports.view";

    // SuperAdmin-exclusive permissions
    public static final String PERM_MANAGE_ADMIN_ROLES = "perm.super.admins";
    public static final String PERM_MODIFY_ECONOMICS = "perm.super.economics";
    public static final String PERM_TOGGLE_MAINTENANCE = "perm.super.maintenance";
    public static final String PERM_VIEW_FULL_AUDIT = "perm.super.audit";

    private PermissionManager() {}

    public static boolean hasPermission(@Nullable CurrentSession session, @NonNull String permission) {
        if (session == null || !session.getStatus().canAccessPortal()) return false;
        if (session.getRole() == PortalRole.SUPER_ADMIN) return true;
        return session.getPermissions().contains(permission);
    }

    public static boolean canAccessPortal(
            @Nullable CurrentSession session,
            @NonNull PortalRole requiredRole,
            boolean allowGuest,
            long nowEpochMs
    ) {
        if (session == null || session.isExpired(nowEpochMs) || !session.getStatus().canAccessPortal()) {
            return false;
        }
        if (session.getRole() == PortalRole.GUEST) {
            return allowGuest && requiredRole == PortalRole.CUSTOMER;
        }
        return session.getRole() == requiredRole;
    }

    @NonNull
    public static Set<String> defaultPermissionsForRole(@NonNull PortalRole role) {
        switch (role) {
            case SUPER_ADMIN:
                return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
                        PERM_VIEW_ORDERS, PERM_MANAGE_KYC, PERM_RESOLVE_DISPUTES,
                        PERM_REASSIGN_ORDERS, PERM_VIEW_USERS, PERM_MANAGE_CATALOG,
                        PERM_VIEW_REPORTS, PERM_MANAGE_ADMIN_ROLES, PERM_MODIFY_ECONOMICS,
                        PERM_TOGGLE_MAINTENANCE, PERM_VIEW_FULL_AUDIT
                )));
            case ADMIN:
                return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
                        PERM_VIEW_ORDERS, PERM_MANAGE_KYC, PERM_RESOLVE_DISPUTES,
                        PERM_REASSIGN_ORDERS, PERM_VIEW_USERS, PERM_MANAGE_CATALOG,
                        PERM_VIEW_REPORTS
                )));
            case PHARMACY:
                return Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
                        PERM_VIEW_ORDERS, PERM_MANAGE_CATALOG
                )));
            default:
                return Collections.emptySet();
        }
    }
}
