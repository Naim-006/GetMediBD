package com.getmedbd.portals.admin.base;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.getmedbd.R;

/**
 * Stateless input validation utility for Admin Portal forms and dialogs.
 */
public final class AdminInputValidator {

    private static final int MIN_REJECTION_REASON_LENGTH = 5;
    private static final int MIN_NAME_LENGTH = 2;

    private AdminInputValidator() {
        // Utility class
    }

    /**
     * Validates a pharmacy rejection reason provided by an admin.
     */
    @NonNull
    public static ValidationResult validateRejectionReason(
            @NonNull Context context,
            @Nullable String reason
    ) {
        if (reason == null || reason.trim().isEmpty()) {
            return ValidationResult.error(
                    context.getString(R.string.admin_error_rejection_reason_required)
            );
        }
        if (reason.trim().length() < MIN_REJECTION_REASON_LENGTH) {
            return ValidationResult.error(
                    context.getString(R.string.admin_error_rejection_reason_short)
            );
        }
        return ValidationResult.ok();
    }

    /**
     * Validates a medicine brand or generic name (non-empty, at least 2 characters).
     */
    @NonNull
    public static ValidationResult validateMedicineName(
            @NonNull Context context,
            @Nullable String name,
            boolean isBrandName
    ) {
        if (name == null || name.trim().isEmpty()) {
            return ValidationResult.error(context.getString(
                    isBrandName
                            ? R.string.admin_error_brand_name_required
                            : R.string.admin_error_generic_name_required
            ));
        }
        if (name.trim().length() < MIN_NAME_LENGTH) {
            return ValidationResult.error(context.getString(R.string.admin_error_name_too_short));
        }
        return ValidationResult.ok();
    }

    /**
     * Validates a medicine strength string (e.g., "500mg", "100ml", "5mg/5ml").
     */
    @NonNull
    public static ValidationResult validateStrength(
            @NonNull Context context,
            @Nullable String strength
    ) {
        if (strength == null || strength.trim().isEmpty()) {
            return ValidationResult.error(context.getString(R.string.admin_error_strength_required));
        }
        String trimmed = strength.trim();
        if (!trimmed.matches(".*\\d.*")) {
            return ValidationResult.error(context.getString(R.string.admin_error_strength_invalid));
        }
        return ValidationResult.ok();
    }

    /**
     * Validates a medicine unit price string (must parse as a positive number > 0).
     */
    @NonNull
    public static ValidationResult validateUnitPrice(
            @NonNull Context context,
            @Nullable String priceText
    ) {
        if (priceText == null || priceText.trim().isEmpty()) {
            return ValidationResult.error(context.getString(R.string.admin_error_price_required));
        }
        try {
            double price = Double.parseDouble(priceText.trim());
            if (price <= 0.0) {
                return ValidationResult.error(
                        context.getString(R.string.admin_error_price_positive)
                );
            }
            return ValidationResult.ok();
        } catch (NumberFormatException ex) {
            return ValidationResult.error(context.getString(R.string.admin_error_price_invalid));
        }
    }

    /**
     * Validates a medicine category name (non-empty, at least 2 characters).
     */
    @NonNull
    public static ValidationResult validateCategoryName(
            @NonNull Context context,
            @Nullable String categoryName
    ) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            return ValidationResult.error(
                    context.getString(R.string.admin_error_category_name_required)
            );
        }
        if (categoryName.trim().length() < MIN_NAME_LENGTH) {
            return ValidationResult.error(context.getString(R.string.admin_error_name_too_short));
        }
        return ValidationResult.ok();
    }

    /**
     * Validates an admin note required for order cancellation or prescription flag/rejection.
     */
    @NonNull
    public static ValidationResult validateAdminNote(
            @NonNull Context context,
            @Nullable String note
    ) {
        if (note == null || note.trim().isEmpty()) {
            return ValidationResult.error(
                    context.getString(R.string.admin_error_admin_note_required)
            );
        }
        if (note.trim().length() < MIN_REJECTION_REASON_LENGTH) {
            return ValidationResult.error(
                    context.getString(R.string.admin_error_admin_note_short)
            );
        }
        return ValidationResult.ok();
    }

    /**
     * Validates a commission rule name.
     */
    @NonNull
    public static ValidationResult validateRuleName(
            @NonNull Context context,
            @Nullable String ruleName
    ) {
        if (ruleName == null || ruleName.trim().isEmpty()) {
            return ValidationResult.error(
                    context.getString(R.string.admin_error_rule_name_required)
            );
        }
        if (ruleName.trim().length() < MIN_NAME_LENGTH) {
            return ValidationResult.error(context.getString(R.string.admin_error_name_too_short));
        }
        return ValidationResult.ok();
    }

    /**
     * Validates a commission rate percentage (0 to 100 inclusive).
     */
    @NonNull
    public static ValidationResult validateCommissionRate(
            @NonNull Context context,
            @Nullable String rateText
    ) {
        if (rateText == null || rateText.trim().isEmpty()) {
            return ValidationResult.error(context.getString(R.string.admin_error_rate_required));
        }
        try {
            double rate = Double.parseDouble(rateText.trim());
            if (rate < 0.0 || rate > 100.0) {
                return ValidationResult.error(context.getString(R.string.admin_error_rate_range));
            }
            return ValidationResult.ok();
        } catch (NumberFormatException ex) {
            return ValidationResult.error(context.getString(R.string.admin_error_rate_invalid));
        }
    }

    /**
     * Validates an optional maximum commission cap amount (empty or >= 0).
     */
    @NonNull
    public static ValidationResult validateOptionalCapAmount(
            @NonNull Context context,
            @Nullable String capText
    ) {
        if (capText == null || capText.trim().isEmpty()) {
            return ValidationResult.ok();
        }
        try {
            double cap = Double.parseDouble(capText.trim());
            if (cap < 0.0) {
                return ValidationResult.error(context.getString(R.string.admin_error_cap_negative));
            }
            return ValidationResult.ok();
        } catch (NumberFormatException ex) {
            return ValidationResult.error(context.getString(R.string.admin_error_cap_invalid));
        }
    }

    /**
     * Validates a resolution or settlement note (non-empty, >= 5 characters).
     */
    @NonNull
    public static ValidationResult validateResolutionNote(
            @NonNull Context context,
            @Nullable String note
    ) {
        return validateAdminNote(context, note);
    }
}
