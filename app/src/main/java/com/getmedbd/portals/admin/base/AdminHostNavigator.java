package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;

/**
 * Navigation contract implemented by the host Activity for Admin Portal fragments.
 * Decouples child fragments from {@link com.getmedbd.portals.admin.dashboard.AdminDashboardActivity}.
 */
public interface AdminHostNavigator {

    /**
     * Updates the host toolbar title when the active fragment changes.
     *
     * @param title localized section title
     */
    void updateToolbarTitle(@NonNull String title);

    /**
     * Navigates to the specified {@link AdminSection}.
     *
     * @param section target admin portal section
     */
    void navigateToSection(@NonNull AdminSection section);
}
