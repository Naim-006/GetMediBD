package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminMedicineRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Default {@link AdminMedicineRepository} backed by an empty in-memory store.
 * Starts empty (no fake pre-populated records) while supporting live in-session
 * Add, Update, Toggle, and Delete operations until Supabase Retrofit is connected.
 */
public class LocalAdminMedicineRepository implements AdminMedicineRepository {

    private final Map<String, AdminMedicineRecord> store = new LinkedHashMap<>();

    /**
     * TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/medicines?select=*
     */
    @Override
    public void getAllMedicines(@NonNull AdminDataCallback<List<AdminMedicineRecord>> callback) {
        callback.onSuccess(new ArrayList<>(store.values()));
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit POST /rest/v1/medicines
     */
    @Override
    public void addMedicine(
            @NonNull AdminMedicineRecord medicine,
            @NonNull AdminDataCallback<AdminMedicineRecord> callback
    ) {
        String id = medicine.getId().trim().isEmpty()
                ? UUID.randomUUID().toString()
                : medicine.getId();
        String createdAt = medicine.getCreatedAt().trim().isEmpty()
                ? formatNow()
                : medicine.getCreatedAt();

        AdminMedicineRecord saved = new AdminMedicineRecord(
                id,
                medicine.getBrandName(),
                medicine.getGenericName(),
                medicine.getStrength(),
                medicine.getDosageForm(),
                medicine.getManufacturer(),
                medicine.getCategoryId(),
                medicine.getCategoryName(),
                medicine.getUnitPrice(),
                medicine.isPrescriptionRequired(),
                medicine.isActive(),
                createdAt
        );
        store.put(id, saved);
        callback.onSuccess(saved);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/medicines?id=eq.<id>
     */
    @Override
    public void updateMedicine(
            @NonNull AdminMedicineRecord medicine,
            @NonNull AdminDataCallback<AdminMedicineRecord> callback
    ) {
        if (!store.containsKey(medicine.getId())) {
            callback.onError("Medicine record not found: " + medicine.getId());
            return;
        }
        store.put(medicine.getId(), medicine);
        callback.onSuccess(medicine);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/medicines?id=eq.<id>
     */
    @Override
    public void toggleMedicineActive(
            @NonNull String medicineId,
            @NonNull AdminDataCallback<AdminMedicineRecord> callback
    ) {
        AdminMedicineRecord existing = store.get(medicineId);
        if (existing == null) {
            callback.onError("Medicine record not found: " + medicineId);
            return;
        }
        AdminMedicineRecord updated = existing.withActive(!existing.isActive());
        store.put(medicineId, updated);
        callback.onSuccess(updated);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit DELETE /rest/v1/medicines?id=eq.<id>
     */
    @Override
    public void deleteMedicine(
            @NonNull String medicineId,
            @NonNull AdminDataCallback<Boolean> callback
    ) {
        AdminMedicineRecord removed = store.remove(medicineId);
        if (removed == null) {
            callback.onError("Medicine record not found: " + medicineId);
            return;
        }
        callback.onSuccess(true);
    }

    @NonNull
    private String formatNow() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
    }
}
