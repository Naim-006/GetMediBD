package com.getmedbd.portals.admin.reports;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminListFragment;

/**
 * Admin module fragment for viewing platform reports and analytics.
 */
public class ReportsFragment extends BaseAdminListFragment {

    @NonNull
    @Override
    protected AdminSection getAdminSection() {
        return AdminSection.REPORTS;
    }
}
