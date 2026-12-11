package com.getmedbd.core.auth.supabase;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

/**
 * Pure Java DTOs matching Supabase GoTrue (/auth/v1) and PostgREST (/rest/v1) JSON contracts.
 */
public final class SupabaseAuthModels {

    private SupabaseAuthModels() {}

    public static class SignUpRequest {
        public final String email;
        public final String password;
        public final Map<String, Object> data;

        public SignUpRequest(String email, String password, Map<String, Object> data) {
            this.email = email;
            this.password = password;
            this.data = data;
        }
    }

    public static class EmailSignInRequest {
        public final String email;
        public final String password;

        public EmailSignInRequest(String email, String password) {
            this.email = email;
            this.password = password;
        }
    }

    public static class PhoneSignInRequest {
        public final String phone;
        public final String password;

        public PhoneSignInRequest(String phone, String password) {
            this.phone = phone;
            this.password = password;
        }
    }

    public static class RefreshTokenRequest {
        @SerializedName("refresh_token")
        public final String refreshToken;

        public RefreshTokenRequest(String refreshToken) {
            this.refreshToken = refreshToken;
        }
    }

    public static class ResendRequest {
        public final String type;
        public final String email;
        public final String phone;

        public ResendRequest(String type, String email, String phone) {
            this.type = type;
            this.email = email;
            this.phone = phone;
        }
    }

    public static class RecoverRequest {
        public final String email;

        public RecoverRequest(String email) {
            this.email = email;
        }
    }

    public static class UpdateUserRequest {
        public String email;
        public String phone;
        public String password;
        public Map<String, Object> data;
    }

    public static class VerifyOtpRequest {
        public final String type;
        public final String email;
        public final String phone;
        public final String token;

        public VerifyOtpRequest(String type, String email, String phone, String token) {
            this.type = type;
            this.email = email;
            this.phone = phone;
            this.token = token;
        }
    }

    public static class FactorVerifyRequest {
        @SerializedName("challenge_id")
        public final String challengeId;
        public final String code;

        public FactorVerifyRequest(String challengeId, String code) {
            this.challengeId = challengeId;
            this.code = code;
        }
    }

    public static class LogEventRequest {
        @SerializedName("p_event_type")
        public final String eventType;
        @SerializedName("p_actor_role")
        public final String actorRole;

        public LogEventRequest(String eventType, String actorRole) {
            this.eventType = eventType;
            this.actorRole = actorRole;
        }
    }

    public static class AuthResponse {
        @SerializedName("access_token")
        public String accessToken;
        @SerializedName("refresh_token")
        public String refreshToken;
        @SerializedName("expires_in")
        public long expiresIn;
        @SerializedName("token_type")
        public String tokenType;
        public UserDto user;
    }

    public static class UserDto {
        public String id;
        public String email;
        public String phone;
        @SerializedName("email_confirmed_at")
        public String emailConfirmedAt;
        @SerializedName("phone_confirmed_at")
        public String phoneConfirmedAt;
        @SerializedName("user_metadata")
        public Map<String, Object> userMetadata;
        public List<Object> identities;
        public List<FactorDto> factors;
    }

    public static class FactorDto {
        public String id;
        @SerializedName("factor_type")
        public String factorType;
        public String status;
        @SerializedName("friendly_name")
        public String friendlyName;
    }

    public static class MfaChallengeResponse {
        public String id;
        @SerializedName("expires_at")
        public long expiresAt;
    }

    public static class AccessContextResponse {
        @SerializedName("user_id")
        public String userId;
        @SerializedName("full_name")
        public String fullName;
        @SerializedName("phone_e164")
        public String phoneE164;
        @SerializedName("phone_verified")
        public boolean phoneVerified;
        @SerializedName("account_status")
        public String accountStatus;
        @SerializedName("reason_code")
        public String reasonCode;
        public List<RoleItemDto> roles;
        public List<String> permissions;
    }

    public static class RoleItemDto {
        public String role;
        public String status;
        @SerializedName("scoped_entity_id")
        public String scopedEntityId;
        @SerializedName("status_reason")
        public String statusReason;
    }

    public static class SupabaseErrorDto {
        public String code;
        @SerializedName("error_code")
        public String errorCode;
        public String msg;
        public String message;
        @SerializedName("error_description")
        public String errorDescription;
        public String error;
    }
}
