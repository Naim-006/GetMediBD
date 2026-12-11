package com.getmedbd.db.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Customer Order model supporting multi-vendor tracking, OTP verification, and Cold-Chain telemetry.
 */
public class Order implements Serializable {

    public static class OrderItem implements Serializable {
        private String medicineId;
        private String medicineName;
        private String packLabel;
        private int quantity;
        private double unitPrice;

        public OrderItem() {}

        public OrderItem(String medicineId, String medicineName, String packLabel, int quantity, double unitPrice) {
            this.medicineId = medicineId;
            this.medicineName = medicineName;
            this.packLabel = packLabel;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }

        public String getMedicineId() { return medicineId; }
        public void setMedicineId(String medicineId) { this.medicineId = medicineId; }
        public String getMedicineName() { return medicineName; }
        public void setMedicineName(String medicineName) { this.medicineName = medicineName; }
        public String getPackLabel() { return packLabel; }
        public void setPackLabel(String packLabel) { this.packLabel = packLabel; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public double getUnitPrice() { return unitPrice; }
        public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
    }

    private String id;
    private String userId;
    private String status;

    private String customerName = "Naim Hossain";
    private String customerArea = "Mirpur 10, Dhaka";
    private String customerPhone = "+880 1712-449820";
    private String pharmacyId = "p1";
    private String pharmacyName = "Lazz Pharma · Mirpur 10";
    private String rxStatus = "Approved";
    private boolean coldChain;
    private String tempReading = "21.0°C";
    private String paymentMethod = "bKash";
    private String otp = "4829";
    private String createdAt = "Just now";
    private String riderName = "Tanvir Ahmed";
    private String riderPhone = "+880 1711-009281";
    private double subtotal;
    private double deliveryFee;
    private double coldSurcharge;
    private double discount;
    private double total;
    private List<OrderItem> items = new ArrayList<>();

    public Order() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerArea() { return customerArea; }
    public void setCustomerArea(String customerArea) { this.customerArea = customerArea; }
    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
    public String getPharmacyId() { return pharmacyId; }
    public void setPharmacyId(String pharmacyId) { this.pharmacyId = pharmacyId; }
    public String getPharmacyName() { return pharmacyName; }
    public void setPharmacyName(String pharmacyName) { this.pharmacyName = pharmacyName; }
    public String getRxStatus() { return rxStatus; }
    public void setRxStatus(String rxStatus) { this.rxStatus = rxStatus; }
    public boolean isColdChain() { return coldChain; }
    public void setColdChain(boolean coldChain) { this.coldChain = coldChain; }
    public String getTempReading() { return tempReading; }
    public void setTempReading(String tempReading) { this.tempReading = tempReading; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getOtp() { return otp; }
    public void setOtp(String otp) { this.otp = otp; }
    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
    public String getRiderName() { return riderName; }
    public void setRiderName(String riderName) { this.riderName = riderName; }
    public String getRiderPhone() { return riderPhone; }
    public void setRiderPhone(String riderPhone) { this.riderPhone = riderPhone; }
    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }
    public double getDeliveryFee() { return deliveryFee; }
    public void setDeliveryFee(double deliveryFee) { this.deliveryFee = deliveryFee; }
    public double getColdSurcharge() { return coldSurcharge; }
    public void setColdSurcharge(double coldSurcharge) { this.coldSurcharge = coldSurcharge; }
    public double getDiscount() { return discount; }
    public void setDiscount(double discount) { this.discount = discount; }
    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
}
