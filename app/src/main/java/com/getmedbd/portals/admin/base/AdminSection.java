package com.getmedbd.portals.admin.base;

import androidx.annotation.DrawableRes;
import androidx.annotation.IdRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Enumerates all navigable sections within the Admin Portal.
 * Encapsulates each section's display title, subtitle, menu item ID, and icon resource.
 */
public enum AdminSection {
    DASHBOARD(
            R.string.admin_section_dashboard,
            R.string.admin_desc_dashboard,
            R.id.nav_admin_dashboard,
            R.drawable.ic_admin_dashboard
    ),
    USERS(
            R.string.admin_section_users,
            R.string.admin_desc_users,
            R.id.nav_admin_users,
            R.drawable.ic_admin_users
    ),
    PHARMACIES(
            R.string.admin_section_pharmacies,
            R.string.admin_desc_pharmacies,
            R.id.nav_admin_pharmacies,
            R.drawable.ic_admin_pharmacies
    ),
    MEDICINES(
            R.string.admin_section_medicines,
            R.string.admin_desc_medicines,
            R.id.nav_admin_medicines,
            R.drawable.ic_admin_medicines
    ),
    ORDERS(
            R.string.admin_section_orders,
            R.string.admin_desc_orders,
            R.id.nav_admin_orders,
            R.drawable.ic_admin_orders
    ),
    PRESCRIPTIONS(
            R.string.admin_section_prescriptions,
            R.string.admin_desc_prescriptions,
            R.id.nav_admin_prescriptions,
            R.drawable.ic_admin_prescriptions
    ),
    PAYMENTS(
            R.string.admin_section_payments,
            R.string.admin_desc_payments,
            R.id.nav_admin_payments,
            R.drawable.ic_admin_payments
    ),
    COMPLAINTS(
            R.string.admin_section_complaints,
            R.string.admin_desc_complaints,
            R.id.nav_admin_complaints,
            R.drawable.ic_admin_complaints
    ),
    REPORTS(
            R.string.admin_section_reports,
            R.string.admin_desc_reports,
            R.id.nav_admin_reports,
            R.drawable.ic_admin_reports
    );

    @StringRes
    private final int titleRes;
    @StringRes
    private final int subtitleRes;
    @IdRes
    private final int menuItemId;
    @DrawableRes
    private final int iconRes;

    AdminSection(
            @StringRes int titleRes,
            @StringRes int subtitleRes,
            @IdRes int menuItemId,
            @DrawableRes int iconRes
    ) {
        this.titleRes = titleRes;
        this.subtitleRes = subtitleRes;
        this.menuItemId = menuItemId;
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

    @IdRes
    public int getMenuItemId() {
        return menuItemId;
    }

    @DrawableRes
    public int getIconRes() {
        return iconRes;
    }

    /**
     * Resolves an {@link AdminSection} from a navigation drawer menu item ID.
     *
     * @param menuItemId menu item resource ID
     * @return matching {@link AdminSection}, or {@code null} if not found
     */
    @Nullable
    public static AdminSection fromMenuItemId(@IdRes int menuItemId) {
        for (AdminSection section : values()) {
            if (section.menuItemId == menuItemId) {
                return section;
            }
        }
        return null;
    }
}
