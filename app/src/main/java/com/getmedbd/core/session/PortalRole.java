package com.getmedbd.core.session;

/**
 * Authoritative platform roles across the GetMediBD ecosystem.
 */
public enum PortalRole {
    GUEST("Guest"),
    CUSTOMER("Customer"),
    PHARMACY("Pharmacy"),
    RIDER("Rider"),
    ADMIN("Admin"),
    SUPER_ADMIN("Super Admin");

    private final String displayName;

    PortalRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isPrivilegedStaff() {
        return this == ADMIN || this == SUPER_ADMIN;
    }
}
