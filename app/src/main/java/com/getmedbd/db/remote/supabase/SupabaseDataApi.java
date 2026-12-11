package com.getmedbd.db.remote.supabase;

import com.getmedbd.db.remote.supabase.SupabaseDataModels.AddressDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.AuditEventDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.CheckoutMultiVendorResponse;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.DeliveryDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.DeviceTokenDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.MedicineDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.NotificationDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.OrderDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PaymentDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PharmacyDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PlatformSettingsDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PrescriptionDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.ProfileDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.ReviewDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.RiderApplicantDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.RiderLocationDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.SignedUrlRequest;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.SignedUrlResponse;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.TicketDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.VerificationDocDto;
import java.util.List;
import java.util.Map;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

/**
 * Retrofit PostgREST interface for live Supabase reads and writes across all five GetMediBD portals.
 */
public interface SupabaseDataApi {

    String PREFER_UPSERT = "resolution=merge-duplicates,return=minimal";
    String PREFER_MINIMAL = "return=minimal";

    // --- Public Catalog & Platform Rules (optional bearer lets Admins/Owners see pending rows) ---
    @GET("rest/v1/pharmacies")
    Call<List<PharmacyDto>> getPharmacies(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @PATCH("rest/v1/pharmacies")
    Call<Void> patchPharmacy(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/medicines")
    Call<List<MedicineDto>> getMedicines(@Query("select") String select, @Query("order") String order);

    @GET("rest/v1/medicines")
    Call<List<MedicineDto>> getMedicinesByCategory(
            @Query("select") String select,
            @Query("category") String categoryFilter,
            @Query("order") String order
    );

    @GET("rest/v1/medicines")
    Call<List<MedicineDto>> searchMedicines(
            @Query("select") String select,
            @Query("or") String orFilter,
            @Query("order") String order
    );

    @GET("rest/v1/medicine_categories")
    Call<List<com.getmedbd.db.remote.supabase.SupabaseDataModels.CategoryDto>> getCategories(
            @Query("select") String select,
            @Query("order") String order
    );

    @GET("rest/v1/pharmacies")
    Call<List<PharmacyDto>> getVerifiedPharmacies(
            @Query("select") String select,
            @Query("verified") String verifiedFilter,
            @Query("order") String order
    );

    @GET("rest/v1/pharmacy_inventory")
    Call<List<com.getmedbd.db.remote.supabase.SupabaseDataModels.InventoryRowDto>> getInventory(
            @Query("select") String select,
            @Query("pharmacy_id") String pharmacyFilter,
            @Query("in_stock") String inStockFilter,
            @Query("order") String order
    );

    // --- Customer Cart ---
    @GET("rest/v1/carts")
    Call<List<com.getmedbd.db.remote.supabase.SupabaseDataModels.CartDto>> getCarts(
            @Header("Authorization") String bearer,
            @Query("user_id") String userFilter,
            @Query("select") String select
    );

    @POST("rest/v1/carts")
    Call<Void> insertCart(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    @GET("rest/v1/cart_items")
    Call<List<com.getmedbd.db.remote.supabase.SupabaseDataModels.CartItemDto>> getCartItems(
            @Header("Authorization") String bearer,
            @Query("cart_id") String cartFilter,
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/cart_items")
    Call<Void> insertCartItem(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("on_conflict") String onConflict,
            @Body Map<String, Object> body
    );

    @PATCH("rest/v1/cart_items")
    Call<Void> patchCartItem(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> body
    );

    @DELETE("rest/v1/cart_items")
    Call<Void> deleteCartItem(
            @Header("Authorization") String bearer,
            @Query("id") String idFilter
    );

    @DELETE("rest/v1/cart_items")
    Call<Void> clearCartItems(
            @Header("Authorization") String bearer,
            @Query("cart_id") String cartFilter
    );

    @POST("rest/v1/medicines")
    Call<Void> upsertMedicine(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body MedicineDto body
    );

    @PATCH("rest/v1/medicines")
    Call<Void> patchMedicine(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/platform_settings")
    Call<List<PlatformSettingsDto>> getPlatformSettings(@Query("select") String select, @Query("limit") int limit);

    @PATCH("rest/v1/platform_settings")
    Call<Void> patchPlatformSettings(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/reviews")
    Call<List<ReviewDto>> getReviews(@Query("select") String select, @Query("order") String order);

    @POST("rest/v1/reviews")
    Call<Void> insertReview(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body ReviewDto body
    );

    // --- Authenticated Customer, Pharmacy, Rider & Admin Tables ---
    @GET("rest/v1/customer_addresses")
    Call<List<AddressDto>> getAddresses(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/customer_addresses")
    Call<Void> upsertAddress(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body AddressDto body
    );

    @PATCH("rest/v1/customer_addresses")
    Call<Void> patchAddress(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/orders")
    Call<List<OrderDto>> getOrders(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/orders")
    Call<Void> upsertOrder(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body OrderDto body
    );

    @PATCH("rest/v1/orders")
    Call<Void> patchOrder(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/prescriptions")
    Call<List<PrescriptionDto>> getPrescriptions(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/prescriptions")
    Call<Void> upsertPrescription(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body PrescriptionDto body
    );

    @PATCH("rest/v1/prescriptions")
    Call<Void> patchPrescription(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/deliveries")
    Call<List<DeliveryDto>> getDeliveries(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/deliveries")
    Call<Void> upsertDelivery(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body DeliveryDto body
    );

    @PATCH("rest/v1/deliveries")
    Call<Void> patchDelivery(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/support_tickets")
    Call<List<TicketDto>> getTickets(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @POST("rest/v1/support_tickets")
    Call<Void> insertTicket(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body TicketDto body
    );

    @PATCH("rest/v1/support_tickets")
    Call<Void> patchTicket(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/rider_applicants")
    Call<List<RiderApplicantDto>> getRiderApplicants(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @PATCH("rest/v1/rider_applicants")
    Call<Void> patchRiderApplicant(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @PATCH("rest/v1/riders")
    Call<Void> patchRider(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Body Map<String, Object> fields
    );

    @GET("rest/v1/auth_audit_events")
    Call<List<AuditEventDto>> getAuditEvents(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order,
            @Query("limit") int limit
    );

    @POST("rest/v1/auth_audit_events")
    Call<Void> insertAuditEvent(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    // --- Production Atomic RPCs ---
    @POST("rest/v1/rpc/checkout_cart_multi_vendor")
    Call<CheckoutMultiVendorResponse> checkoutCartMultiVendor(
            @Header("Authorization") String bearer,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/rpc/claim_delivery_atomic")
    Call<DeliveryDto> claimDeliveryAtomic(
            @Header("Authorization") String bearer,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/rpc/complete_delivery_atomic")
    Call<Boolean> completeDeliveryAtomic(
            @Header("Authorization") String bearer,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/rpc/adjust_pharmacy_stock_atomic")
    Call<Integer> adjustPharmacyStockAtomic(
            @Header("Authorization") String bearer,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/rpc/review_partner_kyc")
    Call<Void> reviewPartnerKyc(
            @Header("Authorization") String bearer,
            @Body Map<String, Object> body
    );

    // --- KYC Applications, Storage, Payments, GPS & Notifications ---
    @POST("rest/v1/pharmacies")
    Call<Void> upsertPharmacy(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/rider_applicants")
    Call<Void> upsertRiderApplicant(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body RiderApplicantDto body
    );

    @POST("rest/v1/verification_documents")
    Call<Void> insertVerificationDocument(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    @GET("rest/v1/verification_documents")
    Call<List<VerificationDocDto>> getVerificationDocuments(
            @Header("Authorization") String bearer,
            @Query("entity_id") String entityIdFilter,
            @Query("select") String select
    );

    @GET("rest/v1/profiles")
    Call<List<ProfileDto>> getProfiles(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @GET("rest/v1/user_roles")
    Call<List<com.getmedbd.db.remote.supabase.SupabaseDataModels.UserRoleRowDto>> getUserRoles(
            @Header("Authorization") String bearer,
            @Query("select") String select
    );

    @PATCH("rest/v1/profiles")
    Call<Void> patchProfile(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("auth_user_id") String authUserIdFilter,
            @Body Map<String, Object> body
    );

    @GET("rest/v1/notifications")
    Call<List<NotificationDto>> getNotifications(
            @Header("Authorization") String bearer,
            @Query("select") String select,
            @Query("order") String order
    );

    @PATCH("rest/v1/notifications")
    Call<Void> patchNotification(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("id") String idFilter,
            @Query("user_id") String userIdFilter,
            @Body Map<String, Object> body
    );

    @DELETE("rest/v1/reviews")
    Call<Void> deleteReview(
            @Header("Authorization") String bearer,
            @Query("id") String idFilter
    );

    @PATCH("rest/v1/account_status")
    Call<Void> patchAccountStatus(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Query("user_id") String userIdFilter,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/approval_requests")
    Call<Void> insertApprovalRequest(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/prescription_attachments")
    Call<Void> insertPrescriptionAttachment(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body Map<String, Object> body
    );

    @POST("rest/v1/payments")
    Call<List<PaymentDto>> insertPayment(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body PaymentDto body
    );

    @GET("rest/v1/payments")
    Call<List<PaymentDto>> getPaymentById(
            @Header("Authorization") String bearer,
            @Query("id") String idFilter,
            @Query("select") String select
    );

    @POST("rest/v1/rider_locations")
    Call<Void> upsertRiderLocation(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body RiderLocationDto body
    );

    @POST("rest/v1/device_tokens")
    Call<Void> upsertDeviceToken(
            @Header("Authorization") String bearer,
            @Header("Prefer") String prefer,
            @Body DeviceTokenDto body
    );

    @POST("storage/v1/object/{bucket}/{path}")
    Call<ResponseBody> uploadStorageObject(
            @Header("Authorization") String bearer,
            @Header("Content-Type") String contentType,
            @Header("x-upsert") String upsert,
            @Path("bucket") String bucket,
            @Path(value = "path", encoded = true) String objectPath,
            @Body RequestBody fileBody
    );

    @POST("storage/v1/object/sign/{bucket}/{path}")
    Call<SignedUrlResponse> signStorageObject(
            @Header("Authorization") String bearer,
            @Path("bucket") String bucket,
            @Path(value = "path", encoded = true) String objectPath,
            @Body SignedUrlRequest body
    );
}
