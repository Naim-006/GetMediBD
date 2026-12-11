package com.getmedbd.core.validation;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Centralized validation & normalization utilities for Bangladesh E.164 phones (+8801XXXXXXXXX),
 * normalized lowercase emails, and password checks.
 */
public final class Validator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );

    private Validator() {}

    public static boolean isValidPassword(String password) {
        return password != null && password.trim().length() >= 6;
    }

    public static boolean isStrongPassword(String password) {
        if (password == null || password.length() < 8) return false;
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (Character.isLetter(ch)) hasLetter = true;
            if (Character.isDigit(ch)) hasDigit = true;
        }
        return hasLetter && hasDigit;
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    @NonNull
    public static String normalizeEmail(@Nullable String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.US);
    }

    /**
     * Validates and strictly normalizes Bangladesh mobile numbers to E.164 (+8801[3-9]XXXXXXXX).
     * Rejects arbitrary inputs containing invalid characters or non-BD prefixes.
     */
    @Nullable
    public static String normalizeBangladeshE164(@Nullable String phone) {
        if (phone == null) return null;
        String trimmed = phone.trim();
        if (trimmed.isEmpty()) return null;
        // Reject letters or unexpected symbols outside digits, '+', '-', spaces, parentheses
        if (!trimmed.matches("^[+0-9\\s()-]+$")) return null;

        String digits = trimmed.replaceAll("[\\s()-]", "");
        if (digits.startsWith("+")) {
            digits = digits.substring(1);
        }
        if (digits.startsWith("880")) {
            digits = digits.substring(3);
        } else if (digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        if (!digits.matches("^1[3-9]\\d{8}$")) {
            return null;
        }
        return "+880" + digits;
    }

    public static boolean isValidBangladeshPhone(String phone) {
        return normalizeBangladeshE164(phone) != null;
    }

    public static boolean isValidPhoneOrEmail(String value) {
        return isValidEmail(value) || isValidBangladeshPhone(value);
    }

    @NonNull
    public static String maskEmail(@Nullable String email) {
        String clean = normalizeEmail(email);
        int at = clean.indexOf('@');
        if (at <= 1) return clean;
        String local = clean.substring(0, at);
        String domain = clean.substring(at);
        String visible = local.substring(0, Math.min(2, local.length()));
        return visible + "***" + domain;
    }
}
