package com.getmedbd.core.notifications;

import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.adb.auth.AccountStatusActivity;
import com.getmedbd.portals.admin.dashboard.AdminDashboardActivity;
import com.getmedbd.portals.customer.home.NotificationsActivity;
import com.getmedbd.portals.customer.orders.OrderDetailsActivity;
import com.getmedbd.portals.pharmacy.dashboard.PharmacyDashboardActivity;
import com.getmedbd.portals.rider.dashboard.RiderDashboardActivity;
import com.getmedbd.portals.superintendent.dashboard.SuperAdminDashboardActivity;
import java.util.Locale;

/**
 * Chooses the screen that opens when the user taps a push notification.
 * The portal is read from the FCM data payload so each role lands in its own portal.
 */
public final class PushRouter {

    public static final String EXTRA_DEEP_LINK = "extra_push_deep_link";
    private static final String ORDER_PREFIX = "order:";

    private PushRouter() {}

    @NonNull
    public static Intent intentFor(@NonNull Context context, @Nullable String portal, @Nullable String deepLink) {
        String role = portal == null ? "customer" : portal.trim().toLowerCase(Locale.US);
        String link = deepLink == null ? "" : deepLink.trim();

        if (role.equals("pharmacy") || role.equals("vendor")) {
            return new Intent(context, PharmacyDashboardActivity.class);
        }
        if (role.equals("rider") || role.equals("delivery")) {
            return new Intent(context, RiderDashboardActivity.class);
        }
        if (role.equals("admin")) {
            return new Intent(context, AdminDashboardActivity.class);
        }
        if (role.equals("superadmin") || role.equals("super_admin") || role.equals("superintendent")) {
            return new Intent(context, SuperAdminDashboardActivity.class);
        }
        if (role.equals("guest") || role.equals("auth")) {
            return new Intent(context, AccountStatusActivity.class);
        }
        if (link.startsWith(ORDER_PREFIX) && link.length() > ORDER_PREFIX.length()) {
            Intent order = new Intent(context, OrderDetailsActivity.class);
            order.putExtra(OrderDetailsActivity.EXTRA_ORDER_ID, link.substring(ORDER_PREFIX.length()));
            return order;
        }
        Intent notifications = new Intent(context, NotificationsActivity.class);
        if (!link.isEmpty()) notifications.putExtra(EXTRA_DEEP_LINK, link);
        return notifications;
    }
}
