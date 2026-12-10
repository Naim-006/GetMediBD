package com.getmedbd.core.contracts;

import com.getmedbd.core.auth.supabase.SupabaseAccessService;

/**
 * Explicit runtime switch separating Production Supabase mode from isolated Demo mode.
 * Production builds with configured Supabase credentials never silently fall back to fake demo responses.
 */
public final class AppRuntimeConfig {

    private static volatile boolean explicitDemoOverride = false;

    private AppRuntimeConfig() {}

    public static boolean isProductionMode() {
        return SupabaseAccessService.isConfigured() && !explicitDemoOverride;
    }

    public static boolean isDemoMode() {
        return !isProductionMode();
    }

    /**
     * Reserved strictly for local development or unit test harnesses.
     */
    public static void setExplicitDemoOverride(boolean demoMode) {
        explicitDemoOverride = demoMode;
    }
}
