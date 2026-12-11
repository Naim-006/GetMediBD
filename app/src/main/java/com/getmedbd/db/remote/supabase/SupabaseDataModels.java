package com.getmedbd.db.remote.supabase;

import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Order;
import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * PostgREST DTOs mapped 1:1 to public schema tables defined in supabase.sql.txt.
 */
public final class SupabaseDataModels {

    private SupabaseDataModels() {}

    public static class PharmacyDto {
        public String id;
        public String name;
        public String branch;
        public String address;
        @SerializedName("dgda_license") public String dgdaLicense;
        @SerializedName("pharmacist_reg") public String pharmacistReg;
        public Double rating;
        @SerializedName("review_count") public Integer reviewCount;
        public String eta;
        @SerializedName("eta_minutes") public Integer etaMinutes;
        public String distance;
        @SerializedName("delivery_fee") public Double deliveryFee;
        @SerializedName("operating_hours") public String operatingHours;
        public Boolean verified;
        @SerializedName("is_open") public Boolean isOpen;
        public String status;
        @SerializedName("cold_chain_capable") public Boolean coldChainCapable;
    }

    public static class MedicineDto {
        public String id;
        public String name;
        public String strength;
        @SerializedName("generic_name") public String genericName;
        public String brand;
        public String category;
        @SerializedName("dosage_form") public String dosageForm;
        @SerializedName("rx_required") public Boolean rxRequired;
        @SerializedName("cold_chain") public Boolean coldChain;
        public Double rating;
        @SerializedName("review_count") public Integer reviewCount;
        @SerializedName("model_type") public String modelType;
        @SerializedName("label_theme") public String labelTheme;
        public String badge;
        @SerializedName("batch_no") public String batchNo;
        public String expiry;
        public Integer stock;
        public Boolean featured;
        @SerializedName("base_price") public Double basePrice;
        public String description;
        @SerializedName("usage_safety_note") public String usageSafetyNote;
        public List<Medicine.PackOption> packs;
        public List<Medicine.VendorOffer> offers;
    }

    public static class AddressDto {
        public String id;
        @SerializedName("user_id") public String userId;
        public String label;
        public String area;
        @SerializedName("full_address") public String fullAddress;
        public String phone;
    }

    public static class OrderDto {
        public String id;
        @SerializedName("customer_user_id") public String customerUserId;
        @SerializedName("customer_name") public String customerName;
        @SerializedName("customer_area") public String customerArea;
        @SerializedName("customer_phone") public String customerPhone;
        @SerializedName("pharmacy_id") public String pharmacyId;
        @SerializedName("pharmacy_name") public String pharmacyName;
        @SerializedName("rider_id") public String riderId;
        @SerializedName("rider_name") public String riderName;
        public String status;
        @SerializedName("rx_status") public String rxStatus;
        @SerializedName("cold_chain") public Boolean coldChain;
        @SerializedName("temp_reading") public String tempReading;
        @SerializedName("payment_method") public String paymentMethod;
        @SerializedName("delivery_otp") public String deliveryOtp;
        @SerializedName("created_at_label") public String createdAtLabel;
        public Double subtotal;
        @SerializedName("delivery_fee") public Double deliveryFee;
        @SerializedName("cold_surcharge") public Double coldSurcharge;
        public Double discount;
        public Double total;
        public List<Order.OrderItem> items;
    }

    public static class PrescriptionDto {
        public String id;
        @SerializedName("user_id") public String userId;
        @SerializedName("order_id") public String orderId;
        @SerializedName("customer_name") public String customerName;
        public String area;
        @SerializedName("pharmacy_id") public String pharmacyId;
        @SerializedName("pharmacy_name") public String pharmacyName;
        @SerializedName("doctor_name") public String doctorName;
        @SerializedName("bmdc_reg") public String bmdcReg;
        public String hospital;
        public String urgency;
        @SerializedName("ocr_confidence") public Integer ocrConfidence;
        public String status;
        @SerializedName("submitted_at") public String submittedAt;
        @SerializedName("clinical_notes") public String clinicalNotes;
        public List<DemoModels.DetectedLine> lines;
    }

    public static class DeliveryDto {
        public String id;
        @SerializedName("order_id") public String orderId;
        @SerializedName("pharmacy_id") public String pharmacyId;
        @SerializedName("pharmacy_name") public String pharmacyName;
        @SerializedName("pharmacy_address") public String pharmacyAddress;
        @SerializedName("pharmacy_phone") public String pharmacyPhone;
        @SerializedName("customer_name") public String customerName;
        @SerializedName("customer_phone") public String customerPhone;
        @SerializedName("delivery_address") public String deliveryAddress;
        @SerializedName("rider_id") public String riderId;
        public String status;
        @SerializedName("delivery_fee") public Double deliveryFee;
        @SerializedName("cod_amount") public Double codAmount;
        @SerializedName("is_cod") public Boolean isCod;
        @SerializedName("distance_km") public Double distanceKm;
        @SerializedName("pickup_otp") public String pickupOtp;
        @SerializedName("delivery_otp") public String deliveryOtp;
        @SerializedName("medicines_summary") public String medicinesSummary;
        @SerializedName("assigned_time") public String assignedTime;
        @SerializedName("picked_up_time") public String pickedUpTime;
        @SerializedName("delivered_time") public String deliveredTime;
        @SerializedName("proof_photo_uri") public String proofPhotoUri;
    }

    public static class ReviewDto {
        public String id;
        @SerializedName("user_id") public String userId;
        @SerializedName("target_id") public String targetId;
        @SerializedName("author_name") public String authorName;
        public Double rating;
        public String comment;
        @SerializedName("created_at_label") public String createdAtLabel;
        @SerializedName("pharmacy_reply") public String pharmacyReply;
    }

    public static class TicketDto {
        public String id;
        @SerializedName("user_id") public String userId;
        @SerializedName("order_id") public String orderId;
        @SerializedName("customer_name") public String customerName;
        public String subject;
        public String status;
        public String priority;
        @SerializedName("created_at") public String createdAt;
    }

    public static class RiderApplicantDto {
        public String id;
        @SerializedName("user_id") public String userId;
        public String name;
        public String phone;
        public String vehicle;
        @SerializedName("plate_no") public String plateNo;
        public String zone;
        public String status;
        public Double rating;
        @SerializedName("completed_trips") public Integer completedTrips;
    }

    public static class AuditEventDto {
        public String id;
        @SerializedName("user_id") public String userId;
        @SerializedName("event_type") public String eventType;
        @SerializedName("actor_role") public String actorRole;
        @SerializedName("actor_name") public String actorName;
        public String detail;
        @SerializedName("created_at") public String createdAt;
    }

    public static class PlatformSettingsDto {
        public Integer id;
        @SerializedName("commission_pct") public Integer commissionPct;
        @SerializedName("express_delivery_fee") public Double expressDeliveryFee;
        @SerializedName("cold_chain_surcharge") public Double coldChainSurcharge;
        @SerializedName("cold_chain_routing") public Boolean coldChainRouting;
        @SerializedName("ai_ocr_simulation_enabled") public Boolean aiOcrSimulationEnabled;
        @SerializedName("cod_enabled") public Boolean codEnabled;
        @SerializedName("maintenance_mode") public Boolean maintenanceMode;
        @SerializedName("ocr_model") public String ocrModel;
    }

    public static class CheckoutMultiVendorResponse {
        @SerializedName("checkout_group_id") public String checkoutGroupId;
        @SerializedName("order_ids") public List<String> orderIds;
    }

    public static class CategoryDto {
        public String id;
        public String name;
        @SerializedName("sort_order") public Integer sortOrder;
    }

    public static class InventoryRowDto {
        @SerializedName("medicine_id") public String medicineId;
        @SerializedName("pharmacy_id") public String pharmacyId;
        @SerializedName("unit_price") public Double unitPrice;
        @SerializedName("stock_qty") public Integer stockQty;
        @SerializedName("in_stock") public Boolean inStock;
        @SerializedName("batch_no") public String batchNo;
        @SerializedName("expiry_date") public String expiryDate;
        public MedicineDto medicine;
    }

    public static class CartDto {
        public String id;
        @SerializedName("user_id") public String userId;
        @SerializedName("coupon_code") public String couponCode;
    }

    public static class CartItemDto {
        public String id;
        @SerializedName("cart_id") public String cartId;
        @SerializedName("medicine_id") public String medicineId;
        @SerializedName("pharmacy_id") public String pharmacyId;
        @SerializedName("pack_label") public String packLabel;
        @SerializedName("unit_price") public Double unitPrice;
        public Integer quantity;
        @SerializedName("saved_for_later") public Boolean savedForLater;
        public MedicineDto medicine;
    }

    public static class SignedUrlRequest {
        public final int expiresIn;
        public SignedUrlRequest(int expiresIn) { this.expiresIn = expiresIn; }
    }

    public static class SignedUrlResponse {
        @SerializedName("signedURL") public String signedUrl;
    }

    public static class PaymentDto {
        public String id;
        @SerializedName("checkout_group_id") public String checkoutGroupId;
        @SerializedName("order_id") public String orderId;
        @SerializedName("user_id") public String userId;
        public String provider;
        public Double amount;
        public String currency;
        @SerializedName("idempotency_key") public String idempotencyKey;
        public String status;
        @SerializedName("provider_reference") public String providerReference;
    }

    public static class RiderLocationDto {
        @SerializedName("rider_id") public String riderId;
        @SerializedName("user_id") public String userId;
        @SerializedName("delivery_id") public String deliveryId;
        public Double latitude;
        public Double longitude;
    }

    public static class DeviceTokenDto {
        @SerializedName("user_id") public String userId;
        @SerializedName("fcm_token") public String fcmToken;
        public String platform;
    }

    public static class ProfileDto {
        public String id;
        @SerializedName("auth_user_id") public String authUserId;
        @SerializedName("full_name") public String fullName;
        @SerializedName("phone_e164") public String phoneE164;
        @SerializedName("phone_verified") public Boolean phoneVerified;
        @SerializedName("default_area") public String defaultArea;
    }

    public static class UserRoleRowDto {
        public String id;
        @SerializedName("user_id") public String userId;
        public String role;
        public String status;
        @SerializedName("scoped_entity_id") public String scopedEntityId;
    }

    public static class NotificationDto {
        public String id;
        @SerializedName("user_id") public String userId;
        public String portal;
        public String title;
        public String body;
        @SerializedName("is_read") public Boolean isRead;
        @SerializedName("created_at") public String createdAt;
    }

    public static class VerificationDocDto {
        public String id;
        @SerializedName("applicant_user_id") public String applicantUserId;
        @SerializedName("portal_type") public String portalType;
        @SerializedName("entity_id") public String entityId;
        @SerializedName("doc_type") public String docType;
        @SerializedName("bucket_id") public String bucketId;
        @SerializedName("storage_path") public String storagePath;
        @SerializedName("mime_type") public String mimeType;
        @SerializedName("verification_status") public String verificationStatus;
        @SerializedName("created_at") public String createdAt;
    }
}
