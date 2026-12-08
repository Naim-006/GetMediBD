package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Lifecycle states for Admin Complaints &amp; Disputes with guarded state transitions.
 */
public enum TicketStatus {
    OPEN(R.string.admin_ticket_status_open, R.color.warning),
    IN_REVIEW(R.string.admin_ticket_status_in_review, R.color.info),
    ESCALATED(R.string.admin_ticket_status_escalated, R.color.error),
    RESOLVED(R.string.admin_ticket_status_resolved, R.color.success),
    DISMISSED(R.string.admin_ticket_status_dismissed, R.color.text_secondary);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    TicketStatus(@StringRes int labelRes, @ColorRes int badgeColorRes) {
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
     * Prevents closed tickets ({@link #RESOLVED} or {@link #DISMISSED}) from reopening arbitrarily.
     */
    public boolean canTransitionTo(@NonNull TicketStatus target) {
        if (this == RESOLVED || this == DISMISSED) {
            return false;
        }
        return this != target;
    }
}
