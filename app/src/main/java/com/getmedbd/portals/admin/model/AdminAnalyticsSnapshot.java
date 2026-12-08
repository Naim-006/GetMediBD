package com.getmedbd.portals.admin.model;

/**
 * Immutable snapshot of aggregated marketplace metrics computed from Admin repositories.
 */
public final class AdminAnalyticsSnapshot {

    private final int totalUsers;
    private final int verifiedPharmacies;
    private final int pendingKycPharmacies;
    private final int totalPharmacies;
    private final int activeMedicines;
    private final int activeCategories;
    private final int totalOrders;
    private final int deliveredOrders;
    private final int cancelledOrders;
    private final int lowConfidencePrescriptions;
    private final double grossRevenue;
    private final double totalCommission;
    private final double netPayouts;
    private final int openComplaints;
    private final int openDisputes;
    private final int totalTickets;
    private final int resolvedTickets;

    public AdminAnalyticsSnapshot(
            int totalUsers,
            int verifiedPharmacies,
            int pendingKycPharmacies,
            int totalPharmacies,
            int activeMedicines,
            int activeCategories,
            int totalOrders,
            int deliveredOrders,
            int cancelledOrders,
            int lowConfidencePrescriptions,
            double grossRevenue,
            double totalCommission,
            double netPayouts,
            int openComplaints,
            int openDisputes,
            int totalTickets,
            int resolvedTickets
    ) {
        this.totalUsers = totalUsers;
        this.verifiedPharmacies = verifiedPharmacies;
        this.pendingKycPharmacies = pendingKycPharmacies;
        this.totalPharmacies = totalPharmacies;
        this.activeMedicines = activeMedicines;
        this.activeCategories = activeCategories;
        this.totalOrders = totalOrders;
        this.deliveredOrders = deliveredOrders;
        this.cancelledOrders = cancelledOrders;
        this.lowConfidencePrescriptions = lowConfidencePrescriptions;
        this.grossRevenue = grossRevenue;
        this.totalCommission = totalCommission;
        this.netPayouts = netPayouts;
        this.openComplaints = openComplaints;
        this.openDisputes = openDisputes;
        this.totalTickets = totalTickets;
        this.resolvedTickets = resolvedTickets;
    }

    public int getTotalUsers() { return totalUsers; }
    public int getVerifiedPharmacies() { return verifiedPharmacies; }
    public int getPendingKycPharmacies() { return pendingKycPharmacies; }
    public int getTotalPharmacies() { return totalPharmacies; }
    public int getActiveMedicines() { return activeMedicines; }
    public int getActiveCategories() { return activeCategories; }
    public int getTotalOrders() { return totalOrders; }
    public int getDeliveredOrders() { return deliveredOrders; }
    public int getCancelledOrders() { return cancelledOrders; }
    public int getLowConfidencePrescriptions() { return lowConfidencePrescriptions; }
    public double getGrossRevenue() { return grossRevenue; }
    public double getTotalCommission() { return totalCommission; }
    public double getNetPayouts() { return netPayouts; }
    public int getOpenComplaints() { return openComplaints; }
    public int getOpenDisputes() { return openDisputes; }
    public int getTotalTickets() { return totalTickets; }
    public int getResolvedTickets() { return resolvedTickets; }

    public int getOrderFulfillmentPercent() {
        return totalOrders == 0 ? 0 : Math.round((deliveredOrders * 100f) / totalOrders);
    }

    public int getKycApprovalPercent() {
        return totalPharmacies == 0 ? 0 : Math.round((verifiedPharmacies * 100f) / totalPharmacies);
    }

    public int getTicketResolutionPercent() {
        return totalTickets == 0 ? 0 : Math.round((resolvedTickets * 100f) / totalTickets);
    }
}
