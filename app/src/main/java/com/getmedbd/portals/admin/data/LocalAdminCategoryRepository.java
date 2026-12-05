package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminCategoryRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Default {@link AdminCategoryRepository} backed by an empty in-memory store.
 * Starts empty (no fake pre-populated records) while supporting live in-session
 * Add, Update, Toggle, and Delete operations until Supabase Retrofit is connected.
 */
public class LocalAdminCategoryRepository implements AdminCategoryRepository {

    private final Map<String, AdminCategoryRecord> store = new LinkedHashMap<>();

    /**
     * TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/medicine_categories?select=*
     */
    @Override
    public void getAllCategories(@NonNull AdminDataCallback<List<AdminCategoryRecord>> callback) {
        callback.onSuccess(new ArrayList<>(store.values()));
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit POST /rest/v1/medicine_categories
     */
    @Override
    public void addCategory(
            @NonNull AdminCategoryRecord category,
            @NonNull AdminDataCallback<AdminCategoryRecord> callback
    ) {
        String id = category.getId().trim().isEmpty()
                ? UUID.randomUUID().toString()
                : category.getId();
        String createdAt = category.getCreatedAt().trim().isEmpty()
                ? formatNow()
                : category.getCreatedAt();

        AdminCategoryRecord saved = new AdminCategoryRecord(
                id,
                category.getName(),
                category.getDescription(),
                category.isActive(),
                category.getMedicineCount(),
                createdAt
        );
        store.put(id, saved);
        callback.onSuccess(saved);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/medicine_categories?id=eq.<id>
     */
    @Override
    public void updateCategory(
            @NonNull AdminCategoryRecord category,
            @NonNull AdminDataCallback<AdminCategoryRecord> callback
    ) {
        if (!store.containsKey(category.getId())) {
            callback.onError("Category record not found: " + category.getId());
            return;
        }
        store.put(category.getId(), category);
        callback.onSuccess(category);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/medicine_categories?id=eq.<id>
     */
    @Override
    public void toggleCategoryActive(
            @NonNull String categoryId,
            @NonNull AdminDataCallback<AdminCategoryRecord> callback
    ) {
        AdminCategoryRecord existing = store.get(categoryId);
        if (existing == null) {
            callback.onError("Category record not found: " + categoryId);
            return;
        }
        AdminCategoryRecord updated = existing.withActive(!existing.isActive());
        store.put(categoryId, updated);
        callback.onSuccess(updated);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit DELETE /rest/v1/medicine_categories?id=eq.<id>
     */
    @Override
    public void deleteCategory(
            @NonNull String categoryId,
            @NonNull AdminDataCallback<Boolean> callback
    ) {
        AdminCategoryRecord removed = store.remove(categoryId);
        if (removed == null) {
            callback.onError("Category record not found: " + categoryId);
            return;
        }
        callback.onSuccess(true);
    }

    @NonNull
    private String formatNow() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
    }
}
