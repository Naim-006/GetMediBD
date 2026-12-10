package com.getmedbd.core.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Immutable session snapshot bound to Supabase Auth identity, verification flags,
 * authoritative role memberships, and entity ownership scope.
 */
public class CurrentSession implements Serializable {

    private final String userId;
    private final String fullName;
    private final String email;
    private final String phone;
    private final PortalRole role;
    private final AccountStatus status;
    private final String scopedEntityId;
    private final Set<String> permissions;
    private final String accessToken;
    private final long expiresAtEpochMs;
    private final String refreshToken;
    private final boolean emailVerified;
    private final boolean phoneVerified;
    private final String aal;
    private final List<RoleMembership> roleMemberships;

    public CurrentSession(
            @NonNull String userId,
            @NonNull String fullName,
            @NonNull String email,
            @NonNull String phone,
            @NonNull PortalRole role,
            @NonNull AccountStatus status,
            @Nullable String scopedEntityId,
            @Nullable Set<String> permissions,
            @Nullable String accessToken,
            long expiresAtEpochMs
    ) {
        this(userId, fullName, email, phone, role, status, scopedEntityId, permissions,
                accessToken, expiresAtEpochMs, null, true, false, "aal1", Collections.emptyList());
    }

    public CurrentSession(
            @NonNull String userId,
            @NonNull String fullName,
            @NonNull String email,
            @NonNull String phone,
            @NonNull PortalRole role,
            @NonNull AccountStatus status,
            @Nullable String scopedEntityId,
            @Nullable Set<String> permissions,
            @Nullable String accessToken,
            long expiresAtEpochMs,
            @Nullable String refreshToken,
            boolean emailVerified,
            boolean phoneVerified,
            @Nullable String aal,
            @Nullable List<RoleMembership> roleMemberships
    ) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.status = status;
        this.scopedEntityId = scopedEntityId;
        this.permissions = permissions != null
                ? Collections.unmodifiableSet(new HashSet<>(permissions))
                : Collections.emptySet();
        this.accessToken = accessToken;
        this.expiresAtEpochMs = expiresAtEpochMs;
        this.refreshToken = refreshToken;
        this.emailVerified = emailVerified;
        this.phoneVerified = phoneVerified;
        this.aal = aal != null ? aal : "aal1";
        this.roleMemberships = roleMemberships != null
                ? Collections.unmodifiableList(new ArrayList<>(roleMemberships))
                : Collections.emptyList();
    }

    @NonNull public String getUserId() { return userId; }
    @NonNull public String getFullName() { return fullName; }
    @NonNull public String getEmail() { return email; }
    @NonNull public String getPhone() { return phone; }
    @NonNull public PortalRole getRole() { return role; }
    @NonNull public AccountStatus getStatus() { return status; }
    @Nullable public String getScopedEntityId() { return scopedEntityId; }
    @NonNull public Set<String> getPermissions() { return permissions; }
    @Nullable public String getAccessToken() { return accessToken; }
    public long getExpiresAtEpochMs() { return expiresAtEpochMs; }
    @Nullable public String getRefreshToken() { return refreshToken; }
    public boolean isEmailVerified() { return emailVerified; }
    public boolean isPhoneVerified() { return phoneVerified; }
    @NonNull public String getAal() { return aal; }
    @NonNull public List<RoleMembership> getRoleMemberships() { return roleMemberships; }

    public boolean isGuest() {
        return role == PortalRole.GUEST;
    }

    public boolean isExpired(long nowEpochMs) {
        if (role == PortalRole.GUEST) return false;
        return accessToken == null || accessToken.isEmpty() || expiresAtEpochMs <= nowEpochMs;
    }

    public boolean isValidNow(long nowEpochMs) {
        return status.canAccessPortal() && !isExpired(nowEpochMs);
    }

    public boolean hasPermission(@NonNull String permission) {
        if (!status.canAccessPortal()) return false;
        if (role == PortalRole.SUPER_ADMIN) return true;
        return permissions.contains(permission);
    }
}
