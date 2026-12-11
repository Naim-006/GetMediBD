package com.getmedbd.db.demo;

import com.getmedbd.db.models.Medicine;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared frontend demo models supporting all five GetMediBD portals.
 * Clearly isolated in com.getmedbd.db.demo for clean replacement by Supabase repositories later.
 */
public final class DemoModels {

    private DemoModels() {}

    public static class CartItem implements Serializable {
        public final Medicine medicine;
        public final String pharmacyId;
        public final String pharmacyName;
        public final String packLabel;
        public final double unitPrice;
        public int quantity;

        public CartItem(Medicine medicine, String pharmacyId, String pharmacyName, String packLabel, double unitPrice, int quantity) {
            this.medicine = medicine;
            this.pharmacyId = pharmacyId;
            this.pharmacyName = pharmacyName;
            this.packLabel = packLabel;
            this.unitPrice = unitPrice;
            this.quantity = Math.max(1, quantity);
        }

        public double getLineTotal() {
            return unitPrice * quantity;
        }
    }

    public static class DeliveryAddress implements Serializable {
        public final String id;
        public String label;
        public String area;
        public String fullAddress;
        public String phone;

        public DeliveryAddress(String id, String label, String area, String fullAddress, String phone) {
            this.id = id;
            this.label = label;
            this.area = area;
            this.fullAddress = fullAddress;
            this.phone = phone;
        }
    }

    public static class DetectedLine implements Serializable {
        public final String medicineId;
        public String name;
        public String dosage;
        public int quantity;
        public boolean selected;
        public double quotedPrice;

        public DetectedLine(String medicineId, String name, String dosage, int quantity, boolean selected, double quotedPrice) {
            this.medicineId = medicineId;
            this.name = name;
            this.dosage = dosage;
            this.quantity = quantity;
            this.selected = selected;
            this.quotedPrice = quotedPrice;
        }
    }

    public static class DemoPrescription implements Serializable {
        public final String id;
        public String orderId;
        public String customerName;
        public String area;
        public String pharmacyId;
        public String pharmacyName;
        public String doctorName;
        public String bmdcReg;
        public String hospital;
        public String urgency;
        public int ocrConfidence;
        public String status; // Pending Review, Quoted, Verified, Rejected
        public String submittedAt;
        public String clinicalNotes;
        public final List<DetectedLine> lines = new ArrayList<>();

        public DemoPrescription(String id, String orderId, String customerName, String area, String pharmacyId, String pharmacyName,
                                String doctorName, String bmdcReg, String hospital, String urgency, int ocrConfidence, String status, String submittedAt) {
            this.id = id;
            this.orderId = orderId;
            this.customerName = customerName;
            this.area = area;
            this.pharmacyId = pharmacyId;
            this.pharmacyName = pharmacyName;
            this.doctorName = doctorName;
            this.bmdcReg = bmdcReg;
            this.hospital = hospital;
            this.urgency = urgency;
            this.ocrConfidence = ocrConfidence;
            this.status = status;
            this.submittedAt = submittedAt;
        }
    }

    public static class CouponItem implements Serializable {
        public final String code;
        public final String title;
        public final String description;
        public final int discountPercent;
        public final double flatDiscount;
        public final double minOrder;
        public boolean active;

        public CouponItem(String code, String title, String description, int discountPercent, double flatDiscount, double minOrder, boolean active) {
            this.code = code;
            this.title = title;
            this.description = description;
            this.discountPercent = discountPercent;
            this.flatDiscount = flatDiscount;
            this.minOrder = minOrder;
            this.active = active;
        }
    }

    public static class CampaignItem implements Serializable {
        public final String id;
        public final String tag;
        public final String title;
        public final String subtitle;
        public final String category;

        public CampaignItem(String id, String tag, String title, String subtitle, String category) {
            this.id = id;
            this.tag = tag;
            this.title = title;
            this.subtitle = subtitle;
            this.category = category;
        }
    }

    public static class NotificationItem implements Serializable {
        public final String id;
        public final String portal;
        public final String title;
        public final String body;
        public final String time;
        public boolean read;

        public NotificationItem(String id, String portal, String title, String body, String time, boolean read) {
            this.id = id;
            this.portal = portal;
            this.title = title;
            this.body = body;
            this.time = time;
            this.read = read;
        }
    }

    public static class ReviewItem implements Serializable {
        public final String id;
        public final String targetId;
        public final String author;
        public final double rating;
        public final String comment;
        public final String date;
        public String pharmacyReply;

        public ReviewItem(String id, String targetId, String author, double rating, String comment, String date, String pharmacyReply) {
            this.id = id;
            this.targetId = targetId;
            this.author = author;
            this.rating = rating;
            this.comment = comment;
            this.date = date;
            this.pharmacyReply = pharmacyReply;
        }
    }

    public static class DisputeTicket implements Serializable {
        public final String id;
        public final String orderId;
        public final String customerName;
        public final String pharmacyName;
        public final String issue;
        public final double amount;
        public final String severity;
        public String status; // Open, Refunded, Escalated, Resolved
        public final String createdAt;

        public DisputeTicket(String id, String orderId, String customerName, String pharmacyName, String issue, double amount, String severity, String status, String createdAt) {
            this.id = id;
            this.orderId = orderId;
            this.customerName = customerName;
            this.pharmacyName = pharmacyName;
            this.issue = issue;
            this.amount = amount;
            this.severity = severity;
            this.status = status;
            this.createdAt = createdAt;
        }
    }

    public static class RiderApplicant implements Serializable {
        public final String id;
        public final String name;
        public final String phone;
        public final String vehicle;
        public final String plateNo;
        public final String zone;
        public String status; // Verified, Pending KYC, Suspended
        public final double rating;
        public final int trips;

        public RiderApplicant(String id, String name, String phone, String vehicle, String plateNo, String zone, String status, double rating, int trips) {
            this.id = id;
            this.name = name;
            this.phone = phone;
            this.vehicle = vehicle;
            this.plateNo = plateNo;
            this.zone = zone;
            this.status = status;
            this.rating = rating;
            this.trips = trips;
        }
    }

    public static class AdminAccount implements Serializable {
        public final String id;
        public String name;
        public String email;
        public String roleTitle;
        public String zone;
        public boolean active;

        public AdminAccount(String id, String name, String email, String roleTitle, String zone, boolean active) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.roleTitle = roleTitle;
            this.zone = zone;
            this.active = active;
        }
    }

    public static class StaffMember implements Serializable {
        public final String id;
        public String name;
        public String role;
        public String phone;
        public boolean active;

        public StaffMember(String id, String name, String role, String phone, boolean active) {
            this.id = id;
            this.name = name;
            this.role = role;
            this.phone = phone;
            this.active = active;
        }
    }

    public static class AuditEvent implements Serializable {
        public final String id;
        public final String time;
        public final String portal;
        public final String actor;
        public final String action;

        public AuditEvent(String id, String time, String portal, String actor, String action) {
            this.id = id;
            this.time = time;
            this.portal = portal;
            this.actor = actor;
            this.action = action;
        }
    }

    public static class PlatformSettings implements Serializable {
        public int commissionPct = 10;
        public double expressDeliveryFee = 40;
        public double coldChainSurcharge = 25;
        public double platformFee = 10;
        public boolean aiOcrSimulationEnabled = true;
        public boolean coldChainRouting = true;
        public boolean maintenanceMode = false;
        public boolean bkashEnabled = true;
        public boolean nagadEnabled = true;
        public boolean cardEnabled = true;
        public boolean codEnabled = true;
        public String ocrModel = "gemini-3.5-flash-lite";
    }

    public static class RbacPolicy implements Serializable {
        public boolean adminApproveKyc = true;
        public boolean adminIssueRefund = true;
        public boolean adminReassignOrder = true;
        public boolean pharmacistApproveRx = true;
        public boolean vendorEditPricing = true;
        public boolean riderCollectCod = true;
    }
}
