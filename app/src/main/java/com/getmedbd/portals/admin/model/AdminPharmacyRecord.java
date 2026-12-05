package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a pharmacy partner and its verification state.
 */
public final class AdminPharmacyRecord extends BaseAdminRecord {

    @NonNull
    private final String name;
    @NonNull
    private final String ownerName;
    @NonNull
    private final String licenseNumber;
    @NonNull
    private final String phone;
    @NonNull
    private final String address;
    @Nullable
    private final String documentUrl;
    @NonNull
    private final VerificationStatus status;
    @Nullable
    private final String rejectionReason;

    public AdminPharmacyRecord(
            @NonNull String id,
            @NonNull String name,
            @NonNull String ownerName,
            @NonNull String licenseNumber,
            @NonNull String phone,
            @NonNull String address,
            @Nullable String documentUrl,
            @NonNull VerificationStatus status,
            @Nullable String rejectionReason,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.name = name;
        this.ownerName = ownerName;
        this.licenseNumber = licenseNumber;
        this.phone = phone;
        this.address = address;
        this.documentUrl = documentUrl;
        this.status = status;
        this.rejectionReason = rejectionReason;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @NonNull
    public String getOwnerName() {
        return ownerName;
    }

    @NonNull
    public String getLicenseNumber() {
        return licenseNumber;
    }

    @NonNull
    public String getPhone() {
        return phone;
    }

    @NonNull
    public String getAddress() {
        return address;
    }

    @Nullable
    public String getDocumentUrl() {
        return documentUrl;
    }

    @NonNull
    public VerificationStatus getStatus() {
        return status;
    }

    @Nullable
    public String getRejectionReason() {
        return rejectionReason;
    }

    /**
     * Returns a new immutable copy with an updated verification status and optional rejection reason.
     */
    @NonNull
    public AdminPharmacyRecord withStatus(
            @NonNull VerificationStatus newStatus,
            @Nullable String newRejectionReason
    ) {
        return new AdminPharmacyRecord(
                getId(),
                name,
                ownerName,
                licenseNumber,
                phone,
                address,
                documentUrl,
                newStatus,
                newRejectionReason,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return name + " " + licenseNumber + " " + address + " " + ownerName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminPharmacyRecord)) return false;
        AdminPharmacyRecord that = (AdminPharmacyRecord) o;
        return getId().equals(that.getId())
                && name.equals(that.name)
                && ownerName.equals(that.ownerName)
                && licenseNumber.equals(that.licenseNumber)
                && phone.equals(that.phone)
                && address.equals(that.address)
                && Objects.equals(documentUrl, that.documentUrl)
                && status == that.status
                && Objects.equals(rejectionReason, that.rejectionReason)
                && getCreatedAt().equals(that.getCreatedAt());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), name, licenseNumber, status);
    }
}
