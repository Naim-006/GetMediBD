package com.getmedbd.portals.superintendent.audit;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * SuperAdmin Immutable Audit Trail destination foundation (Owner: Asha).
 */
public class AuditFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "SUPERADMIN PORTAL · OWNER: ASHA"; }
    @NonNull @Override protected String getFeatureTitle() { return "Audit Trail"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Cross-portal immutable activity stream & compliance logs"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Chronological events across Customer, Pharmacy, Rider & Admin\n• GovernanceContract.fetchAuditTrail() integration";
    }
}
