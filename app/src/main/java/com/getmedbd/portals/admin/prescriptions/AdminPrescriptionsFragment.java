package com.getmedbd.portals.admin.prescriptions;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin Prescription Monitoring destination foundation (Owner: Rezuan).
 */
public class AdminPrescriptionsFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Prescription Monitor"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Audit Rx verification turnaround and flagged prescriptions"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Flagged Rx escalation queue\n• OCR confidence & pharmacist decision logs";
    }
}
