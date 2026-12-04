package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Immutable value object encapsulating Admin Dashboard KPI metrics.
 * Uses {@code null} counts to represent an unsynced/empty state without fake placeholder numbers.
 */
public final class DashboardMetrics {

    private static final String PLACEHOLDER = "—";

    @Nullable
    private final Integer totalUsers;
    @Nullable
    private final Integer pendingPharmacies;
    @Nullable
    private final Integer activeOrders;
    @Nullable
    private final Integer openComplaints;
    private final boolean synced;

    public DashboardMetrics(
            @Nullable Integer totalUsers,
            @Nullable Integer pendingPharmacies,
            @Nullable Integer activeOrders,
            @Nullable Integer openComplaints,
            boolean synced
    ) {
        this.totalUsers = totalUsers;
        this.pendingPharmacies = pendingPharmacies;
        this.activeOrders = activeOrders;
        this.openComplaints = openComplaints;
        this.synced = synced;
    }

    /**
     * Creates an empty, not-yet-synced metrics instance displaying {@code "—"} for all KPIs.
     */
    @NonNull
    public static DashboardMetrics emptySynced() {
        return new DashboardMetrics(null, null, null, null, false);
    }

    @Nullable
    public Integer getTotalUsers() {
        return totalUsers;
    }

    @Nullable
    public Integer getPendingPharmacies() {
        return pendingPharmacies;
    }

    @Nullable
    public Integer getActiveOrders() {
        return activeOrders;
    }

    @Nullable
    public Integer getOpenComplaints() {
        return openComplaints;
    }

    public boolean isSynced() {
        return synced;
    }

    @NonNull
    public String getTotalUsersDisplay() {
        return formatMetric(totalUsers);
    }

    @NonNull
    public String getPendingPharmaciesDisplay() {
        return formatMetric(pendingPharmacies);
    }

    @NonNull
    public String getActiveOrdersDisplay() {
        return formatMetric(activeOrders);
    }

    @NonNull
    public String getOpenComplaintsDisplay() {
        return formatMetric(openComplaints);
    }

    @NonNull
    private String formatMetric(@Nullable Integer value) {
        return value == null ? PLACEHOLDER : String.valueOf(value);
    }
}
