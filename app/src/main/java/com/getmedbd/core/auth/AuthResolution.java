package com.getmedbd.core.auth;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.session.AccountStatus;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.session.RoleMembership;
import java.util.List;

/**
 * Authoritative result of authenticating and resolving backend role/account status.
 */
public class AuthResolution {

    public enum Outcome {
        AUTHORIZED,
        EMAIL_UNVERIFIED,
        MFA_REQUIRED,
        PENDING_APPROVAL,
        ACTION_REQUIRED,
        SUSPENDED_OR_RESTRICTED,
        MULTI_ROLE_SELECT,
        ROLE_DENIED
    }

    @NonNull public final Outcome outcome;
    @Nullable public final CurrentSession session;
    @Nullable public final PortalRole requestedPortal;
    @Nullable public final AccountStatus accountStatus;
    @Nullable public final String message;
    @Nullable public final String emailForVerification;
    @Nullable public final String mfaFactorId;
    @Nullable public final List<RoleMembership> availableRoles;

    public AuthResolution(
            @NonNull Outcome outcome,
            @Nullable CurrentSession session,
            @Nullable PortalRole requestedPortal,
            @Nullable AccountStatus accountStatus,
            @Nullable String message,
            @Nullable String emailForVerification,
            @Nullable String mfaFactorId,
            @Nullable List<RoleMembership> availableRoles
    ) {
        this.outcome = outcome;
        this.session = session;
        this.requestedPortal = requestedPortal;
        this.accountStatus = accountStatus;
        this.message = message;
        this.emailForVerification = emailForVerification;
        this.mfaFactorId = mfaFactorId;
        this.availableRoles = availableRoles;
    }

    @NonNull
    public static AuthResolution authorized(@NonNull CurrentSession session) {
        return new AuthResolution(Outcome.AUTHORIZED, session, session.getRole(),
                AccountStatus.ACTIVE, null, null, null, session.getRoleMemberships());
    }
}
