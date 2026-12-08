package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a payment and commission ledger entry.
 */
public final class AdminPaymentRecord extends BaseAdminRecord {

    @NonNull
    private final String transactionCode;
    @NonNull
    private final String orderCode;
    @NonNull
    private final String customerName;
    @NonNull
    private final String pharmacyName;
    private final double grossAmount;
    private final double commissionRatePercent;
    private final double commissionAmount;
    private final double netPayoutAmount;
    @NonNull
    private final PaymentMethod paymentMethod;
    @NonNull
    private final PaymentStatus paymentStatus;
    @Nullable
    private final String adminNote;

    public AdminPaymentRecord(
            @NonNull String id,
            @NonNull String transactionCode,
            @NonNull String orderCode,
            @NonNull String customerName,
            @NonNull String pharmacyName,
            double grossAmount,
            double commissionRatePercent,
            double commissionAmount,
            double netPayoutAmount,
            @NonNull PaymentMethod paymentMethod,
            @NonNull PaymentStatus paymentStatus,
            @Nullable String adminNote,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.transactionCode = transactionCode;
        this.orderCode = orderCode;
        this.customerName = customerName;
        this.pharmacyName = pharmacyName;
        this.grossAmount = grossAmount;
        this.commissionRatePercent = commissionRatePercent;
        this.commissionAmount = commissionAmount;
        this.netPayoutAmount = netPayoutAmount;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.adminNote = adminNote;
    }

    @NonNull
    public String getTransactionCode() {
        return transactionCode;
    }

    @NonNull
    public String getOrderCode() {
        return orderCode;
    }

    @NonNull
    public String getCustomerName() {
        return customerName;
    }

    @NonNull
    public String getPharmacyName() {
        return pharmacyName;
    }

    public double getGrossAmount() {
        return grossAmount;
    }

    public double getCommissionRatePercent() {
        return commissionRatePercent;
    }

    public double getCommissionAmount() {
        return commissionAmount;
    }

    public double getNetPayoutAmount() {
        return netPayoutAmount;
    }

    @NonNull
    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    @NonNull
    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    @Nullable
    public String getAdminNote() {
        return adminNote;
    }

    @NonNull
    public AdminPaymentRecord withStatus(
            @NonNull PaymentStatus newStatus,
            @Nullable String note
    ) {
        return new AdminPaymentRecord(
                getId(),
                transactionCode,
                orderCode,
                customerName,
                pharmacyName,
                grossAmount,
                commissionRatePercent,
                commissionAmount,
                netPayoutAmount,
                paymentMethod,
                newStatus,
                note,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return transactionCode + " " + orderCode + " " + customerName + " " + pharmacyName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminPaymentRecord)) return false;
        AdminPaymentRecord that = (AdminPaymentRecord) o;
        return Double.compare(that.grossAmount, grossAmount) == 0
                && Double.compare(that.commissionAmount, commissionAmount) == 0
                && Double.compare(that.netPayoutAmount, netPayoutAmount) == 0
                && getId().equals(that.getId())
                && transactionCode.equals(that.transactionCode)
                && orderCode.equals(that.orderCode)
                && paymentMethod == that.paymentMethod
                && paymentStatus == that.paymentStatus
                && Objects.equals(adminNote, that.adminNote);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), transactionCode, orderCode, paymentStatus);
    }
}
