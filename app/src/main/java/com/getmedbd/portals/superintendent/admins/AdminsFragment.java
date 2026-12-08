package com.getmedbd.portals.superintendent.admins;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * SuperAdmin Operations Admins Management destination foundation (Owner: Asha).
 */
public class AdminsFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "SUPERADMIN PORTAL · OWNER: ASHA"; }
    @NonNull @Override protected String getFeatureTitle() { return "Admin Directory"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Create, verify & manage Operations Admins across Dhaka zones"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Admin role assignment & suspension controls\n• Zone coverage & executive GMV analytics";
    }
}
