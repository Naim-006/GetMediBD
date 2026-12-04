package com.getmedbd.portals.admin.pharmacies;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminListFragment;

/**
 * Admin module fragment for verifying and managing pharmacy partners.
 */
public class AdminPharmaciesFragment extends BaseAdminListFragment {

    @NonNull
    @Override
    protected AdminSection getAdminSection() {
        return AdminSection.PHARMACIES;
    }
}
