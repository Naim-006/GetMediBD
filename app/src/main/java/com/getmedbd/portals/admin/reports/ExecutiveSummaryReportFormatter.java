package com.getmedbd.portals.admin.reports;

import androidx.annotation.NonNull;

import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.portals.admin.model.AdminAnalyticsSnapshot;
import com.getmedbd.portals.admin.model.ReportPeriod;

/**
 * Formats {@link AdminAnalyticsSnapshot} as a human-readable executive summary report.
 */
public class ExecutiveSummaryReportFormatter implements ReportFormatter {

    @NonNull
    @Override
    public String format(@NonNull AdminAnalyticsSnapshot s, @NonNull ReportPeriod period) {
        return "GetMediBD Operations Report (" + period.name() + ")\n"
                + "====================================\n"
                + "Users: " + s.getTotalUsers() + "\n"
                + "Pharmacies: " + s.getVerifiedPharmacies() + " verified / "
                + s.getPendingKycPharmacies() + " pending KYC\n"
                + "Catalog: " + s.getActiveMedicines() + " medicines in "
                + s.getActiveCategories() + " categories\n"
                + "Orders: " + s.getTotalOrders() + " total ("
                + s.getDeliveredOrders() + " delivered, "
                + s.getCancelledOrders() + " cancelled)\n"
                + "Low-Confidence Rx: " + s.getLowConfidencePrescriptions() + "\n"
                + "Gross Revenue: " + CurrencyUtils.formatBdtExact(s.getGrossRevenue()) + "\n"
                + "Platform Commission: " + CurrencyUtils.formatBdtExact(s.getTotalCommission()) + "\n"
                + "Pharmacy Net Payouts: " + CurrencyUtils.formatBdtExact(s.getNetPayouts()) + "\n"
                + "Open Tickets: " + s.getOpenComplaints() + " complaints, "
                + s.getOpenDisputes() + " disputes ("
                + s.getTicketResolutionPercent() + "% resolved)\n";
    }
}
