package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Pharmacy;
import java.util.List;

/**
 * Shared Operations Admin & SuperAdmin Governance Contract.
 */
public interface GovernanceContract {
    interface Callback<T> {
        void onSuccess(@NonNull T data);
        void onError(@NonNull String message);
    }

    void fetchPendingKycPharmacies(@NonNull Callback<List<Pharmacy>> callback);
    void setPharmacyVerification(@NonNull String pharmacyId, boolean approved, @NonNull Callback<Boolean> callback);
    void fetchAuditTrail(@NonNull Callback<List<String>> callback);

    void submitPharmacyKycApplication(
            @NonNull Pharmacy pharmacy,
            @NonNull List<StorageContract.UploadedObject> documents,
            @NonNull ServiceResult.Listener<Pharmacy> listener
    );

    void submitRiderKycApplication(
            @NonNull DemoModels.RiderApplicant applicant,
            @NonNull List<StorageContract.UploadedObject> documents,
            @NonNull ServiceResult.Listener<DemoModels.RiderApplicant> listener
    );

    void reviewPartnerKycAtomic(
            @NonNull String targetRole,
            @NonNull String entityId,
            boolean approved,
            @NonNull String note,
            @NonNull ServiceResult.Listener<Boolean> listener
    );
}
