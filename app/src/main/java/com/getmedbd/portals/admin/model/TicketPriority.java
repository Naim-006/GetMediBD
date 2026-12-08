package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Severity levels for Admin Complaints &amp; Disputes.
 */
public enum TicketPriority {
    LOW(R.string.admin_priority_low, R.color.text_secondary),
    MEDIUM(R.string.admin_priority_medium, R.color.info),
    HIGH(R.string.admin_priority_high, R.color.warning),
    CRITICAL(R.string.admin_priority_critical, R.color.error);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    TicketPriority(@StringRes int labelRes, @ColorRes int badgeColorRes) {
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
