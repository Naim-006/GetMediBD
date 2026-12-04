package com.getmedbd.portals.admin.base;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

/**
 * Immutable model representing a selectable module card on the Admin Home grid.
 */
public final class AdminModule {

    @NonNull
    private final AdminSection section;
    @StringRes
    private final int titleRes;
    @StringRes
    private final int descriptionRes;
    @DrawableRes
    private final int iconRes;

    public AdminModule(@NonNull AdminSection section) {
        this.section = section;
        this.titleRes = section.getTitleRes();
        this.descriptionRes = section.getSubtitleRes();
        this.iconRes = section.getIconRes();
    }

    @NonNull
    public AdminSection getSection() {
        return section;
    }

    @StringRes
    public int getTitleRes() {
        return titleRes;
    }

    @StringRes
    public int getDescriptionRes() {
        return descriptionRes;
    }

    @DrawableRes
    public int getIconRes() {
        return iconRes;
    }
}
