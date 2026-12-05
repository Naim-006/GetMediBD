package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AccountStatus;
import com.getmedbd.portals.admin.model.AdminUserRecord;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link AdminUserRepository} backed by an empty in-memory collection.
 * Starts empty so the UI cleanly displays its empty state until Supabase Retrofit
 * endpoints are connected.
 */
public class LocalAdminUserRepository implements AdminUserRepository {

    private final Map<String, AdminUserRecord> store = new LinkedHashMap<>();

    @Override
    public void fetchUsers(@NonNull AdminDataCallback<List<AdminUserRecord>> callback) {
        // TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/users?select=*
        callback.onSuccess(new ArrayList<>(store.values()));
    }

    @Override
    public void updateUserStatus(
            @NonNull String userId,
            @NonNull AccountStatus newStatus,
            @NonNull AdminDataCallback<AdminUserRecord> callback
    ) {
        // TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/users?id=eq.<userId>
        AdminUserRecord existing = store.get(userId);
        if (existing == null) {
            callback.onError("User record not found: " + userId);
            return;
        }
        AdminUserRecord updated = existing.withStatus(newStatus);
        store.put(userId, updated);
        callback.onSuccess(updated);
    }
}
