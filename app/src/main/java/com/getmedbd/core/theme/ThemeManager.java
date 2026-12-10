package com.getmedbd.core.theme;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Manages runtime theme switching between Dark Botanical Glass (signature default)
 * and Editorial Sage Light Mode.
 */
public final class ThemeManager {

    private static final String PREFS_NAME = "getmedibd_theme_prefs";
    private static final String KEY_DARK_MODE = "dark_botanical_glass";

    private ThemeManager() {}

    public static boolean isDarkBotanical(@NonNull Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public static void applySavedTheme(@NonNull Context context) {
        boolean dark = isDarkBotanical(context);
        AppCompatDelegate.setDefaultNightMode(
                dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    public static void setDarkBotanical(@NonNull Context context, boolean enabled) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_DARK_MODE, enabled)
                .apply();
        AppCompatDelegate.setDefaultNightMode(
                enabled ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO
        );
    }

    public static boolean toggleTheme(@NonNull Context context) {
        boolean next = !isDarkBotanical(context);
        setDarkBotanical(context, next);
        return next;
    }
}
