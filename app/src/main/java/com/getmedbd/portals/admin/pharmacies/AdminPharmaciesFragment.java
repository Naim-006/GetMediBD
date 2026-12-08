package com.getmedbd.portals.admin.pharmacies;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin Pharmacy KYC & Verification destination foundation (Owner: Rezuan).
 */
public class AdminPharmaciesFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Pharmacies KYC"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "DGDA drug license review, pharmacist PCB checks & store approval"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Pending KYC pharmacy onboarding queue\n• DGDA & Trade License inspection via GovernanceContract";
    }
}
