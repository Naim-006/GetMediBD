package com.getmedbd.core.validation;

import android.util.Patterns;

/**
 * Centralized input validation utilities for Bangladesh phone numbers (+880), emails, and passwords.
 */
public final class Validator {

    private Validator() {}

    public static boolean isValidPassword(String password) {
        return password != null && password.trim().length() >= 6;
    }

    public static boolean isValidEmail(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    public static boolean isValidBangladeshPhone(String phone) {
        if (phone == null) return false;
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.startsWith("880")) digits = digits.substring(3);
        if (!digits.startsWith("0")) digits = "0" + digits;
        return digits.matches("^01[3-9]\\d{8}$");
    }

    public static boolean isValidPhoneOrEmail(String value) {
        return isValidBangladeshPhone(value) || isValidEmail(value);
    }
}
