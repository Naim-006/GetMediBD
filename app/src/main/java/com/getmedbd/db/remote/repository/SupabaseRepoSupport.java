package com.getmedbd.db.remote.repository;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.errors.ErrorMapper;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import retrofit2.Response;

/**
 * Shared execution, token-refresh, and error-mapping base for production Supabase repositories.
 */
final class SupabaseRepoSupport {

    static final ExecutorService EXECUTOR = Executors.newCachedThreadPool();
    static final Handler MAIN = new Handler(Looper.getMainLooper());

    private SupabaseRepoSupport() {}

    @Nullable
    static AuthContext requireAuth(@NonNull Context context, @NonNull ServiceResult.Listener<?> listener) {
        return requireAuth(context, listener, false);
    }

    @Nullable
    static AuthContext requireAuth(@NonNull Context context, @NonNull ServiceResult.Listener<?> listener, boolean allowPendingOnboarding) {
        if (!SupabaseAccessService.isConfigured() || AppRuntimeConfig.isDemoMode()) {
            postResult(listener, ServiceResult.error("Supabase production backend is not configured.", 503));
            return null;
        }
        AuthSessionManager auth = AuthSessionManager.getInstance(context);
        String token = auth.getValidAccessTokenSync(allowPendingOnboarding);
        CurrentSession sess = allowPendingOnboarding ? auth.getOnboardingOrActiveSession() : auth.getSession();
        if (token == null || token.isEmpty() || sess == null || sess.isGuest()) {
            postResult(listener, ServiceResult.authExpired("Please sign in again to continue."));
            return null;
        }
        return new AuthContext(sess.getUserId(), sess.getScopedEntityId(), SupabaseAccessService.bearer(token));
    }

    @NonNull
    static SupabaseDataApi dataApi() {
        return SupabaseAccessService.getInstance().dataApi();
    }

    static <T> void postLoading(@NonNull ServiceResult.Listener<T> listener) {
        MAIN.post(() -> listener.onResult(ServiceResult.loading()));
    }

    static <T> void postResult(@NonNull ServiceResult.Listener<T> listener, @NonNull ServiceResult<T> result) {
        MAIN.post(() -> listener.onResult(result));
    }

    static <T> void postHttpError(@NonNull ServiceResult.Listener<T> listener, @Nullable Response<?> resp) {
        if (resp != null && resp.code() == 401) {
            postResult(listener, ServiceResult.authExpired(ErrorMapper.forExpiredSession()));
            return;
        }
        SupabaseAccessService.ParsedSupabaseError err = SupabaseAccessService.getInstance().parseError(resp);
        postResult(listener, ServiceResult.error(err.userMessage, err.httpStatus));
    }

    static <T> void postNetworkFailure(@NonNull ServiceResult.Listener<T> listener, @NonNull Throwable t) {
        postResult(listener, ServiceResult.networkError(ErrorMapper.forNetworkFailure(t)));
    }

    static final class AuthContext {
        @NonNull final String userId;
        @Nullable final String scopedEntityId;
        @NonNull final String bearer;

        AuthContext(@NonNull String userId, @Nullable String scopedEntityId, @NonNull String bearer) {
            this.userId = userId;
            this.scopedEntityId = scopedEntityId;
            this.bearer = bearer;
        }
    }
}
