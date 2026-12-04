package com.getmedbd.portals.admin.prescriptions;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminListFragment;

/**
 * Admin module fragment for reviewing flagged prescription matches.
 */
public class AdminPrescriptionsFragment extends BaseAdminListFragment {

    @NonNull
    @Override
    protected AdminSection getAdminSection() {
        return AdminSection.PRESCRIPTIONS;
    }
}
