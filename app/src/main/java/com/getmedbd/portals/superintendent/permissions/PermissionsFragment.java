package com.getmedbd.portals.superintendent.permissions;

import androidx.annotation.NonNull;
import com.getmedbd.ui.components.PortalPlaceholderFragment;

/**
 * SuperAdmin RBAC Permissions Matrix destination foundation (Owner: Asha).
 */
public class PermissionsFragment extends PortalPlaceholderFragment {
    @Override protected boolean applyStatusBarInset() { return false; }
    @NonNull @Override protected String getPortalBadge() { return "SUPERADMIN PORTAL · OWNER: ASHA"; }
    @NonNull @Override protected String getFeatureTitle() { return "RBAC Matrix"; }
    @NonNull @Override protected String getFeatureSubtitle() { return "Configure role-based capabilities for Admin, Pharmacist, Vendor & Rider"; }
    @NonNull @Override protected String getFeatureScopeBullets() {
        return "• Role capability switches (KYC approval, Rx override, COD collection)\n• GovernanceContract synchronization";
    }
}
