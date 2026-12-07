package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import com.getmedbd.db.models.PrescriptionMatchResult;

/**
 * Shared Prescription Upload, OCR Digitization, and Pharmacist Review Contract.
 */
public interface PrescriptionContract {
    interface Callback<T> {
        void onSuccess(@NonNull T data);
        void onError(@NonNull String message);
    }

    void submitPrescriptionImage(@NonNull String localUri, @NonNull String customerId, @NonNull Callback<PrescriptionMatchResult> callback);
    void updatePrescriptionReview(@NonNull String prescriptionId, @NonNull String decision, @NonNull String clinicalNotes, @NonNull Callback<Boolean> callback);
}
