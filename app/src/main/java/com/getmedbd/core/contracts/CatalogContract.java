package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Pharmacy;
import java.util.List;

/**
 * Shared Multi-Vendor Catalog & Pharmacy Discovery Contract.
 */
public interface CatalogContract {
    interface Callback<T> {
        void onSuccess(@NonNull T data);
        void onError(@NonNull String message);
    }

    void fetchMedicines(@NonNull String category, @NonNull Callback<List<Medicine>> callback);
    void fetchCategories(@NonNull Callback<List<String>> callback);
    void searchMedicines(@NonNull String query, @NonNull Callback<List<Medicine>> callback);
    void fetchVerifiedPharmacies(@NonNull String zone, @NonNull Callback<List<Pharmacy>> callback);
    void fetchPharmacyCatalog(@NonNull String pharmacyId, @NonNull Callback<List<Medicine>> callback);

    void adjustStockAtomic(@NonNull String medicineId, int delta, @NonNull String reason, @NonNull ServiceResult.Listener<Integer> listener);
    void saveMedicineSku(@NonNull Medicine medicine, @NonNull ServiceResult.Listener<Medicine> listener);
}
