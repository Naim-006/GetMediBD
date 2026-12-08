package com.getmedbd.core.navigation;

import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import com.getmedbd.BuildConfig;
import com.getmedbd.core.dev.PortalSelectorActivity;
import com.getmedbd.portals.admin.dashboard.AdminDashboardActivity;
import com.getmedbd.portals.customer.home.MainActivity;
import com.getmedbd.portals.customer.onboarding.WelcomeActivity;
import com.getmedbd.portals.pharmacy.dashboard.PharmacyDashboardActivity;
import com.getmedbd.portals.rider.dashboard.RiderDashboardActivity;
import com.getmedbd.portals.superintendent.dashboard.SuperAdminDashboardActivity;

/**
 * Centralized portal navigation router across the five GetMediBD portals.
 */
public final class PortalRouter {

    private PortalRouter() {}

    public static void openCustomerPortal(@NonNull Context context) {
        context.startActivity(new Intent(context, MainActivity.class));
    }

    public static void openPharmacyPortal(@NonNull Context context) {
        context.startActivity(new Intent(context, PharmacyDashboardActivity.class));
    }

    public static void openRiderPortal(@NonNull Context context) {
        context.startActivity(new Intent(context, RiderDashboardActivity.class));
    }

    public static void openAdminPortal(@NonNull Context context) {
        context.startActivity(new Intent(context, AdminDashboardActivity.class));
    }

    public static void openSuperAdminPortal(@NonNull Context context) {
        context.startActivity(new Intent(context, SuperAdminDashboardActivity.class));
    }

    public static void open3DShowcasePreview(@NonNull Context context) {
        context.startActivity(new Intent(context, WelcomeActivity.class));
    }

    public static boolean openDevPortalSelectorIfDebug(@NonNull Context context) {
        if (!BuildConfig.DEBUG) return false;
        context.startActivity(new Intent(context, PortalSelectorActivity.class));
        return true;
    }
}
