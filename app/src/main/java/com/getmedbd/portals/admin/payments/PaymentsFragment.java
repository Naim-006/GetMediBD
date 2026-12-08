package com.getmedbd.portals.admin.payments;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin Payments & Reconciliation destination foundation (Owner: Rezuan).
 */
public class PaymentsFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Payments & COD"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Reconcile bKash, Nagad, Card & Rider COD settlements in ৳"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Transaction ledger & refund approvals\n• Rider COD remittance tracking";
    }
}
