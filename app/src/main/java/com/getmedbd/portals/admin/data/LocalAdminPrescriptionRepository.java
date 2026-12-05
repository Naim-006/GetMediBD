package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminPrescriptionRecord;
import com.getmedbd.portals.admin.model.PrescriptionReviewStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link AdminPrescriptionRepository} backed by an empty in-memory collection.
 * Starts empty (no fake records) while keeping verify, flag, and reject operations
 * functional until Supabase Retrofit endpoints are wired.
 */
public class LocalAdminPrescriptionRepository implements AdminPrescriptionRepository {

    private final Map<String, AdminPrescriptionRecord> store = new LinkedHashMap<>();

    /**
     * TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/prescriptions?select=*
     */
    @Override
    public void getAllPrescriptions(
            @NonNull AdminDataCallback<List<AdminPrescriptionRecord>> callback
    ) {
        callback.onSuccess(new ArrayList<>(store.values()));
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/prescriptions?id=eq.<prescriptionId>
     */
    @Override
    public void verifyPrescription(
            @NonNull String prescriptionId,
            @NonNull AdminDataCallback<AdminPrescriptionRecord> callback
    ) {
        updateReview(prescriptionId, PrescriptionReviewStatus.VERIFIED, null, callback);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/prescriptions?id=eq.<prescriptionId>
     */
    @Override
    public void flagPrescription(
            @NonNull String prescriptionId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPrescriptionRecord> callback
    ) {
        updateReview(prescriptionId, PrescriptionReviewStatus.FLAGGED, note.trim(), callback);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/prescriptions?id=eq.<prescriptionId>
     */
    @Override
    public void rejectPrescription(
            @NonNull String prescriptionId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPrescriptionRecord> callback
    ) {
        updateReview(prescriptionId, PrescriptionReviewStatus.REJECTED, note.trim(), callback);
    }

    private void updateReview(
            @NonNull String prescriptionId,
            @NonNull PrescriptionReviewStatus status,
            @Nullable String note,
            @NonNull AdminDataCallback<AdminPrescriptionRecord> callback
    ) {
        AdminPrescriptionRecord existing = store.get(prescriptionId);
        if (existing == null) {
            callback.onError("Prescription record not found: " + prescriptionId);
            return;
        }
        AdminPrescriptionRecord updated = existing.withReviewDecision(status, note);
        store.put(prescriptionId, updated);
        callback.onSuccess(updated);
    }
}
