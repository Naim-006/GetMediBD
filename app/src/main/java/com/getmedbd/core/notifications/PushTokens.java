package com.getmedbd.core.notifications;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.session.CurrentSession;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

/**
 * Fetches the Firebase device token and stores it in public.device_tokens for the signed-in account.
 * Runs once per session/token pair; a new login or a refreshed token registers again.
 */
public final class PushTokens {

    private static final String PREFS = "gm_push";
    private static final String KEY_TOKEN = "fcm_token";
    private static final String KEY_REGISTERED = "registered_key";
    private static volatile boolean fetching;

    private PushTokens() {}

    public static void sync(@NonNull Context context) {
        sync(context, false);
    }

    /** @param force re-registers even when the last attempt already succeeded. */
    public static void sync(@NonNull Context context, boolean force) {
        final Context app = context.getApplicationContext();
        if (!SupabaseAccessService.isConfigured()) return;
        if (FirebaseApp.getApps(app).isEmpty()) return;

        AuthSessionManager auth = AuthSessionManager.getInstance(app);
        CurrentSession session = auth.getSession();
        if (session == null || session.isGuest()) return;
        final String userId = session.getUserId();
        if (userId == null || userId.trim().isEmpty()) return;

        final String deviceKey = userId.trim() + "|" + deviceToken(app);
        if (!force && deviceKey.equals(prefs(app).getString(KEY_REGISTERED, ""))) return;

        fetching = true;
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> {
                    fetching = false;
                    if (token == null || token.trim().isEmpty()) return;
                    storeToken(app, token);
                    String key = userId.trim() + "|" + token.trim();
                    PushNotificationRegistrar.registerDeviceToken(app, token, () ->
                            prefs(app).edit().putString(KEY_REGISTERED, key).apply());
                })
                .addOnFailureListener(e -> fetching = false);
    }

    public static void storeToken(@NonNull Context context, @NonNull String token) {
        prefs(context.getApplicationContext()).edit().putString(KEY_TOKEN, token.trim()).apply();
    }

    @Nullable
    public static String cachedToken(@NonNull Context context) {
        return prefs(context.getApplicationContext()).getString(KEY_TOKEN, null);
    }

    private static String deviceToken(Context context) {
        String cached = prefs(context).getString(KEY_TOKEN, null);
        return cached == null ? "" : cached;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
