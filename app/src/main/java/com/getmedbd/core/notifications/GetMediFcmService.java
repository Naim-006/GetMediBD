package com.getmedbd.core.notifications;

import androidx.annotation.NonNull;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import java.util.Map;

/**
 * Receives Firebase Cloud Messaging pushes for all five portals.
 * Data messages are rendered by NotificationChannels; new tokens are stored in Supabase.
 */
public class GetMediFcmService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        PushTokens.storeToken(this, token);
        PushNotificationRegistrar.registerDeviceToken(this, token, null);
        PushTokens.sync(this, true);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        super.onMessageReceived(message);
        Map<String, String> data = message.getData();

        String title = firstNonEmpty(data.get("title"),
                message.getNotification() != null ? message.getNotification().getTitle() : null);
        String body = firstNonEmpty(data.get("body"),
                message.getNotification() != null ? message.getNotification().getBody() : null);
        if (title == null && body == null) return;

        NotificationChannels.show(
                this,
                title == null ? getApplicationInfo().loadLabel(getPackageManager()).toString() : title,
                body == null ? "" : body,
                data.get("channel"),
                data.get("portal"),
                data.get("deep_link"));
    }

    private static String firstNonEmpty(String a, String b) {
        if (a != null && !a.trim().isEmpty()) return a.trim();
        if (b != null && !b.trim().isEmpty()) return b.trim();
        return null;
    }
}
