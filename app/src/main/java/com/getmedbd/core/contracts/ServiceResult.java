package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Typed async repository result wrapper supporting Loading, Success, Empty,
 * Network Failure, Auth Expiry, and Backend Error states.
 */
public final class ServiceResult<T> {

    public enum Status {
        LOADING,
        SUCCESS,
        EMPTY,
        AUTH_EXPIRED,
        NETWORK_ERROR,
        ERROR
    }

    @NonNull public final Status status;
    @Nullable public final T data;
    @Nullable public final String errorMessage;
    public final int httpCode;

    private ServiceResult(@NonNull Status status, @Nullable T data, @Nullable String errorMessage, int httpCode) {
        this.status = status;
        this.data = data;
        this.errorMessage = errorMessage;
        this.httpCode = httpCode;
    }

    public static <T> ServiceResult<T> loading() {
        return new ServiceResult<>(Status.LOADING, null, null, 0);
    }

    public static <T> ServiceResult<T> success(@NonNull T data) {
        return new ServiceResult<>(Status.SUCCESS, data, null, 200);
    }

    public static <T> ServiceResult<T> empty(@Nullable String message) {
        return new ServiceResult<>(Status.EMPTY, null, message, 200);
    }

    public static <T> ServiceResult<T> authExpired(@NonNull String message) {
        return new ServiceResult<>(Status.AUTH_EXPIRED, null, message, 401);
    }

    public static <T> ServiceResult<T> networkError(@NonNull String message) {
        return new ServiceResult<>(Status.NETWORK_ERROR, null, message, 0);
    }

    public static <T> ServiceResult<T> error(@NonNull String message) {
        return error(message, 400);
    }

    public static <T> ServiceResult<T> error(@NonNull String message, int httpCode) {
        return new ServiceResult<>(Status.ERROR, null, message, httpCode);
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public boolean isError() {
        return status == Status.ERROR || status == Status.NETWORK_ERROR || status == Status.AUTH_EXPIRED;
    }

    public interface Listener<T> {
        void onResult(@NonNull ServiceResult<T> result);
    }
}
