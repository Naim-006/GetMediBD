package com.getmedbd.portals.admin.users;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminListFragment;

/**
 * Admin module fragment for managing platform user accounts.
 */
public class UsersFragment extends BaseAdminListFragment {

    @NonNull
    @Override
    protected AdminSection getAdminSection() {
        return AdminSection.USERS;
    }
}
