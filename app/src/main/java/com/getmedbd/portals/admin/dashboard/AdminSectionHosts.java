package com.getmedbd.portals.admin.dashboard;

import androidx.annotation.NonNull;
import com.getmedbd.portals.admin.complaints.ComplaintsFragment;
import com.getmedbd.portals.admin.medicines.AdminMedicinesFragment;
import com.getmedbd.portals.admin.orders.AdminOrdersFragment;
import com.getmedbd.portals.admin.payments.PaymentsFragment;
import com.getmedbd.portals.admin.pharmacies.AdminPharmaciesFragment;
import com.getmedbd.portals.admin.prescriptions.AdminPrescriptionsFragment;
import com.getmedbd.portals.admin.reports.ReportsFragment;
import com.getmedbd.portals.admin.users.UsersFragment;
import com.getmedbd.ui.components.PortalSectionHostFragment;
import java.util.Arrays;
import java.util.List;

/**
 * Grouped secondary-navigation hosts for the 5 primary Admin Portal destinations.
 */
public final class AdminSectionHosts {

    private AdminSectionHosts() {}

    public static class OrdersHostFragment extends PortalSectionHostFragment {
        @NonNull
        @Override
        protected List<SectionSpec> getSections() {
            return Arrays.asList(
                    new SectionSpec("Orders Queue", AdminOrdersFragment::new),
                    new SectionSpec("Rx Compliance Audit", AdminPrescriptionsFragment::new)
            );
        }
    }

    public static class DirectoryHostFragment extends PortalSectionHostFragment {
        @NonNull
        @Override
        protected List<SectionSpec> getSections() {
            return Arrays.asList(
                    new SectionSpec("Pharmacies KYC", AdminPharmaciesFragment::new),
                    new SectionSpec("Customers & Riders", UsersFragment::new)
            );
        }
    }

    public static class MarketHostFragment extends PortalSectionHostFragment {
        @NonNull
        @Override
        protected List<SectionSpec> getSections() {
            return Arrays.asList(
                    new SectionSpec("Catalog & Coupons", AdminMedicinesFragment::new),
                    new SectionSpec("Payments & COD", PaymentsFragment::new)
            );
        }
    }

    public static class SupportHostFragment extends PortalSectionHostFragment {
        @NonNull
        @Override
        protected List<SectionSpec> getSections() {
            return Arrays.asList(
                    new SectionSpec("Disputes & Reviews", ComplaintsFragment::new),
                    new SectionSpec("Analytics Reports", ReportsFragment::new)
            );
        }
    }
}
