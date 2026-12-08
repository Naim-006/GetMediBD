package com.getmedbd.portals.admin.users;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin User Management destination foundation (Owner: Rezuan).
 */
public class UsersFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Manage Users"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Customer, rider, and pharmacist account directory"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Search accounts by role & phone\n• Account suspension & verification controls";
    }
}
