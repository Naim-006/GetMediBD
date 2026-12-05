package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AccountStatus;
import com.getmedbd.portals.admin.model.AdminUserRecord;

import java.util.List;

/**
 * Repository contract for Admin User Management operations.
 * Decouples {@link com.getmedbd.portals.admin.users.UsersFragment} from the underlying data source.
 */
public interface AdminUserRepository {

    /**
     * Fetches all platform user records.
     */
    void fetchUsers(@NonNull AdminDataCallback<List<AdminUserRecord>> callback);

    /**
     * Updates the {@link AccountStatus} (e.g., ACTIVE or SUSPENDED) for a user account.
     */
    void updateUserStatus(
            @NonNull String userId,
            @NonNull AccountStatus newStatus,
            @NonNull AdminDataCallback<AdminUserRecord> callback
    );
}
