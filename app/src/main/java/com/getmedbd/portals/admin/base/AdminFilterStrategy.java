package com.getmedbd.portals.admin.base;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.model.BaseAdminRecord;

/**
 * Strategy Pattern functional interface for polymorphic filtering of {@link BaseAdminRecord} lists.
 *
 * @param <T> concrete record type
 */
@FunctionalInterface
public interface AdminFilterStrategy<T extends BaseAdminRecord> {

    /**
     * Evaluates whether the given record satisfies this filter strategy.
     */
    boolean matches(@NonNull T record);
}
