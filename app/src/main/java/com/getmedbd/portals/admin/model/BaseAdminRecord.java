package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;

/**
 * Abstract base class for all domain records displayed and searched in Admin Portal lists.
 * Enforces identity encapsulation and polymorphic text search via {@link #getSearchableText()}.
 */
public abstract class BaseAdminRecord {

    @NonNull
    private final String id;
    @NonNull
    private final String createdAt;

    protected BaseAdminRecord(@NonNull String id, @NonNull String createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the combined searchable text for this record (e.g., name, email, license).
     */
    @NonNull
    public abstract String getSearchableText();

    /**
     * Case-insensitive substring check against {@link #getSearchableText()}.
     */
    public boolean matchesQuery(@Nullable String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        return getSearchableText().toLowerCase(Locale.ROOT).contains(normalizedQuery);
    }
}
