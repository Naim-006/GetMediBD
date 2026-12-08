package com.getmedbd.portals.admin.base;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Enumerates all navigable sections within the Admin Portal.
 * Encapsulates each section's display title, subtitle, and icon resource.
 */
public enum AdminSection {
    DASHBOARD(
            R.string.admin_section_dashboard,
            R.string.admin_desc_dashboard,
            R.drawable.ic_admin_dashboard
    ),
    USERS(
            R.string.admin_section_users,
            R.string.admin_desc_users,
            R.drawable.ic_admin_users
    ),
    PHARMACIES(
            R.string.admin_section_pharmacies,
            R.string.admin_desc_pharmacies,
            R.drawable.ic_admin_pharmacies
    ),
    MEDICINES(
            R.string.admin_section_medicines,
            R.string.admin_desc_medicines,
            R.drawable.ic_admin_medicines
    ),
    ORDERS(
            R.string.admin_section_orders,
            R.string.admin_desc_orders,
            R.drawable.ic_admin_orders
    ),
    PRESCRIPTIONS(
            R.string.admin_section_prescriptions,
            R.string.admin_desc_prescriptions,
            R.drawable.ic_admin_prescriptions
    ),
    PAYMENTS(
            R.string.admin_section_payments,
            R.string.admin_desc_payments,
            R.drawable.ic_admin_payments
    ),
    COMPLAINTS(
            R.string.admin_section_complaints,
            R.string.admin_desc_complaints,
            R.drawable.ic_admin_complaints
    ),
    REPORTS(
            R.string.admin_section_reports,
            R.string.admin_desc_reports,
            R.drawable.ic_admin_reports
    );

    @StringRes
    private final int titleRes;
    @StringRes
    private final int subtitleRes;
    @DrawableRes
    private final int iconRes;

    AdminSection(
            @StringRes int titleRes,
            @StringRes int subtitleRes,
            @DrawableRes int iconRes
    ) {
        this.titleRes = titleRes;
        this.subtitleRes = subtitleRes;
        this.iconRes = iconRes;
    }

    @StringRes
    public int getTitleRes() {
        return titleRes;
    }

    @StringRes
    public int getSubtitleRes() {
        return subtitleRes;
    }

    @DrawableRes
    public int getIconRes() {
        return iconRes;
    }
}
