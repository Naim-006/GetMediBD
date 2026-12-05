package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Immutable result object returned by {@link AdminInputValidator} methods.
 */
public final class ValidationResult {

    private final boolean valid;
    @Nullable
    private final String errorMessage;

    private ValidationResult(boolean valid, @Nullable String errorMessage) {
        this.valid = valid;
        this.errorMessage = errorMessage;
    }

    /**
     * Creates a successful validation result.
     */
    @NonNull
    public static ValidationResult ok() {
        return new ValidationResult(true, null);
    }

    /**
     * Creates a failed validation result carrying an error message.
     */
    @NonNull
    public static ValidationResult error(@NonNull String message) {
        return new ValidationResult(false, message);
    }

    public boolean isValid() {
        return valid;
    }

    @Nullable
    public String getErrorMessage() {
        return errorMessage;
    }
}
