package com.getmedbd.core.auth.supabase;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.BuildConfig;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.google.gson.Gson;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Thread-safe singleton providing configured Retrofit Supabase GoTrue & Access RPC client.
 * Uses only the publishable anon key from BuildConfig (never embeds service-role credentials).
 */
public final class SupabaseAccessService {

    private static volatile SupabaseAccessService instance;
    private final SupabaseAuthApi api;
    private final SupabaseDataApi dataApi;
    private final Gson gson = new Gson();

    private SupabaseAccessService() {
        String baseUrl = BuildConfig.SUPABASE_URL != null ? BuildConfig.SUPABASE_URL.trim() : "";
        if (!baseUrl.isEmpty() && !baseUrl.endsWith("/")) {
            baseUrl = baseUrl + "/";
        }
        if (baseUrl.isEmpty()) {
            baseUrl = "https://invalid.supabase.co/";
        }

        final String anonKey = BuildConfig.SUPABASE_ANON_KEY != null ? BuildConfig.SUPABASE_ANON_KEY.trim() : "";

        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(15, TimeUnit.SECONDS)
                .addInterceptor(chain -> {
                    Request original = chain.request();
                    Request.Builder builder = original.newBuilder()
                            .header("apikey", anonKey)
                            .header("Content-Type", "application/json");
                    if (original.header("Authorization") == null && !anonKey.isEmpty()) {
                        builder.header("Authorization", "Bearer " + anonKey);
                    }
                    return chain.proceed(builder.build());
                })
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        this.api = retrofit.create(SupabaseAuthApi.class);
        this.dataApi = retrofit.create(SupabaseDataApi.class);
    }

    public static boolean isConfigured() {
        return BuildConfig.SUPABASE_URL != null && !BuildConfig.SUPABASE_URL.trim().isEmpty()
                && BuildConfig.SUPABASE_ANON_KEY != null && !BuildConfig.SUPABASE_ANON_KEY.trim().isEmpty();
    }

    @NonNull
    public static SupabaseAccessService getInstance() {
        if (instance == null) {
            synchronized (SupabaseAccessService.class) {
                if (instance == null) {
                    instance = new SupabaseAccessService();
                }
            }
        }
        return instance;
    }

    @NonNull
    public SupabaseAuthApi api() {
        return api;
    }

    @NonNull
    public SupabaseDataApi dataApi() {
        return dataApi;
    }

    @NonNull
    public static String bearer(@NonNull String accessToken) {
        return "Bearer " + accessToken;
    }

    @NonNull
    public ParsedSupabaseError parseError(@Nullable Response<?> response) {
        if (response == null) {
            return new ParsedSupabaseError(0, "network_error", "Network request failed. Please try again.");
        }
        String raw = "";
        try {
            if (response.errorBody() != null) {
                raw = response.errorBody().string();
            }
        } catch (Exception ignored) {}

        SupabaseAuthModels.SupabaseErrorDto dto = null;
        if (raw != null && !raw.isEmpty()) {
            try {
                dto = gson.fromJson(raw, SupabaseAuthModels.SupabaseErrorDto.class);
            } catch (Exception ignored) {}
        }

        String code = dto != null && dto.errorCode != null ? dto.errorCode
                : (dto != null && dto.error != null ? dto.error : "");
        String msg = dto != null && dto.msg != null ? dto.msg
                : (dto != null && dto.message != null ? dto.message
                : (dto != null && dto.errorDescription != null ? dto.errorDescription : ""));

        String lower = (code + " " + msg).toLowerCase(Locale.US);
        int status = response.code();

        if (status == 429 || lower.contains("rate_limit") || lower.contains("over_email_send_rate_limit") || lower.contains("too many requests")) {
            return new ParsedSupabaseError(status, "rate_limited", "Too many requests. Please wait a moment and try again.");
        }
        if (lower.contains("email_not_confirmed") || lower.contains("email not confirmed")) {
            return new ParsedSupabaseError(status, "email_not_confirmed", "Verify your email address before signing in.");
        }
        if (lower.contains("invalid_credentials") || lower.contains("invalid login credentials")) {
            return new ParsedSupabaseError(status, "invalid_credentials", "Invalid credentials. Check your email/phone and password.");
        }
        if (lower.contains("phone_provider_disabled") || lower.contains("phone signups are disabled") || lower.contains("unsupported phone")) {
            return new ParsedSupabaseError(status, "phone_unavailable",
                    "Mobile login requires your number to be verified in Login & Security after signing in with email.");
        }
        if (lower.contains("user_already_exists") || lower.contains("already registered")) {
            return new ParsedSupabaseError(status, "user_already_exists", "Unable to complete registration. Check your email or sign in instead.");
        }
        if (lower.contains("mfa") && lower.contains("factor")) {
            return new ParsedSupabaseError(status, "mfa_required", "Additional MFA verification is required.");
        }
        if (msg.isEmpty() && raw != null) {
            String plain = raw.trim();
            if (!plain.isEmpty()) msg = plain.length() > 200 ? plain.substring(0, 200) : plain;
        }
        if (msg.isEmpty()) {
            msg = status == 400 ? "The server rejected this request (400)."
                    : (status == 403 ? "You do not have permission for this action."
                    : "Request failed (" + status + ").");
        }
        return new ParsedSupabaseError(status, code.isEmpty() ? "server_error" : code, msg);
    }

    public static class ParsedSupabaseError {
        public final int httpStatus;
        public final String errorCode;
        public final String userMessage;

        public ParsedSupabaseError(int httpStatus, @NonNull String errorCode, @NonNull String userMessage) {
            this.httpStatus = httpStatus;
            this.errorCode = errorCode;
            this.userMessage = userMessage;
        }
    }
}
