package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminPharmacyRecord;
import com.getmedbd.portals.admin.model.VerificationStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link AdminPharmacyRepository} backed by an empty in-memory collection.
 * Starts empty so the UI cleanly displays its empty state until Supabase Retrofit
 * endpoints are connected.
 */
public class LocalAdminPharmacyRepository implements AdminPharmacyRepository {

    private final Map<String, AdminPharmacyRecord> store = new LinkedHashMap<>();

    @Override
    public void fetchPharmacies(@NonNull AdminDataCallback<List<AdminPharmacyRecord>> callback) {
        // TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/pharmacies?select=*
        callback.onSuccess(new ArrayList<>(store.values()));
    }

    @Override
    public void approvePharmacy(
            @NonNull String pharmacyId,
            @NonNull AdminDataCallback<AdminPharmacyRecord> callback
    ) {
        // TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/pharmacies?id=eq.<pharmacyId>
        updateStatus(pharmacyId, VerificationStatus.VERIFIED, null, callback);
    }

    @Override
    public void rejectPharmacy(
            @NonNull String pharmacyId,
            @NonNull String reason,
            @NonNull AdminDataCallback<AdminPharmacyRecord> callback
    ) {
        // TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/pharmacies?id=eq.<pharmacyId>
        updateStatus(pharmacyId, VerificationStatus.REJECTED, reason.trim(), callback);
    }

    @Override
    public void suspendPharmacy(
            @NonNull String pharmacyId,
            @NonNull AdminDataCallback<AdminPharmacyRecord> callback
    ) {
        // TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/pharmacies?id=eq.<pharmacyId>
        updateStatus(pharmacyId, VerificationStatus.SUSPENDED, null, callback);
    }

    private void updateStatus(
            @NonNull String pharmacyId,
            @NonNull VerificationStatus status,
            String rejectionReason,
            @NonNull AdminDataCallback<AdminPharmacyRecord> callback
    ) {
        AdminPharmacyRecord existing = store.get(pharmacyId);
        if (existing == null) {
            callback.onError("Pharmacy record not found: " + pharmacyId);
            return;
        }
        AdminPharmacyRecord updated = existing.withStatus(status, rejectionReason);
        store.put(pharmacyId, updated);
        callback.onSuccess(updated);
    }
}
