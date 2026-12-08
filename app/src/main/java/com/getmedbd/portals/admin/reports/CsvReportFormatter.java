package com.getmedbd.portals.admin.reports;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.model.AdminAnalyticsSnapshot;
import com.getmedbd.portals.admin.model.ReportPeriod;

import java.util.Locale;

/**
 * Formats {@link AdminAnalyticsSnapshot} as comma-separated CSV rows for spreadsheet export.
 */
public class CsvReportFormatter implements ReportFormatter {

    @NonNull
    @Override
    public String format(@NonNull AdminAnalyticsSnapshot s, @NonNull ReportPeriod period) {
        return "metric,value,period\n"
                + "total_users," + s.getTotalUsers() + "," + period.name() + "\n"
                + "verified_pharmacies," + s.getVerifiedPharmacies() + "," + period.name() + "\n"
                + "pending_kyc_pharmacies," + s.getPendingKycPharmacies() + "," + period.name() + "\n"
                + "active_medicines," + s.getActiveMedicines() + "," + period.name() + "\n"
                + "active_categories," + s.getActiveCategories() + "," + period.name() + "\n"
                + "total_orders," + s.getTotalOrders() + "," + period.name() + "\n"
                + "delivered_orders," + s.getDeliveredOrders() + "," + period.name() + "\n"
                + "cancelled_orders," + s.getCancelledOrders() + "," + period.name() + "\n"
                + "low_confidence_rx," + s.getLowConfidencePrescriptions() + "," + period.name() + "\n"
                + String.format(Locale.US, "gross_revenue,%.2f,%s\n", s.getGrossRevenue(), period.name())
                + String.format(Locale.US, "total_commission,%.2f,%s\n", s.getTotalCommission(), period.name())
                + String.format(Locale.US, "net_payouts,%.2f,%s\n", s.getNetPayouts(), period.name())
                + "open_complaints," + s.getOpenComplaints() + "," + period.name() + "\n"
                + "open_disputes," + s.getOpenDisputes() + "," + period.name() + "\n";
    }
}
