package com.getmedbd.core.notifications;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.DeviceTokenDto;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Registers device push tokens in Supabase public.device_tokens for authenticated accounts.
 */
public final class PushNotificationRegistrar {

    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    private PushNotificationRegistrar() {}

    public static void registerDeviceToken(@NonNull Context context, @NonNull String fcmToken) {
        registerDeviceToken(context, fcmToken, null);
    }

    public static void registerDeviceToken(@NonNull Context context, @NonNull String fcmToken,
                                           @Nullable Runnable onSuccess) {
        if (fcmToken.trim().isEmpty() || AppRuntimeConfig.isDemoMode() || !SupabaseAccessService.isConfigured()) {
            return;
        }
        final Context appCtx = context.getApplicationContext();
        IO.execute(() -> {
            try {
                AuthSessionManager auth = AuthSessionManager.getInstance(appCtx);
                String jwt = auth.getValidAccessTokenSync();
                CurrentSession sess = auth.getSession();
                if (jwt == null || sess == null || sess.isGuest()) return;

                DeviceTokenDto dto = new DeviceTokenDto();
                dto.userId = sess.getUserId();
                dto.fcmToken = fcmToken.trim();
                dto.platform = "android";

                retrofit2.Response<Void> response = SupabaseAccessService.getInstance().dataApi()
                        .upsertDeviceToken(SupabaseAccessService.bearer(jwt), SupabaseDataApi.PREFER_UPSERT, dto)
                        .execute();
                if (response.isSuccessful() && onSuccess != null) {
                    onSuccess.run();
                }
            } catch (Exception ignored) {}
        });
    }
}
