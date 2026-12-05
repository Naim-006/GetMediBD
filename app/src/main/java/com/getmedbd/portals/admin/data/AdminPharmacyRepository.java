package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminPharmacyRecord;

import java.util.List;

/**
 * Repository contract for Admin Pharmacy Management &amp; Verification operations.
 * Implementations can be backed by local in-memory storage or Supabase Retrofit APIs
 * without changing UI fragments or dialogs.
 */
public interface AdminPharmacyRepository {

    /**
     * Fetches all pharmacy records for admin review.
     */
    void fetchPharmacies(@NonNull AdminDataCallback<List<AdminPharmacyRecord>> callback);

    /**
     * Approves a pending or rejected pharmacy application.
     */
    void approvePharmacy(
            @NonNull String pharmacyId,
            @NonNull AdminDataCallback<AdminPharmacyRecord> callback
    );

    /**
     * Rejects a pharmacy application with a mandatory admin-provided reason.
     */
    void rejectPharmacy(
            @NonNull String pharmacyId,
            @NonNull String reason,
            @NonNull AdminDataCallback<AdminPharmacyRecord> callback
    );

    /**
     * Suspends a verified pharmacy partner.
     */
    void suspendPharmacy(
            @NonNull String pharmacyId,
            @NonNull AdminDataCallback<AdminPharmacyRecord> callback
    );
}
