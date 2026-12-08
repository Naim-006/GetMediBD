package com.getmedbd.portals.admin.medicines;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * Admin Master Medicines Catalog destination foundation (Owner: Rezuan).
 */
public class AdminMedicinesFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "ADMIN PORTAL · OWNER: REZUAN"; }
    @NonNull @Override protected String getFeatureTitle() { return "Master Catalog"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Verify generic formulations, Rx rules & 3D packaging archetypes"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Global medicine catalog moderation via CatalogContract\n• Rx-required & cold-chain classification";
    }
}
