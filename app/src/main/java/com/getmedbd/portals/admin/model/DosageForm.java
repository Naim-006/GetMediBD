package com.getmedbd.portals.admin.model;

import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Enumerates supported pharmaceutical dosage forms for the Admin Medicines catalog.
 * Encapsulates each form's localized display label resource ID.
 */
public enum DosageForm {
    TABLET(R.string.admin_dosage_tablet),
    CAPSULE(R.string.admin_dosage_capsule),
    SYRUP(R.string.admin_dosage_syrup),
    INJECTION(R.string.admin_dosage_injection),
    OINTMENT(R.string.admin_dosage_ointment),
    DROPS(R.string.admin_dosage_drops),
    OTHER(R.string.admin_dosage_other);

    @StringRes
    private final int labelRes;

    DosageForm(@StringRes int labelRes) {
        this.labelRes = labelRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }
}
