package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Account lifecycle states for platform users managed by the Admin Portal.
 * Encapsulates localized label and badge color resources.
 */
public enum AccountStatus {
    ACTIVE(R.string.admin_status_active, R.color.success),
    SUSPENDED(R.string.admin_status_suspended, R.color.error),
    INACTIVE(R.string.admin_status_inactive, R.color.text_secondary);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    AccountStatus(@StringRes int labelRes, @ColorRes int badgeColorRes) {
        this.labelRes = labelRes;
        this.badgeColorRes = badgeColorRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }

    @ColorRes
    public int getBadgeColorRes() {
        return badgeColorRes;
    }
}
