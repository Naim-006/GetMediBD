package com.getmedbd.core.auth.supabase;

import com.getmedbd.core.auth.supabase.SupabaseAuthModels.AccessContextResponse;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.AuthResponse;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.EmailSignInRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.FactorDto;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.FactorVerifyRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.LogEventRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.MfaChallengeResponse;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.PhoneSignInRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.RecoverRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.RefreshTokenRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.ResendRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.SignUpRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.UpdateUserRequest;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.UserDto;
import com.getmedbd.core.auth.supabase.SupabaseAuthModels.VerifyOtpRequest;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit endpoints for Supabase GoTrue (/auth/v1) and Phase 1 Identity Registry (/rest/v1/rpc).
 */
public interface SupabaseAuthApi {

    @POST("auth/v1/signup")
    Call<AuthResponse> signUp(
            @Query("redirect_to") String redirectTo,
            @Body SignUpRequest body
    );

    @POST("auth/v1/token?grant_type=password")
    Call<AuthResponse> signInWithEmail(@Body EmailSignInRequest body);

    @POST("auth/v1/token?grant_type=password")
    Call<AuthResponse> signInWithPhone(@Body PhoneSignInRequest body);

    @POST("auth/v1/token?grant_type=refresh_token")
    Call<AuthResponse> refreshSession(@Body RefreshTokenRequest body);

    @POST("auth/v1/resend")
    Call<Void> resendVerification(@Body ResendRequest body);

    @POST("auth/v1/recover")
    Call<Void> sendPasswordRecovery(
            @Query("redirect_to") String redirectTo,
            @Body RecoverRequest body
    );

    @GET("auth/v1/user")
    Call<UserDto> getCurrentUser(@Header("Authorization") String bearerToken);

    @PUT("auth/v1/user")
    Call<UserDto> updateUser(
            @Header("Authorization") String bearerToken,
            @Body UpdateUserRequest body
    );

    @POST("auth/v1/verify")
    Call<AuthResponse> verifyOtp(
            @Header("Authorization") String bearerToken,
            @Body VerifyOtpRequest body
    );

    @POST("auth/v1/logout")
    Call<Void> signOut(@Header("Authorization") String bearerToken);

    @GET("auth/v1/factors")
    Call<List<FactorDto>> listFactors(@Header("Authorization") String bearerToken);

    @POST("auth/v1/factors")
    Call<FactorDto> enrollFactor(
            @Header("Authorization") String bearerToken,
            @Body java.util.Map<String, String> body
    );

    @POST("auth/v1/factors/{factorId}/challenge")
    Call<MfaChallengeResponse> createMfaChallenge(
            @Header("Authorization") String bearerToken,
            @Path("factorId") String factorId
    );

    @POST("auth/v1/factors/{factorId}/verify")
    Call<AuthResponse> verifyMfaChallenge(
            @Header("Authorization") String bearerToken,
            @Path("factorId") String factorId,
            @Body FactorVerifyRequest body
    );

    @POST("rest/v1/rpc/get_my_access_context")
    Call<AccessContextResponse> getMyAccessContext(@Header("Authorization") String bearerToken);

    @POST("rest/v1/rpc/log_my_auth_event")
    Call<Void> logAuthEvent(
            @Header("Authorization") String bearerToken,
            @Body LogEventRequest body
    );
}
