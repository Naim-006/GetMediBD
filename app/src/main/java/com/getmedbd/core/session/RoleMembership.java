package com.getmedbd.core.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.io.Serializable;

/**
 * Authoritative role membership record fetched from public.user_roles.
 */
public class RoleMembership implements Serializable {

    private final PortalRole role;
    private final AccountStatus status;
    private final String scopedEntityId;
    private final String statusReason;

    public RoleMembership(
            @NonNull PortalRole role,
            @NonNull AccountStatus status,
            @Nullable String scopedEntityId,
            @Nullable String statusReason
    ) {
        this.role = role;
        this.status = status;
        this.scopedEntityId = scopedEntityId;
        this.statusReason = statusReason;
    }

    @NonNull public PortalRole getRole() { return role; }
    @NonNull public AccountStatus getStatus() { return status; }
    @Nullable public String getScopedEntityId() { return scopedEntityId; }
    @Nullable public String getStatusReason() { return statusReason; }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }
}
