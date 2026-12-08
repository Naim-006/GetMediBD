package com.getmedbd.portals.admin.reports;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin Operational Reports destination foundation (Owner: Rezuan).
 */
public class ReportsFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Ops Reports"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Zone fulfillment metrics, SLA compliance & Supabase exports"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Daily Dhaka zone fulfillment reports\n• Supabase schema & database analytics integration";
    }
}
