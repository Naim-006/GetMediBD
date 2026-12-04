package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;

/**
 * Generic asynchronous callback contract for Admin Portal data operations.
 *
 * @param <T> payload type returned on success
 */
public interface AdminDataCallback<T> {

    /**
     * Invoked when the requested data is retrieved successfully.
     *
     * @param data loaded result
     */
    void onSuccess(@NonNull T data);

    /**
     * Invoked when the operation fails.
     *
     * @param errorMessage human-readable error description
     */
    void onError(@NonNull String errorMessage);
}
