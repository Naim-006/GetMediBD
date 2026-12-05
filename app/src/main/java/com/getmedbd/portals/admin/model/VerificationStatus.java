package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Verification lifecycle states for pharmacy partners managed by the Admin Portal.
 * Encapsulates localized label and badge color resources for uniform UI rendering.
 */
public enum VerificationStatus {
    PENDING(R.string.admin_status_pending, R.color.warning),
    VERIFIED(R.string.admin_status_verified, R.color.success),
    REJECTED(R.string.admin_status_rejected, R.color.error),
    SUSPENDED(R.string.admin_status_suspended, R.color.error);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    VerificationStatus(@StringRes int labelRes, @ColorRes int badgeColorRes) {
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
