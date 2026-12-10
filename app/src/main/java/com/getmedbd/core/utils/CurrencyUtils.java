package com.getmedbd.core.utils;

import java.text.DecimalFormat;
import java.util.Locale;

/**
 * Centralized Bangladeshi Taka (৳) currency formatting utilities.
 */
public final class CurrencyUtils {

    private static final DecimalFormat BDT_INT = new DecimalFormat("#,##0");

    private CurrencyUtils() {}

    public static String formatBdt(double amount) {
        return "৳" + BDT_INT.format(Math.round(amount));
    }

    public static String formatBdtExact(double amount) {
        return String.format(Locale.US, "৳%.2f", amount);
    }
}
