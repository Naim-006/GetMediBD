package com.getmedbd.db.remote.supabase;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.BuildConfig;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

/**
 * Supabase Realtime (Phoenix Channels v2) WebSocket listener pushing live
 * postgres_changes events for orders, deliveries, and notifications.
 */
public final class SupabaseRealtimeClient {

    private static final String TAG = "SupabaseRealtime";
    private static volatile SupabaseRealtimeClient instance;

    private final OkHttpClient wsClient = new OkHttpClient.Builder()
            .pingInterval(25, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .build();
    private final Handler handler = new Handler(Looper.getMainLooper());

    @Nullable private WebSocket socket;
    private int refCounter = 1;

    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (socket != null) {
                socket.send("{\"topic\":\"phoenix\",\"event\":\"heartbeat\",\"payload\":{},\"ref\":\"" + (refCounter++) + "\"}");
                handler.postDelayed(this, 25_000L);
            }
        }
    };

    private SupabaseRealtimeClient() {}

    @NonNull
    public static SupabaseRealtimeClient getInstance() {
        if (instance == null) {
            synchronized (SupabaseRealtimeClient.class) {
                if (instance == null) instance = new SupabaseRealtimeClient();
            }
        }
        return instance;
    }

    public synchronized void connect(@Nullable Context context) {
        if (context == null || AppRuntimeConfig.isDemoMode() || !SupabaseAccessService.isConfigured()) return;
        if (socket != null) return;

        String token = AuthSessionManager.getInstance(context.getApplicationContext()).getValidAccessTokenSync(true);
        if (token == null || token.isEmpty()) return;

        String rawUrl = BuildConfig.SUPABASE_URL.trim();
        if (rawUrl.endsWith("/")) rawUrl = rawUrl.substring(0, rawUrl.length() - 1);
        String wsBase = rawUrl.replace("https://", "wss://").replace("http://", "ws://");
        String endpoint = wsBase + "/realtime/v1/websocket?apikey=" + BuildConfig.SUPABASE_ANON_KEY + "&vsn=1.0.0";

        Request req = new Request.Builder().url(endpoint).build();
        socket = wsClient.newWebSocket(req, new WebSocketListener() {
            @Override
            public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
                String joinAll = "{\"topic\":\"realtime:public:orders\",\"event\":\"phx_join\",\"payload\":{\"config\":{\"postgres_changes\":["
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"orders\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"deliveries\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"pharmacies\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"prescriptions\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"rider_applicants\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"support_tickets\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"platform_settings\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"notifications\"},"
                        + "{\"event\":\"*\",\"schema\":\"public\",\"table\":\"user_roles\"}"
                        + "]},\"access_token\":\"" + token + "\"},\"ref\":\"" + (refCounter++) + "\"}";
                webSocket.send(joinAll);
                handler.postDelayed(heartbeatRunnable, 25_000L);
            }

            @Override
            public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
                if (text.contains("\"postgres_changes\"") || text.contains("\"INSERT\"") || text.contains("\"UPDATE\"")) {
                    DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                }
            }

            @Override
            public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable t, @Nullable Response response) {
                Log.w(TAG, "Realtime disconnected cleanly: " + t.getMessage());
                disconnect();
            }

            @Override
            public void onClosed(@NonNull WebSocket webSocket, int code, @NonNull String reason) {
                disconnect();
            }
        });
    }

    public synchronized void disconnect() {
        handler.removeCallbacks(heartbeatRunnable);
        if (socket != null) {
            try { socket.close(1000, "lifecycle"); } catch (Exception ignored) {}
            socket = null;
        }
    }
}
