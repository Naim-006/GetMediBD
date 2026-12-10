package com.getmedbd.core.session;

/**
 * Account lifecycle statuses enforced during authentication, session restore, and portal routing.
 */
public enum AccountStatus {
    UNVERIFIED,
    ACTIVE,
    PENDING_KYC,
    ACTION_REQUIRED,
    RESTRICTED,
    SUSPENDED,
    BLOCKED,
    REJECTED,
    DEACTIVATED;

    public boolean canAccessPortal() {
        return this == ACTIVE;
    }
}
