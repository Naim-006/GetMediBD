package com.getmedbd.portals.admin.medicines;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminListFragment;

/**
 * Admin module fragment for auditing the medicine catalog and pricing.
 */
public class AdminMedicinesFragment extends BaseAdminListFragment {

    @NonNull
    @Override
    protected AdminSection getAdminSection() {
        return AdminSection.MEDICINES;
    }
}
