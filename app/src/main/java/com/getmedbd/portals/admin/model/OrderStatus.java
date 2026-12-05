package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Lifecycle states for orders monitored in the Admin Portal.
 * Encapsulates localized label, badge color, and cancellation eligibility.
 */
public enum OrderStatus {
    PENDING(R.string.admin_order_status_pending, R.color.warning),
    CONFIRMED(R.string.admin_order_status_confirmed, R.color.info),
    PREPARING(R.string.admin_order_status_preparing, R.color.info),
    PICKED_UP(R.string.admin_order_status_picked_up, R.color.primary_light),
    IN_TRANSIT(R.string.admin_order_status_in_transit, R.color.primary),
    DELIVERED(R.string.admin_order_status_delivered, R.color.success),
    CANCELLED(R.string.admin_order_status_cancelled, R.color.error);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    OrderStatus(@StringRes int labelRes, @ColorRes int badgeColorRes) {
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

    /**
     * Only non-delivered and non-cancelled orders can be cancelled by an admin.
     */
    public boolean canAdminCancel() {
        return this != DELIVERED && this != CANCELLED;
    }
}
