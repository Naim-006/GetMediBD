package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminCategoryRecord;

import java.util.List;

/**
 * Repository contract for Admin Medicine Category CRUD operations.
 */
public interface AdminCategoryRepository {

    void getAllCategories(@NonNull AdminDataCallback<List<AdminCategoryRecord>> callback);

    void addCategory(
            @NonNull AdminCategoryRecord category,
            @NonNull AdminDataCallback<AdminCategoryRecord> callback
    );

    void updateCategory(
            @NonNull AdminCategoryRecord category,
            @NonNull AdminDataCallback<AdminCategoryRecord> callback
    );

    void toggleCategoryActive(
            @NonNull String categoryId,
            @NonNull AdminDataCallback<AdminCategoryRecord> callback
    );

    void deleteCategory(
            @NonNull String categoryId,
            @NonNull AdminDataCallback<Boolean> callback
    );
}
