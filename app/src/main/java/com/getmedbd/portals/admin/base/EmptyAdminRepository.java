package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;

/**
 * Default {@link AdminRepository} implementation used before Supabase endpoints are wired.
 * Returns {@link DashboardMetrics#emptySynced()} rather than fabricated dummy numbers.
 */
public class EmptyAdminRepository implements AdminRepository {

    @Override
    public void fetchDashboardMetrics(@NonNull AdminDataCallback<DashboardMetrics> callback) {
        callback.onSuccess(DashboardMetrics.emptySynced());
    }
}
