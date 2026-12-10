package com.getmedbd.adb.auth;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.auth.AuthResolution;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Handles Supabase Auth redirect deep links (getmedibd://auth/callback) for
 * Email Confirmation, Email Change Confirmation, and Password Recovery.
 */
public class AuthCallbackActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(@Nullable Intent intent) {
        Uri data = intent != null ? intent.getData() : null;
        if (data == null) {
            NavigationCoordinator.routeToWelcome(this);
            finish();
            return;
        }

        Map<String, String> params = new HashMap<>();
        parsePairs(data.getEncodedQuery(), params);
        parsePairs(data.getEncodedFragment(), params);

        String accessToken = params.get("access_token");
        String refreshToken = params.get("refresh_token");
        String type = params.get("type");
        long expiresIn = 3600L;
        try {
            if (params.containsKey("expires_in")) {
                expiresIn = Long.parseLong(params.get("expires_in"));
            }
        } catch (Exception ignored) {}

        if (accessToken == null || accessToken.isEmpty()) {
            String errDesc = params.get("error_description");
            Toast.makeText(this, errDesc != null ? errDesc : "Verification link could not be processed.", Toast.LENGTH_LONG).show();
            NavigationCoordinator.routeToWelcome(this);
            finish();
            return;
        }

        if ("recovery".equalsIgnoreCase(type)) {
            Intent reset = new Intent(this, ForgotPasswordActivity.class);
            reset.putExtra(ForgotPasswordActivity.EXTRA_SHOW_RESET_FORM, true);
            reset.putExtra(ForgotPasswordActivity.EXTRA_RECOVERY_TOKEN, accessToken);
            startActivity(reset);
            finish();
            return;
        }

        AuthSessionManager.getInstance(this).resolveDeepLinkSession(
                accessToken, refreshToken, expiresIn,
                new AuthSessionManager.DetailedAuthCallback() {
                    @Override
                    public void onResolved(@NonNull AuthResolution resolution) {
                        NavigationCoordinator.routeForResolution(AuthCallbackActivity.this, resolution);
                        finish();
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        Toast.makeText(AuthCallbackActivity.this, message, Toast.LENGTH_LONG).show();
                        NavigationCoordinator.routeToWelcome(AuthCallbackActivity.this);
                        finish();
                    }
                }
        );
    }

    private void parsePairs(@Nullable String raw, @NonNull Map<String, String> out) {
        if (raw == null || raw.isEmpty()) return;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                try {
                    String k = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8.name());
                    String v = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8.name());
                    out.put(k, v);
                } catch (Exception ignored) {}
            }
        }
    }
}
