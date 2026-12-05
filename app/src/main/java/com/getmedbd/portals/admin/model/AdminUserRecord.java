package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;

import java.util.Locale;
import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a platform user account.
 */
public final class AdminUserRecord extends BaseAdminRecord {

    @NonNull
    private final String fullName;
    @NonNull
    private final String email;
    @NonNull
    private final String phone;
    @NonNull
    private final UserRole role;
    @NonNull
    private final AccountStatus status;
    private final int totalOrders;

    public AdminUserRecord(
            @NonNull String id,
            @NonNull String fullName,
            @NonNull String email,
            @NonNull String phone,
            @NonNull UserRole role,
            @NonNull AccountStatus status,
            int totalOrders,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.role = role;
        this.status = status;
        this.totalOrders = totalOrders;
    }

    @NonNull
    public String getFullName() {
        return fullName;
    }

    @NonNull
    public String getEmail() {
        return email;
    }

    @NonNull
    public String getPhone() {
        return phone;
    }

    @NonNull
    public UserRole getRole() {
        return role;
    }

    @NonNull
    public AccountStatus getStatus() {
        return status;
    }

    public int getTotalOrders() {
        return totalOrders;
    }

    /**
     * Returns the uppercase initial character for the user avatar badge.
     */
    @NonNull
    public String getAvatarInitial() {
        String trimmed = fullName.trim();
        if (trimmed.isEmpty()) {
            return "?";
        }
        return trimmed.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    /**
     * Returns a new immutable copy with an updated {@link AccountStatus}.
     */
    @NonNull
    public AdminUserRecord withStatus(@NonNull AccountStatus newStatus) {
        return new AdminUserRecord(
                getId(),
                fullName,
                email,
                phone,
                role,
                newStatus,
                totalOrders,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return fullName + " " + email + " " + phone;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminUserRecord)) return false;
        AdminUserRecord that = (AdminUserRecord) o;
        return totalOrders == that.totalOrders
                && getId().equals(that.getId())
                && fullName.equals(that.fullName)
                && email.equals(that.email)
                && phone.equals(that.phone)
                && role == that.role
                && status == that.status
                && getCreatedAt().equals(that.getCreatedAt());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), email, role, status);
    }
}
