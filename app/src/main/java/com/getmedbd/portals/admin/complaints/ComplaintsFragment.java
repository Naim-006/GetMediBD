package com.getmedbd.portals.admin.complaints;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminListFragment;

/**
 * Admin module fragment for resolving customer and partner complaints.
 */
public class ComplaintsFragment extends BaseAdminListFragment {

    @NonNull
    @Override
    protected AdminSection getAdminSection() {
        return AdminSection.COMPLAINTS;
    }
}
