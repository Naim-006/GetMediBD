package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.db.models.User;

/**
 * Shared Authentication Service Contract (Auth / OTP / Session).
 * Concrete implementation to be wired with Supabase / Firebase Auth.
 */
public interface AuthContract {
    interface Callback<T> {
        void onSuccess(@NonNull T result);
        void onError(@NonNull String message);
    }

    void signInWithPhoneOrEmail(@NonNull String identifier, @NonNull String password, @NonNull Callback<User> callback);
    void requestOtp(@NonNull String phoneBangladesh, @NonNull Callback<Boolean> callback);
    void verifyOtp(@NonNull String phoneBangladesh, @NonNull String otpCode, @NonNull Callback<User> callback);
    void registerCustomer(@NonNull String name, @NonNull String phone, @NonNull String email, @NonNull String password, @NonNull Callback<User> callback);
    void sendPasswordReset(@NonNull String identifier, @NonNull Callback<Boolean> callback);
    @Nullable User getCachedUser();
    void signOut();
}
