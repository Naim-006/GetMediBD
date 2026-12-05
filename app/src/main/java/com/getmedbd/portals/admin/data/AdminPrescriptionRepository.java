package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminPrescriptionRecord;

import java.util.List;

/**
 * Repository contract for Admin Prescription OCR Monitoring &amp; Review operations.
 */
public interface AdminPrescriptionRepository {

    void getAllPrescriptions(@NonNull AdminDataCallback<List<AdminPrescriptionRecord>> callback);

    void verifyPrescription(
            @NonNull String prescriptionId,
            @NonNull AdminDataCallback<AdminPrescriptionRecord> callback
    );

    void flagPrescription(
            @NonNull String prescriptionId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPrescriptionRecord> callback
    );

    void rejectPrescription(
            @NonNull String prescriptionId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPrescriptionRecord> callback
    );
}
