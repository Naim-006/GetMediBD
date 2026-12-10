package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.PrescriptionMatchResult;
import java.util.List;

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

    void submitPrescriptionWithAttachment(
            @NonNull String pharmacyId,
            @NonNull String customerName,
            @NonNull String area,
            @Nullable String doctorName,
            @Nullable String hospital,
            @NonNull List<DemoModels.DetectedLine> items,
            @Nullable StorageContract.UploadedObject attachment,
            @NonNull ServiceResult.Listener<DemoModels.DemoPrescription> listener
    );
}
