package com.getmedbd.portals.admin.model;

import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Supported payment methods for platform orders.
 */
public enum PaymentMethod {
    COD(R.string.admin_payment_cod),
    ONLINE_PAYMENT(R.string.admin_payment_online);

    @StringRes
    private final int labelRes;

    PaymentMethod(@StringRes int labelRes) {
        this.labelRes = labelRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }
}
