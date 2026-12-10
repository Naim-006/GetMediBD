package com.getmedbd;

import static org.junit.Assert.*;

import com.getmedbd.core.errors.ErrorMapper;
import com.getmedbd.core.permissions.PermissionManager;
import com.getmedbd.core.session.AccountStatus;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import org.junit.Test;

/**
 * Verifies Role Resolution, Portal Isolation, Guest Constraints, Account Status Enforcement,
 * Session Expiry, and Admin vs SuperAdmin Granular Permissions (Part 11 QA Matrix).
 */
public class AuthAndIsolationTest {

    private CurrentSession makeSession(PortalRole role, AccountStatus status, long ttlMs) {
        return new CurrentSession(
                "user_" + role.name(),
                "Test User",
                "test@getmedibd.com",
                "+880 1712-000000",
                role,
                status,
                role == PortalRole.PHARMACY ? "p1" : "entity_1",
                PermissionManager.defaultPermissionsForRole(role),
                role == PortalRole.GUEST ? null : "tok_valid",
                ttlMs
        );
    }

    @Test
    public void customerSession_isolatedToCustomerPortalOnly() {
        long now = 1_000_000L;
        CurrentSession customer = makeSession(PortalRole.CUSTOMER, AccountStatus.ACTIVE, now + 60_000L);

        assertTrue(PermissionManager.canAccessPortal(customer, PortalRole.CUSTOMER, false, now));
        assertTrue(PermissionManager.canAccessPortal(customer, PortalRole.CUSTOMER, true, now));
        assertFalse(PermissionManager.canAccessPortal(customer, PortalRole.PHARMACY, false, now));
        assertFalse(PermissionManager.canAccessPortal(customer, PortalRole.RIDER, false, now));
        assertFalse(PermissionManager.canAccessPortal(customer, PortalRole.ADMIN, false, now));
        assertFalse(PermissionManager.canAccessPortal(customer, PortalRole.SUPER_ADMIN, false, now));
    }

    @Test
    public void guestSession_allowedPublicCustomerOnly_deniedProtectedAndOtherPortals() {
        long now = 1_000_000L;
        CurrentSession guest = makeSession(PortalRole.GUEST, AccountStatus.ACTIVE, 0L);

        assertTrue(PermissionManager.canAccessPortal(guest, PortalRole.CUSTOMER, true, now));
        assertFalse(PermissionManager.canAccessPortal(guest, PortalRole.CUSTOMER, false, now));
        assertFalse(PermissionManager.canAccessPortal(guest, PortalRole.PHARMACY, true, now));
        assertFalse(PermissionManager.canAccessPortal(guest, PortalRole.RIDER, true, now));
        assertFalse(PermissionManager.canAccessPortal(guest, PortalRole.ADMIN, true, now));
        assertFalse(PermissionManager.canAccessPortal(guest, PortalRole.SUPER_ADMIN, true, now));
    }

    @Test
    public void partnerAndRiderSessions_strictlyIsolated() {
        long now = 1_000_000L;
        CurrentSession pharmacy = makeSession(PortalRole.PHARMACY, AccountStatus.ACTIVE, now + 60_000L);
        CurrentSession rider = makeSession(PortalRole.RIDER, AccountStatus.ACTIVE, now + 60_000L);

        assertTrue(PermissionManager.canAccessPortal(pharmacy, PortalRole.PHARMACY, false, now));
        assertFalse(PermissionManager.canAccessPortal(pharmacy, PortalRole.RIDER, false, now));
        assertFalse(PermissionManager.canAccessPortal(pharmacy, PortalRole.ADMIN, false, now));

        assertTrue(PermissionManager.canAccessPortal(rider, PortalRole.RIDER, false, now));
        assertFalse(PermissionManager.canAccessPortal(rider, PortalRole.ADMIN, false, now));
        assertFalse(PermissionManager.canAccessPortal(rider, PortalRole.CUSTOMER, true, now));
    }

    @Test
    public void suspendedPendingAndExpiredSessions_areRejected() {
        long now = 1_000_000L;
        CurrentSession suspended = makeSession(PortalRole.CUSTOMER, AccountStatus.SUSPENDED, now + 60_000L);
        CurrentSession pending = makeSession(PortalRole.PHARMACY, AccountStatus.PENDING_KYC, now + 60_000L);
        CurrentSession expired = makeSession(PortalRole.ADMIN, AccountStatus.ACTIVE, now - 1L);

        assertFalse(PermissionManager.canAccessPortal(suspended, PortalRole.CUSTOMER, true, now));
        assertFalse(PermissionManager.canAccessPortal(pending, PortalRole.PHARMACY, false, now));
        assertFalse(PermissionManager.canAccessPortal(expired, PortalRole.ADMIN, false, now));
        assertFalse(ErrorMapper.forAccountStatus(AccountStatus.SUSPENDED).isEmpty());
    }

    @Test
    public void adminCannotAccessSuperAdminExclusivePermissions() {
        long now = 1_000_000L;
        CurrentSession admin = makeSession(PortalRole.ADMIN, AccountStatus.ACTIVE, now + 60_000L);
        CurrentSession superAdmin = makeSession(PortalRole.SUPER_ADMIN, AccountStatus.ACTIVE, now + 60_000L);

        assertTrue(PermissionManager.hasPermission(admin, PermissionManager.PERM_MANAGE_KYC));
        assertTrue(PermissionManager.hasPermission(admin, PermissionManager.PERM_RESOLVE_DISPUTES));
        assertFalse(PermissionManager.hasPermission(admin, PermissionManager.PERM_MANAGE_ADMIN_ROLES));
        assertFalse(PermissionManager.hasPermission(admin, PermissionManager.PERM_MODIFY_ECONOMICS));
        assertFalse(PermissionManager.hasPermission(admin, PermissionManager.PERM_TOGGLE_MAINTENANCE));
        assertFalse(PermissionManager.canAccessPortal(admin, PortalRole.SUPER_ADMIN, false, now));

        assertTrue(PermissionManager.hasPermission(superAdmin, PermissionManager.PERM_MANAGE_ADMIN_ROLES));
        assertTrue(PermissionManager.hasPermission(superAdmin, PermissionManager.PERM_MODIFY_ECONOMICS));
        assertTrue(PermissionManager.hasPermission(superAdmin, PermissionManager.PERM_TOGGLE_MAINTENANCE));
        assertTrue(PermissionManager.canAccessPortal(superAdmin, PortalRole.SUPER_ADMIN, false, now));
    }

    @Test
    public void unverifiedActionRequiredAndBlockedAccounts_cannotAccessPortals() {
        long now = 1_000_000L;
        CurrentSession unverified = makeSession(PortalRole.CUSTOMER, AccountStatus.UNVERIFIED, now + 60_000L);
        CurrentSession actionReq = makeSession(PortalRole.PHARMACY, AccountStatus.ACTION_REQUIRED, now + 60_000L);
        CurrentSession blocked = makeSession(PortalRole.RIDER, AccountStatus.BLOCKED, now + 60_000L);

        assertFalse(PermissionManager.canAccessPortal(unverified, PortalRole.CUSTOMER, true, now));
        assertFalse(PermissionManager.canAccessPortal(actionReq, PortalRole.PHARMACY, false, now));
        assertFalse(PermissionManager.canAccessPortal(blocked, PortalRole.RIDER, false, now));
    }
}
