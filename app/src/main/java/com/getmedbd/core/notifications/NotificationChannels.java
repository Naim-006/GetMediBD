package com.getmedbd.core.notifications;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import com.getmedbd.R;
import java.util.Locale;

/**
 * Creates the GetMediBD push channels and renders incoming FCM messages.
 * Every channel is real: orders (delivery/status), promotions (offers), system (account/security).
 */
public final class NotificationChannels {

    public static final String ORDERS = "gm_orders";
    public static final String PROMOTIONS = "gm_promotions";
    public static final String SYSTEM = "gm_system";

    private NotificationChannels() {}

    public static void createAll(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;

        NotificationChannel orders = new NotificationChannel(
                ORDERS,
                context.getString(R.string.channel_orders),
                NotificationManager.IMPORTANCE_HIGH);
        orders.setDescription(context.getString(R.string.channel_orders_desc));

        NotificationChannel promos = new NotificationChannel(
                PROMOTIONS,
                context.getString(R.string.channel_promotions),
                NotificationManager.IMPORTANCE_DEFAULT);
        promos.setDescription(context.getString(R.string.channel_promotions_desc));

        NotificationChannel system = new NotificationChannel(
                SYSTEM,
                context.getString(R.string.channel_system),
                NotificationManager.IMPORTANCE_DEFAULT);
        system.setDescription(context.getString(R.string.channel_system_desc));

        nm.createNotificationChannel(orders);
        nm.createNotificationChannel(promos);
        nm.createNotificationChannel(system);
    }

    /** Maps a server channel key to an existing channel id. Unknown keys fall back to system. */
    @NonNull
    public static String resolveChannel(@Nullable String raw) {
        if (raw == null) return SYSTEM;
        String key = raw.trim().toLowerCase(Locale.US);
        if (key.equals(ORDERS) || key.equals("orders") || key.equals("order")) return ORDERS;
        if (key.equals(PROMOTIONS) || key.equals("promotions") || key.equals("promo") || key.equals("offers")) return PROMOTIONS;
        return SYSTEM;
    }

    public static void show(
            @NonNull Context context,
            @NonNull String title,
            @NonNull String body,
            @Nullable String channelKey,
            @Nullable String portal,
            @Nullable String deepLink) {

        createAll(context);

        Intent intent = PushRouter.intentFor(context, portal, deepLink);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int requestCode = Math.abs((title + "|" + body + "|" + (deepLink == null ? "" : deepLink)).hashCode());
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pendingIntent = PendingIntent.getActivity(context, requestCode, intent, flags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, resolveChannel(channelKey))
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getResources().getColor(R.color.gm_accent_primary, context.getTheme()))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat nm = NotificationManagerCompat.from(context);
        try {
            nm.notify(requestCode, builder.build());
        } catch (SecurityException ignored) {
            // POST_NOTIFICATIONS not granted yet: the message is still stored in public.notifications.
        }
    }

    /** Opens the customer notification center. Used by the denied-permission path. */
    @NonNull
    public static Uri appUri(@NonNull String path) {
        return Uri.parse("getmedibd://" + path);
    }
}
