package com.getmedbd.portals.admin.model;

import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Distinguishes support complaints from financial/order disputes.
 */
public enum TicketType {
    COMPLAINT(R.string.admin_ticket_type_complaint),
    DISPUTE(R.string.admin_ticket_type_dispute);

    @StringRes
    private final int labelRes;

    TicketType(@StringRes int labelRes) {
        this.labelRes = labelRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }
}
