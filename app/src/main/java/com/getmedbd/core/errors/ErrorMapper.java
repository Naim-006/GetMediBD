package com.getmedbd.core.errors;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.session.AccountStatus;
import com.getmedbd.core.session.PortalRole;

/**
 * Centralized error mapping across Authentication, Authorization, Validation, and Network failures.
 */
public final class ErrorMapper {

    private ErrorMapper() {}

    @NonNull
    public static String forAccountStatus(@NonNull AccountStatus status) {
        switch (status) {
            case UNVERIFIED:
                return "Please verify your email address before accessing your account.";
            case BLOCKED:
                return "Your account access has been blocked for security reasons. Contact Support.";
            case SUSPENDED:
                return "Your account is currently suspended. Contact GetMediBD Care Desk.";
            case DEACTIVATED:
                return "This staff account has been deactivated by Super Admin.";
            case REJECTED:
                return "Your partner application was declined. Review notes before reapplying.";
            case ACTION_REQUIRED:
                return "Action required: please review and resubmit your verification documents.";
            case PENDING_KYC:
                return "Your partner verification is currently under review.";
            case RESTRICTED:
                return "Your account access is temporarily restricted.";
            case ACTIVE:
            default:
                return "";
        }
    }

    @NonNull
    public static String forRoleMismatch(@NonNull PortalRole actual, @NonNull PortalRole expected) {
        return "Access denied: this account belongs to " + actual.getDisplayName()
                + " Portal, not " + expected.getDisplayName() + " Portal.";
    }

    @NonNull
    public static String forUnauthorizedRoute(@Nullable PortalRole targetPortal) {
        if (targetPortal == null) return "Session invalid. Please sign in to continue.";
        return "Unauthorized: you do not have permission to open " + targetPortal.getDisplayName() + " Portal.";
    }

    @NonNull
    public static String forPortalCredentialMismatch(@NonNull PortalRole expectedPortal) {
        return "This account is not registered for " + expectedPortal.getDisplayName()
                + " sign-in. Please use the correct portal for this account.";
    }

    @NonNull
    public static String forExpiredSession() {
        return "Your session expired. Please sign in again to continue.";
    }

    @NonNull
    public static String forNetworkFailure(@Nullable Throwable error) {
        if (error == null) {
            return "Unable to reach GetMediBD servers. Check your internet connection and try again.";
        }
        if (error instanceof java.io.IOException) {
            String raw = error.getMessage() != null ? error.getMessage().toLowerCase(java.util.Locale.US) : "";
            if (raw.contains("unable to resolve host") || raw.contains("timeout") || raw.contains("failed to connect")
                    || raw.contains("unreachable") || raw.contains("connection refused") || raw.contains("ssl")
                    || raw.contains("network")) {
                return "No internet connection. Please check your network and try again.";
            }
            return "Unable to reach GetMediBD servers. Please check your connection and try again.";
        }
        String msg = error.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            return "Something went wrong. Please try again.";
        }
        return "Something went wrong. Please try again.";
    }

    @NonNull
    public static String forUnexpectedFailure(@Nullable Throwable error) {
        if (error instanceof java.io.IOException) return forNetworkFailure(error);
        return "Something went wrong. Please try again.";
    }
}
