package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing an order monitored by operations.
 */
public final class AdminOrderRecord extends BaseAdminRecord {

    @NonNull
    private final String orderCode;
    @NonNull
    private final String customerName;
    @NonNull
    private final String pharmacyName;
    @Nullable
    private final String riderName;
    private final int itemCount;
    private final double totalAmount;
    @NonNull
    private final PaymentMethod paymentMethod;
    @NonNull
    private final OrderStatus orderStatus;
    private final boolean prescriptionAttached;
    @Nullable
    private final String adminNote;

    public AdminOrderRecord(
            @NonNull String id,
            @NonNull String orderCode,
            @NonNull String customerName,
            @NonNull String pharmacyName,
            @Nullable String riderName,
            int itemCount,
            double totalAmount,
            @NonNull PaymentMethod paymentMethod,
            @NonNull OrderStatus orderStatus,
            boolean prescriptionAttached,
            @Nullable String adminNote,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.orderCode = orderCode;
        this.customerName = customerName;
        this.pharmacyName = pharmacyName;
        this.riderName = riderName;
        this.itemCount = itemCount;
        this.totalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
        this.orderStatus = orderStatus;
        this.prescriptionAttached = prescriptionAttached;
        this.adminNote = adminNote;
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

    @Nullable
    public String getRiderName() {
        return riderName;
    }

    public int getItemCount() {
        return itemCount;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    @NonNull
    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    @NonNull
    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public boolean isPrescriptionAttached() {
        return prescriptionAttached;
    }

    @Nullable
    public String getAdminNote() {
        return adminNote;
    }

    /**
     * Returns an immutable copy with an updated {@link OrderStatus} and optional admin note.
     */
    @NonNull
    public AdminOrderRecord withStatusUpdate(
            @NonNull OrderStatus newStatus,
            @Nullable String note
    ) {
        return new AdminOrderRecord(
                getId(),
                orderCode,
                customerName,
                pharmacyName,
                riderName,
                itemCount,
                totalAmount,
                paymentMethod,
                newStatus,
                prescriptionAttached,
                note,
                getCreatedAt()
        );
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return orderCode + " " + customerName + " " + pharmacyName + " "
                + (riderName != null ? riderName : "");
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminOrderRecord)) return false;
        AdminOrderRecord that = (AdminOrderRecord) o;
        return itemCount == that.itemCount
                && Double.compare(that.totalAmount, totalAmount) == 0
                && prescriptionAttached == that.prescriptionAttached
                && getId().equals(that.getId())
                && orderCode.equals(that.orderCode)
                && customerName.equals(that.customerName)
                && pharmacyName.equals(that.pharmacyName)
                && Objects.equals(riderName, that.riderName)
                && paymentMethod == that.paymentMethod
                && orderStatus == that.orderStatus
                && Objects.equals(adminNote, that.adminNote)
                && getCreatedAt().equals(that.getCreatedAt());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), orderCode, orderStatus, totalAmount);
    }
}
