package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Stateless input validation utility for Admin Portal forms and dialogs.
 */
public final class AdminInputValidator {

    private static final int MIN_REJECTION_REASON_LENGTH = 5;

    private AdminInputValidator() {
        // Utility class
    }

    /**
     * Validates a pharmacy rejection reason provided by an admin.
     */
    @NonNull
    public static ValidationResult validateRejectionReason(@Nullable String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            return ValidationResult.invalid(R.string.admin_error_rejection_reason_required);
        }
        if (reason.trim().length() < MIN_REJECTION_REASON_LENGTH) {
            return ValidationResult.invalid(R.string.admin_error_rejection_reason_short);
        }
        return ValidationResult.valid();
    }

    /**
     * Immutable validation result carrying validity state and an optional string error resource.
     */
    public static final class ValidationResult {
        private final boolean valid;
        @StringRes
        private final int errorMessageRes;

        private ValidationResult(boolean valid, @StringRes int errorMessageRes) {
            this.valid = valid;
            this.errorMessageRes = errorMessageRes;
        }

        @NonNull
        public static ValidationResult valid() {
            return new ValidationResult(true, 0);
        }

        @NonNull
        public static ValidationResult invalid(@StringRes int errorMessageRes) {
            return new ValidationResult(false, errorMessageRes);
        }

        public boolean isValid() {
            return valid;
        }

        @StringRes
        public int getErrorMessageRes() {
            return errorMessageRes;
        }
    }
}
