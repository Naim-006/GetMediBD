package com.getmedbd.portals.admin.model;

import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Platform user roles recognized by the Admin User Management module.
 */
public enum UserRole {
    CUSTOMER(R.string.admin_role_customer),
    PHARMACY(R.string.admin_role_pharmacy),
    RIDER(R.string.admin_role_rider),
    ADMIN(R.string.admin_role_admin);

    @StringRes
    private final int labelRes;

    UserRole(@StringRes int labelRes) {
        this.labelRes = labelRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }
}
