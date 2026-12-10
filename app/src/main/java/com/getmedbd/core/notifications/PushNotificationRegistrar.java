package com.getmedbd.core.notifications;

import android.content.Context;
import androidx.annotation.NonNull;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.DeviceTokenDto;
import java.util.concurrent.Executors;

/**
 * Registers device push tokens in Supabase public.device_tokens for authenticated accounts.
 * Requires Firebase google-services.json + FirebaseMessagingService setup before live push dispatch.
 */
public final class PushNotificationRegistrar {

    private PushNotificationRegistrar() {}

    public static void registerDeviceToken(@NonNull Context context, @NonNull String fcmToken) {
        if (fcmToken.trim().isEmpty() || AppRuntimeConfig.isDemoMode() || !SupabaseAccessService.isConfigured()) {
            return;
        }
        final Context appCtx = context.getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                AuthSessionManager auth = AuthSessionManager.getInstance(appCtx);
                String jwt = auth.getValidAccessTokenSync();
                CurrentSession sess = auth.getSession();
                if (jwt == null || sess == null || sess.isGuest()) return;

                DeviceTokenDto dto = new DeviceTokenDto();
                dto.userId = sess.getUserId();
                dto.fcmToken = fcmToken.trim();
                dto.platform = "android";

                SupabaseAccessService.getInstance().dataApi()
                        .upsertDeviceToken(SupabaseAccessService.bearer(jwt), SupabaseDataApi.PREFER_UPSERT, dto)
                        .execute();
            } catch (Exception ignored) {}
        });
    }
}
