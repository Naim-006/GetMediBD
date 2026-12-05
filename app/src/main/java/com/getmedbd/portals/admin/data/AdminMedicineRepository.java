package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminMedicineRecord;

import java.util.List;

/**
 * Repository contract for Admin Medicine Catalog CRUD operations.
 */
public interface AdminMedicineRepository {

    void getAllMedicines(@NonNull AdminDataCallback<List<AdminMedicineRecord>> callback);

    void addMedicine(
            @NonNull AdminMedicineRecord medicine,
            @NonNull AdminDataCallback<AdminMedicineRecord> callback
    );

    void updateMedicine(
            @NonNull AdminMedicineRecord medicine,
            @NonNull AdminDataCallback<AdminMedicineRecord> callback
    );

    void toggleMedicineActive(
            @NonNull String medicineId,
            @NonNull AdminDataCallback<AdminMedicineRecord> callback
    );

    void deleteMedicine(
            @NonNull String medicineId,
            @NonNull AdminDataCallback<Boolean> callback
    );
}
