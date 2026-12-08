package com.getmedbd.portals.superintendent.security;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * SuperAdmin Security & Compliance destination foundation (Owner: Asha).
 */
public class SecurityFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "SUPERADMIN PORTAL · OWNER: ASHA"; }
    @NonNull @Override protected String getFeatureTitle() { return "Security & Sessions"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Session policies, suspicious access alerts & key rotation"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Active privileged session monitoring\n• 2FA enforcement & anomaly alerts";
    }
}
