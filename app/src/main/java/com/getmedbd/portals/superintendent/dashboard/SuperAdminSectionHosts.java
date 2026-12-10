package com.getmedbd.portals.superintendent.dashboard;

import androidx.annotation.NonNull;
import com.getmedbd.portals.admin.reports.ReportsFragment;
import com.getmedbd.portals.superintendent.admins.AdminsFragment;
import com.getmedbd.portals.superintendent.audit.AuditFragment;
import com.getmedbd.portals.superintendent.permissions.PermissionsFragment;
import com.getmedbd.portals.superintendent.security.SecurityFragment;
import com.getmedbd.portals.superintendent.settings.SettingsFragment;
import com.getmedbd.ui.components.PortalSectionHostFragment;
import java.util.Arrays;
import java.util.List;

/**
 * Grouped secondary-navigation hosts for the 4 primary SuperAdmin governance destinations.
 */
public final class SuperAdminSectionHosts {

    private SuperAdminSectionHosts() {}

    public static class AccessHostFragment extends PortalSectionHostFragment {
        @NonNull
        @Override
        protected List<SectionSpec> getSections() {
            return Arrays.asList(
                    new SectionSpec("Admins & Users", AdminsFragment::new),
                    new SectionSpec("RBAC Permissions", PermissionsFragment::new)
            );
        }
    }

    public static class FinanceHostFragment extends PortalSectionHostFragment {
        @NonNull
        @Override
        protected List<SectionSpec> getSections() {
            return Arrays.asList(
                    new SectionSpec("Fees & Gateways", SettingsFragment::new),
                    new SectionSpec("Global Analytics", ReportsFragment::new)
            );
        }
    }

    public static class SystemHostFragment extends PortalSectionHostFragment {
        @NonNull
        @Override
        protected List<SectionSpec> getSections() {
            return Arrays.asList(
                    new SectionSpec("Security & Flags", SecurityFragment::new),
                    new SectionSpec("Audit Trail", AuditFragment::new)
            );
        }
    }
}
