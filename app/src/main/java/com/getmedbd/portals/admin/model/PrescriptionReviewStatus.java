package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Admin review states for processed prescription records.
 */
public enum PrescriptionReviewStatus {
    PENDING_REVIEW(R.string.admin_rx_status_pending, R.color.warning),
    VERIFIED(R.string.admin_rx_status_verified, R.color.success),
    FLAGGED(R.string.admin_rx_status_flagged, R.color.accent),
    REJECTED(R.string.admin_rx_status_rejected, R.color.error);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    PrescriptionReviewStatus(@StringRes int labelRes, @ColorRes int badgeColorRes) {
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
