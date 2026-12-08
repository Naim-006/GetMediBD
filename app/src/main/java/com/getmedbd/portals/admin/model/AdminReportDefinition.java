package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import java.util.Objects;

/**
 * Immutable model representing a selectable report template in the Reports tab.
 */
public final class AdminReportDefinition extends BaseAdminRecord {

    @NonNull
    private final String reportKey;
    @StringRes
    private final int titleRes;
    @StringRes
    private final int descriptionRes;

    public AdminReportDefinition(
            @NonNull String id,
            @NonNull String reportKey,
            @StringRes int titleRes,
            @StringRes int descriptionRes
    ) {
        super(id, "");
        this.reportKey = reportKey;
        this.titleRes = titleRes;
        this.descriptionRes = descriptionRes;
    }

    @NonNull
    public String getReportKey() {
        return reportKey;
    }

    @StringRes
    public int getTitleRes() {
        return titleRes;
    }

    @StringRes
    public int getDescriptionRes() {
        return descriptionRes;
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return reportKey;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminReportDefinition)) return false;
        AdminReportDefinition that = (AdminReportDefinition) o;
        return titleRes == that.titleRes
                && descriptionRes == that.descriptionRes
                && getId().equals(that.getId())
                && reportKey.equals(that.reportKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), reportKey, titleRes);
    }
}
