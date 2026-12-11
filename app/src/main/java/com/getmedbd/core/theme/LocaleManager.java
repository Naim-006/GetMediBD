package com.getmedbd.core.theme;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

/**
 * App language switcher (English / Bangla).
 * Uses AppCompat per-app locales so the choice persists and applies process-wide.
 */
public final class LocaleManager {

    public static final String LANG_ENGLISH = "en";
    public static final String LANG_BANGLA = "bn";

    private LocaleManager() {}

    public static void applyLanguage(@NonNull String languageCode) {
        String tag = LANG_BANGLA.equals(languageCode) ? LANG_BANGLA : LANG_ENGLISH;
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag));
    }

    @NonNull
    public static String getCurrentLanguageCode() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        if (locales != null && !locales.isEmpty()) {
            String tag = locales.toLanguageTags();
            if (tag != null && tag.toLowerCase().startsWith("bn")) {
                return LANG_BANGLA;
            }
            if (tag != null && tag.toLowerCase().startsWith("en")) {
                return LANG_ENGLISH;
            }
        }
        // Fallback to system locale
        java.util.Locale sys = java.util.Locale.getDefault();
        if (sys != null && "bn".equalsIgnoreCase(sys.getLanguage())) {
            return LANG_BANGLA;
        }
        return LANG_ENGLISH;
    }

    public static boolean isBangla() {
        return LANG_BANGLA.equals(getCurrentLanguageCode());
    }
}
