package com.getmedbd.portals.admin.model;

import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Time window options for Admin Analytics &amp; Reports generation.
 */
public enum ReportPeriod {
    TODAY(R.string.admin_period_today),
    LAST_7_DAYS(R.string.admin_period_7_days),
    LAST_30_DAYS(R.string.admin_period_30_days),
    ALL_TIME(R.string.admin_period_all_time);

    @StringRes
    private final int labelRes;

    ReportPeriod(@StringRes int labelRes) {
        this.labelRes = labelRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }
}
