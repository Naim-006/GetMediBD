package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a medicine entry in the platform catalog.
 */
public final class AdminMedicineRecord extends BaseAdminRecord {

    @NonNull
    private final String brandName;
    @NonNull
    private final String genericName;
    @NonNull
    private final String strength;
    @NonNull
    private final DosageForm dosageForm;
    @NonNull
    private final String manufacturer;
    @NonNull
    private final String categoryId;
    @NonNull
    private final String categoryName;
    private final double unitPrice;
    private final boolean prescriptionRequired;
    private final boolean active;

    public AdminMedicineRecord(
            @NonNull String id,
            @NonNull String brandName,
            @NonNull String genericName,
            @NonNull String strength,
            @NonNull DosageForm dosageForm,
            @NonNull String manufacturer,
            @NonNull String categoryId,
            @NonNull String categoryName,
            double unitPrice,
            boolean prescriptionRequired,
            boolean active,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.brandName = brandName;
        this.genericName = genericName;
        this.strength = strength;
        this.dosageForm = dosageForm;
        this.manufacturer = manufacturer;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.unitPrice = unitPrice;
        this.prescriptionRequired = prescriptionRequired;
        this.active = active;
    }

    @NonNull
    public String getBrandName() {
        return brandName;
    }

    @NonNull
    public String getGenericName() {
        return genericName;
    }

    @NonNull
    public String getStrength() {
        return strength;
    }

    @NonNull
    public DosageForm getDosageForm() {
        return dosageForm;
    }

    @NonNull
    public String getManufacturer() {
        return manufacturer;
    }

    @NonNull
    public String getCategoryId() {
        return categoryId;
    }

    @NonNull
    public String getCategoryName() {
        return categoryName;
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public boolean isPrescriptionRequired() {
        return prescriptionRequired;
    }

    public boolean isActive() {
        return active;
    }

    /**
     * Returns a new immutable copy with updated active status.
     */
    @NonNull
    public AdminMedicineRecord withActive(boolean newActive) {
        return new AdminMedicineRecord(
                getId(),
                brandName,
                genericName,
                strength,
                dosageForm,
                manufacturer,
                categoryId,
                categoryName,
                unitPrice,
                prescriptionRequired,
                newActive,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return brandName + " " + genericName + " " + manufacturer + " " + categoryName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminMedicineRecord)) return false;
        AdminMedicineRecord that = (AdminMedicineRecord) o;
        return Double.compare(that.unitPrice, unitPrice) == 0
                && prescriptionRequired == that.prescriptionRequired
                && active == that.active
                && getId().equals(that.getId())
                && brandName.equals(that.brandName)
                && genericName.equals(that.genericName)
                && strength.equals(that.strength)
                && dosageForm == that.dosageForm
                && manufacturer.equals(that.manufacturer)
                && categoryId.equals(that.categoryId)
                && categoryName.equals(that.categoryName)
                && getCreatedAt().equals(that.getCreatedAt());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), brandName, genericName, strength, dosageForm, unitPrice, active);
    }
}
