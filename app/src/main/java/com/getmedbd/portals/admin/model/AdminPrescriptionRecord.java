package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a scanned prescription monitored for OCR quality.
 */
public final class AdminPrescriptionRecord extends BaseAdminRecord {

    private static final double LOW_CONFIDENCE_THRESHOLD = 70.0;

    @NonNull
    private final String prescriptionCode;
    @NonNull
    private final String customerName;
    @Nullable
    private final String linkedOrderCode;
    @Nullable
    private final String imageUrl;
    @NonNull
    private final String extractedSummary;
    @NonNull
    private final OcrSource ocrSource;
    private final double ocrConfidencePercent;
    @NonNull
    private final PrescriptionReviewStatus reviewStatus;
    @Nullable
    private final String reviewerNote;

    public AdminPrescriptionRecord(
            @NonNull String id,
            @NonNull String prescriptionCode,
            @NonNull String customerName,
            @Nullable String linkedOrderCode,
            @Nullable String imageUrl,
            @NonNull String extractedSummary,
            @NonNull OcrSource ocrSource,
            double ocrConfidencePercent,
            @NonNull PrescriptionReviewStatus reviewStatus,
            @Nullable String reviewerNote,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.prescriptionCode = prescriptionCode;
        this.customerName = customerName;
        this.linkedOrderCode = linkedOrderCode;
        this.imageUrl = imageUrl;
        this.extractedSummary = extractedSummary;
        this.ocrSource = ocrSource;
        this.ocrConfidencePercent = ocrConfidencePercent;
        this.reviewStatus = reviewStatus;
        this.reviewerNote = reviewerNote;
    }

    @NonNull
    public String getPrescriptionCode() {
        return prescriptionCode;
    }

    @NonNull
    public String getCustomerName() {
        return customerName;
    }

    @Nullable
    public String getLinkedOrderCode() {
        return linkedOrderCode;
    }

    @Nullable
    public String getImageUrl() {
        return imageUrl;
    }

    @NonNull
    public String getExtractedSummary() {
        return extractedSummary;
    }

    @NonNull
    public OcrSource getOcrSource() {
        return ocrSource;
    }

    public double getOcrConfidencePercent() {
        return ocrConfidencePercent;
    }

    @NonNull
    public PrescriptionReviewStatus getReviewStatus() {
        return reviewStatus;
    }

    @Nullable
    public String getReviewerNote() {
        return reviewerNote;
    }

    /**
     * Returns {@code true} when OCR confidence is below 70.0%.
     */
    public boolean isLowConfidence() {
        return ocrConfidencePercent < LOW_CONFIDENCE_THRESHOLD;
    }

    /**
     * Returns an immutable copy with an updated review status and reviewer note.
     */
    @NonNull
    public AdminPrescriptionRecord withReviewDecision(
            @NonNull PrescriptionReviewStatus newStatus,
            @Nullable String note
    ) {
        return new AdminPrescriptionRecord(
                getId(),
                prescriptionCode,
                customerName,
                linkedOrderCode,
                imageUrl,
                extractedSummary,
                ocrSource,
                ocrConfidencePercent,
                newStatus,
                note,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return prescriptionCode + " " + customerName + " "
                + (linkedOrderCode != null ? linkedOrderCode : "") + " " + extractedSummary;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminPrescriptionRecord)) return false;
        AdminPrescriptionRecord that = (AdminPrescriptionRecord) o;
        return Double.compare(that.ocrConfidencePercent, ocrConfidencePercent) == 0
                && getId().equals(that.getId())
                && prescriptionCode.equals(that.prescriptionCode)
                && customerName.equals(that.customerName)
                && Objects.equals(linkedOrderCode, that.linkedOrderCode)
                && Objects.equals(imageUrl, that.imageUrl)
                && extractedSummary.equals(that.extractedSummary)
                && ocrSource == that.ocrSource
                && reviewStatus == that.reviewStatus
                && Objects.equals(reviewerNote, that.reviewerNote)
                && getCreatedAt().equals(that.getCreatedAt());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), prescriptionCode, reviewStatus, ocrConfidencePercent);
    }
}
