package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import com.getmedbd.db.models.Pharmacy;
import java.util.List;

/**
 * Shared Operations Admin & SuperAdmin Governance Contract (Rezuan & Asha).
 */
public interface GovernanceContract {
    interface Callback<T> {
        void onSuccess(@NonNull T data);
        void onError(@NonNull String message);
    }

    void fetchPendingKycPharmacies(@NonNull Callback<List<Pharmacy>> callback);
    void setPharmacyVerification(@NonNull String pharmacyId, boolean approved, @NonNull Callback<Boolean> callback);
    void fetchAuditTrail(@NonNull Callback<List<String>> callback);
}
