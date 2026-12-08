package com.getmedbd.portals.superintendent.settings;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * SuperAdmin Global Platform Settings destination foundation (Owner: Asha).
 */
public class SettingsFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "SUPERADMIN PORTAL · OWNER: ASHA"; }
    @NonNull @Override protected String getFeatureTitle() { return "Platform Settings"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Commission %, express fee (৳), cold-chain surcharge & feature flags"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Commission percentage & delivery fee rules (৳)\n• AI OCR & Cold-Chain routing feature toggles\n• Maintenance mode controls";
    }
}
