package com.getmedbd.portals.admin.orders;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin Order Monitoring destination foundation (Owner: Rezuan).
 */
public class AdminOrdersFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Order Monitoring"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Track SLA status, cold-chain flags & rider reassignments"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Live Dhaka order status board\n• SLA alerts & OrderContract status overrides";
    }
}
