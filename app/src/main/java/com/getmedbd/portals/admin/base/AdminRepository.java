package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;

/**
 * Repository abstraction for Admin Portal data operations.
 * Concrete implementations (e.g., Supabase Retrofit) can be swapped without modifying UI classes.
 */
public interface AdminRepository {

    /**
     * Fetches summary KPI metrics for the Admin Dashboard home screen.
     *
     * @param callback asynchronous result callback
     */
    void fetchDashboardMetrics(@NonNull AdminDataCallback<DashboardMetrics> callback);
}
