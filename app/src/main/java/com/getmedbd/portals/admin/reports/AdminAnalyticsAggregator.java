package com.getmedbd.portals.admin.reports;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminAnalyticsSnapshot;
import com.getmedbd.portals.admin.model.AdminCategoryRecord;
import com.getmedbd.portals.admin.model.AdminComplaintRecord;
import com.getmedbd.portals.admin.model.AdminMedicineRecord;
import com.getmedbd.portals.admin.model.AdminOrderRecord;
import com.getmedbd.portals.admin.model.AdminPaymentRecord;
import com.getmedbd.portals.admin.model.AdminPharmacyRecord;
import com.getmedbd.portals.admin.model.AdminPrescriptionRecord;
import com.getmedbd.portals.admin.model.AdminUserRecord;
import com.getmedbd.portals.admin.model.OrderStatus;
import com.getmedbd.portals.admin.model.PaymentStatus;
import com.getmedbd.portals.admin.model.TicketStatus;
import com.getmedbd.portals.admin.model.TicketType;
import com.getmedbd.portals.admin.model.VerificationStatus;

import java.util.Collections;
import java.util.List;

/**
 * Aggregates live metrics across all Admin Portal repositories into an {@link AdminAnalyticsSnapshot}.
 */
public final class AdminAnalyticsAggregator {

    @NonNull
    private final AdminRepositoryProvider provider;

    public AdminAnalyticsAggregator(@NonNull AdminRepositoryProvider provider) {
        this.provider = provider;
    }

    public void computeSnapshot(@NonNull AdminDataCallback<AdminAnalyticsSnapshot> callback) {
        final List<AdminUserRecord> users = fetchSync(provider.getUserRepository()::fetchUsers);
        final List<AdminPharmacyRecord> pharmacies =
                fetchSync(provider.getPharmacyRepository()::fetchPharmacies);
        final List<AdminMedicineRecord> medicines =
                fetchSync(provider.getMedicineRepository()::getAllMedicines);
        final List<AdminCategoryRecord> categories =
                fetchSync(provider.getCategoryRepository()::getAllCategories);
        final List<AdminOrderRecord> orders =
                fetchSync(provider.getOrderRepository()::getAllOrders);
        final List<AdminPrescriptionRecord> prescriptions =
                fetchSync(provider.getPrescriptionRepository()::getAllPrescriptions);
        final List<AdminPaymentRecord> payments =
                fetchSync(provider.getPaymentRepository()::getAllPayments);
        final List<AdminComplaintRecord> tickets =
                fetchSync(provider.getComplaintRepository()::getAllTickets);

        int verifiedPharmacies = 0;
        int pendingKyc = 0;
        for (AdminPharmacyRecord p : pharmacies) {
            if (p.getStatus() == VerificationStatus.VERIFIED) verifiedPharmacies++;
            else if (p.getStatus() == VerificationStatus.PENDING) pendingKyc++;
        }

        int activeMedicines = 0;
        for (AdminMedicineRecord m : medicines) {
            if (m.isActive()) activeMedicines++;
        }

        int activeCategories = 0;
        for (AdminCategoryRecord c : categories) {
            if (c.isActive()) activeCategories++;
        }

        int deliveredOrders = 0;
        int cancelledOrders = 0;
        for (AdminOrderRecord o : orders) {
            if (o.getOrderStatus() == OrderStatus.DELIVERED) deliveredOrders++;
            else if (o.getOrderStatus() == OrderStatus.CANCELLED) cancelledOrders++;
        }

        int lowConfidenceRx = 0;
        for (AdminPrescriptionRecord rx : prescriptions) {
            if (rx.isLowConfidence()) lowConfidenceRx++;
        }

        double grossRevenue = 0.0;
        double totalCommission = 0.0;
        double netPayouts = 0.0;
        for (AdminPaymentRecord pay : payments) {
            if (pay.getPaymentStatus() != PaymentStatus.FAILED
                    && pay.getPaymentStatus() != PaymentStatus.REFUNDED) {
                grossRevenue += pay.getGrossAmount();
                totalCommission += pay.getCommissionAmount();
                netPayouts += pay.getNetPayoutAmount();
            }
        }

        int openComplaints = 0;
        int openDisputes = 0;
        int resolvedTickets = 0;
        for (AdminComplaintRecord t : tickets) {
            boolean closed = t.getStatus() == TicketStatus.RESOLVED
                    || t.getStatus() == TicketStatus.DISMISSED;
            if (closed) {
                resolvedTickets++;
            } else if (t.getTicketType() == TicketType.DISPUTE) {
                openDisputes++;
            } else {
                openComplaints++;
            }
        }

        callback.onSuccess(new AdminAnalyticsSnapshot(
                users.size(),
                verifiedPharmacies,
                pendingKyc,
                pharmacies.size(),
                activeMedicines,
                activeCategories,
                orders.size(),
                deliveredOrders,
                cancelledOrders,
                lowConfidenceRx,
                grossRevenue,
                totalCommission,
                netPayouts,
                openComplaints,
                openDisputes,
                tickets.size(),
                resolvedTickets
        ));
    }

    private interface ListFetcher<T> {
        void fetch(@NonNull AdminDataCallback<List<T>> cb);
    }

    @NonNull
    @SuppressWarnings("unchecked")
    private <T> List<T> fetchSync(@NonNull ListFetcher<T> fetcher) {
        final Object[] holder = new Object[1];
        fetcher.fetch(new AdminDataCallback<List<T>>() {
            @Override
            public void onSuccess(@NonNull List<T> data) {
                holder[0] = data;
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                holder[0] = Collections.emptyList();
            }
        });
        return holder[0] != null ? (List<T>) holder[0] : Collections.emptyList();
    }
}
