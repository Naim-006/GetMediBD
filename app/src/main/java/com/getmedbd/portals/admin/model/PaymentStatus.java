package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Payment settlement lifecycle states for Admin Payments &amp; Commission Management.
 */
public enum PaymentStatus {
    PENDING(R.string.admin_payment_status_pending, R.color.warning),
    COMPLETED(R.string.admin_payment_status_completed, R.color.info),
    SETTLED(R.string.admin_payment_status_settled, R.color.success),
    REFUNDED(R.string.admin_payment_status_refunded, R.color.accent),
    FAILED(R.string.admin_payment_status_failed, R.color.error);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    PaymentStatus(@StringRes int labelRes, @ColorRes int badgeColorRes) {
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

    public boolean canMarkSettled() {
        return this == PENDING || this == COMPLETED;
    }

    public boolean canRefund() {
        return this == COMPLETED || this == SETTLED;
    }
}
