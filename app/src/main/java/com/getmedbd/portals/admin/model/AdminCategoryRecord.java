package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a medicine category.
 */
public final class AdminCategoryRecord extends BaseAdminRecord {

    @NonNull
    private final String name;
    @NonNull
    private final String description;
    private final boolean active;
    private final int medicineCount;

    public AdminCategoryRecord(
            @NonNull String id,
            @NonNull String name,
            @NonNull String description,
            boolean active,
            int medicineCount,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.name = name;
        this.description = description;
        this.active = active;
        this.medicineCount = medicineCount;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @NonNull
    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public int getMedicineCount() {
        return medicineCount;
    }

    /**
     * Returns a new immutable copy with updated active status.
     */
    @NonNull
    public AdminCategoryRecord withActive(boolean newActive) {
        return new AdminCategoryRecord(
                getId(),
                name,
                description,
                newActive,
                medicineCount,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return name + " " + description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminCategoryRecord)) return false;
        AdminCategoryRecord that = (AdminCategoryRecord) o;
        return active == that.active
                && medicineCount == that.medicineCount
                && getId().equals(that.getId())
                && name.equals(that.name)
                && description.equals(that.description)
                && getCreatedAt().equals(that.getCreatedAt());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), name, active, medicineCount);
    }
}
