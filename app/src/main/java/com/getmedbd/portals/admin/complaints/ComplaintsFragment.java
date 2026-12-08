package com.getmedbd.portals.admin.complaints;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin Disputes & Complaints destination foundation (Owner: Rezuan).
 */
public class ComplaintsFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Disputes & Support"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Resolve customer delivery issues, damaged packs & refund tickets"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Open dispute tickets & severity filters\n• Refund & replacement dispatch actions";
    }
}
