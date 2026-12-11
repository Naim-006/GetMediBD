package com.getmedbd.db.remote.supabase;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.auth.supabase.SupabaseAccessService;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Delivery;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.models.User;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.AddressDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.AuditEventDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.DeliveryDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.MedicineDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.NotificationDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.OrderDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PharmacyDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PlatformSettingsDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PrescriptionDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.ProfileDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.ReviewDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.RiderApplicantDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.TicketDto;
import com.getmedbd.portals.rider.data.RiderRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import retrofit2.Call;
import retrofit2.Response;

/**
 * Live PostgREST synchronizer connecting GetMediBD repositories with Supabase PostgreSQL.
 * Safe in offline mode and JVM unit tests (no-ops cleanly if Android Context or config is absent).
 */
public final class SupabaseLiveSync {

    private static final String TAG = "SupabaseLiveSync";
    private static final long MIN_SYNC_INTERVAL_MS = 2500L;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static volatile long lastSyncEpochMs = 0L;
    private static volatile boolean syncInFlight = false;

    private SupabaseLiveSync() {}

    public static void syncAllAsync(@Nullable Context context, boolean force) {
        if (context == null || !SupabaseAccessService.isConfigured()) return;
        long now = System.currentTimeMillis();
        if (!force && (syncInFlight || (now - lastSyncEpochMs) < MIN_SYNC_INTERVAL_MS)) {
            return;
        }
        final Context appCtx = context.getApplicationContext();
        syncInFlight = true;
        EXECUTOR.execute(() -> {
            try {
                performFullSync(appCtx);
                lastSyncEpochMs = System.currentTimeMillis();
            } catch (Exception e) {
                Log.w(TAG, "Live sync failed cleanly: " + e.getMessage());
            } finally {
                syncInFlight = false;
            }
        });
    }

    private static void performFullSync(@NonNull Context appCtx) {
        SupabaseDataApi api = SupabaseAccessService.getInstance().dataApi();

        AuthSessionManager authMgr = AuthSessionManager.getInstance(appCtx);
        String accessToken = authMgr.getValidAccessTokenSync(true);
        CurrentSession session = authMgr.getOnboardingOrActiveSession();
        String bearer = (accessToken != null && !accessToken.isEmpty()) ? SupabaseAccessService.bearer(accessToken) : null;

        // 1) Catalog & governance rules (passes bearer when authenticated so Admins/Owners see pending pharmacies)
        List<PharmacyDto> phDtos = safeBody(api.getPharmacies(bearer, "*", "id.asc"));
        List<MedicineDto> medDtos = safeBody(api.getMedicines("*", "id.asc"));
        List<ReviewDto> revDtos = safeBody(api.getReviews("*", "created_at.desc"));
        List<PlatformSettingsDto> psDtos = safeBody(api.getPlatformSettings(
                "id,commission_pct,express_delivery_fee,cold_chain_surcharge,cold_chain_routing,"
                        + "ai_ocr_simulation_enabled,cod_enabled,maintenance_mode,ocr_model", 1));

        // 2) Authenticated user/role-scoped operational tables
        List<AddressDto> addrDtos = null;
        List<OrderDto> orderDtos = null;
        List<PrescriptionDto> rxDtos = null;
        List<DeliveryDto> delDtos = null;
        List<TicketDto> ticketDtos = null;
        List<RiderApplicantDto> riderDtos = null;
        List<AuditEventDto> auditDtos = null;
        List<ProfileDto> profileDtos = null;
        List<NotificationDto> notifDtos = null;
        List<SupabaseDataModels.UserRoleRowDto> roleDtos = null;

        if (bearer != null) {
            addrDtos = safeBody(api.getAddresses(bearer, "*", "created_at.desc"));
            orderDtos = safeBody(api.getOrders(bearer, "*", "created_at.desc"));
            rxDtos = safeBody(api.getPrescriptions(bearer, "*", "created_at.desc"));
            delDtos = safeBody(api.getDeliveries(bearer, "*", "created_at.desc"));
            ticketDtos = safeBody(api.getTickets(bearer, "*", "created_at.desc"));
            riderDtos = safeBody(api.getRiderApplicants(bearer, "*", "created_at.desc"));
            auditDtos = safeBody(api.getAuditEvents(bearer, "*", "created_at.desc", 50));
            profileDtos = safeBody(api.getProfiles(bearer, "*", "created_at.desc"));
            notifDtos = safeBody(api.getNotifications(bearer, "*", "created_at.desc"));
            roleDtos = safeBody(api.getUserRoles(bearer, "*"));
        }

        final List<Pharmacy> verifiedPh = phDtos != null ? new ArrayList<>() : null;
        final List<Pharmacy> pendingPh = phDtos != null ? new ArrayList<>() : null;
        if (phDtos != null) {
            for (PharmacyDto dto : phDtos) {
                Pharmacy ph = toPharmacy(dto);
                String st = dto.status != null ? dto.status : (ph.isVerified() ? "Verified" : "Pending Review");
                if ("Pending Review".equalsIgnoreCase(st) || "Action Required".equalsIgnoreCase(st)) {
                    pendingPh.add(ph);
                } else if (!"Rejected".equalsIgnoreCase(st)) {
                    verifiedPh.add(ph);
                }
            }
        }

        final List<Medicine> meds = medDtos != null ? mapMedicines(medDtos) : null;
        final List<DemoModels.ReviewItem> reviews = revDtos != null ? mapReviews(revDtos) : null;
        final DemoModels.PlatformSettings settings = (psDtos != null && !psDtos.isEmpty()) ? toSettings(psDtos.get(0)) : null;
        final List<DemoModels.DeliveryAddress> addresses = addrDtos != null ? mapAddresses(addrDtos) : null;
        final List<Order> orders = orderDtos != null ? mapOrders(orderDtos) : null;
        final List<DemoModels.DemoPrescription> prescriptions = rxDtos != null ? mapPrescriptions(rxDtos) : null;
        final List<DemoModels.DisputeTicket> tickets = ticketDtos != null ? mapTickets(ticketDtos) : null;
        final List<DemoModels.RiderApplicant> riders = riderDtos != null ? mapRiders(riderDtos) : null;
        final List<DemoModels.AuditEvent> audits = auditDtos != null ? mapAudits(auditDtos) : null;
        final List<User> customers = profileDtos != null ? mapCustomers(profileDtos) : null;
        final List<DemoModels.NotificationItem> notifications = notifDtos != null ? mapNotifications(notifDtos) : null;
        final List<DemoModels.AdminAccount> remoteAdmins = (roleDtos != null && profileDtos != null)
                ? mapAdmins(roleDtos, profileDtos) : null;
        final List<Delivery> deliveries = delDtos != null ? mapDeliveries(delDtos) : null;
        final String currentRiderId = session != null ? session.getScopedEntityId() : null;

        new Handler(Looper.getMainLooper()).post(() -> {
            DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
            repo.applyRemoteSnapshot(
                    verifiedPh,
                    pendingPh,
                    meds,
                    reviews,
                    settings,
                    addresses,
                    orders,
                    prescriptions,
                    tickets,
                    riders,
                    audits,
                    customers,
                    notifications
            );
            if (remoteAdmins != null) {
                repo.getAdmins().clear();
                repo.getAdmins().addAll(remoteAdmins);
                repo.notifyExternalChange();
            }
            if (deliveries != null) {
                RiderRepository.getInstance().applyRemoteDeliveries(deliveries, currentRiderId);
                repo.notifyExternalChange();
            }
        });
    }

    // --- Fire-and-forget Authenticated Mutations ---

    public static void persistOrder(@Nullable Context context, @NonNull Order order) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        OrderDto dto = toOrderDto(order, auth.userId);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .upsertOrder(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)));
    }

    public static void patchOrderStatus(@Nullable Context context, @NonNull String orderId, @NonNull String status, @Nullable String riderName) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        if (riderName != null) body.put("rider_name", riderName);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchOrder(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + orderId, body)));
    }

    public static void persistAddress(@Nullable Context context, @NonNull DemoModels.DeliveryAddress addr) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        AddressDto dto = new AddressDto();
        dto.id = addr.id;
        dto.userId = auth.userId;
        dto.label = addr.label;
        dto.area = addr.area;
        dto.fullAddress = addr.fullAddress;
        dto.phone = addr.phone;
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .upsertAddress(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)));
    }

    public static void persistMedicine(@Nullable Context context, @NonNull Medicine med) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        MedicineDto dto = toMedicineDto(med);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .upsertMedicine(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)));
    }

    public static void patchMedicineStock(@Nullable Context context, @NonNull String medId, int stock) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("stock", stock);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchMedicine(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + medId, body)));
    }

    public static void persistPrescription(@Nullable Context context, @NonNull DemoModels.DemoPrescription rx) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        PrescriptionDto dto = new PrescriptionDto();
        dto.id = rx.id;
        dto.userId = auth.userId;
        dto.orderId = rx.orderId;
        dto.customerName = rx.customerName;
        dto.area = rx.area;
        dto.pharmacyId = rx.pharmacyId;
        dto.pharmacyName = rx.pharmacyName;
        dto.doctorName = rx.doctorName;
        dto.bmdcReg = rx.bmdcReg;
        dto.hospital = rx.hospital;
        dto.urgency = rx.urgency;
        dto.ocrConfidence = rx.ocrConfidence;
        dto.status = rx.status;
        dto.submittedAt = rx.submittedAt;
        dto.clinicalNotes = rx.clinicalNotes != null ? rx.clinicalNotes : "";
        dto.lines = rx.lines;
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .upsertPrescription(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)));
    }

    public static void patchPrescription(@Nullable Context context, @NonNull String rxId, @NonNull String status, @NonNull String notes) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        body.put("clinical_notes", notes);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchPrescription(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + rxId, body)));
    }

    public static void patchPharmacy(@Nullable Context context, @NonNull String pharmacyId, boolean verified, boolean open, @NonNull String status) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("verified", verified);
        body.put("is_open", open);
        body.put("status", status);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchPharmacy(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + pharmacyId, body)));
    }

    public static void patchRiderStatus(@Nullable Context context, @NonNull String riderId, @NonNull String status) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        EXECUTOR.execute(() -> {
            SupabaseDataApi api = SupabaseAccessService.getInstance().dataApi();
            execVoid(api.patchRiderApplicant(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + riderId, body));
            execVoid(api.patchRider(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + riderId, body));
        });
    }

    public static void patchTicketStatus(@Nullable Context context, @NonNull String ticketId, @NonNull String status) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("status", status);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchTicket(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + ticketId, body)));
    }

    public static void insertTicketLive(
            @Nullable Context context,
            @NonNull DemoModels.DisputeTicket t,
            @Nullable com.getmedbd.core.contracts.ServiceResult.Listener<Boolean> listener
    ) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) {
            postBool(listener, com.getmedbd.core.contracts.ServiceResult.error("Sign in with a verified account to submit a ticket."));
            return;
        }
        TicketDto dto = new TicketDto();
        dto.id = t.id;
        dto.userId = auth.userId;
        dto.orderId = t.orderId != null ? t.orderId : "";
        dto.customerName = t.customerName != null ? t.customerName : "Customer";
        dto.subject = t.issue != null ? t.issue : "Support inquiry";
        dto.status = t.status != null ? t.status : "Open";
        dto.priority = t.severity != null ? t.severity : "Normal";
        EXECUTOR.execute(() -> {
            try {
                Response<Void> resp = SupabaseAccessService.getInstance().dataApi()
                        .insertTicket(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, dto)
                        .execute();
                if (!resp.isSuccessful()) {
                    postBool(listener, com.getmedbd.core.contracts.ServiceResult.error("Ticket submit failed (HTTP " + resp.code() + ")"));
                    return;
                }
                if (context != null) syncAllAsync(context, true);
                postBool(listener, com.getmedbd.core.contracts.ServiceResult.success(true));
            } catch (Exception e) {
                postBool(listener, com.getmedbd.core.contracts.ServiceResult.error(e.getMessage() != null ? e.getMessage() : "Network error"));
            }
        });
    }

    public static void markNotificationRead(@Nullable Context context, @Nullable String notificationId) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("is_read", true);
        String idFilter = notificationId != null && !notificationId.isEmpty()
                ? "eq." + notificationId
                : "neq.00000000-0000-0000-0000-000000000000";
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchNotification(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, idFilter, "eq." + auth.userId, body)));
    }

    public static void patchCustomerProfileLive(
            @Nullable Context context,
            @NonNull String fullName,
            @Nullable String phoneE164,
            @Nullable String defaultArea,
            @Nullable com.getmedbd.core.contracts.ServiceResult.Listener<Boolean> listener
    ) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) {
            postBool(listener, com.getmedbd.core.contracts.ServiceResult.error("Sign in to save profile changes."));
            return;
        }
        Map<String, Object> body = new HashMap<>();
        body.put("full_name", fullName);
        if (phoneE164 != null && !phoneE164.trim().isEmpty()) {
            body.put("phone_e164", phoneE164.trim());
        }
        if (defaultArea != null && !defaultArea.trim().isEmpty()) {
            body.put("default_area", defaultArea.trim());
        }
        EXECUTOR.execute(() -> {
            try {
                Response<Void> resp = SupabaseAccessService.getInstance().dataApi()
                        .patchProfile(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + auth.userId, body)
                        .execute();
                if (!resp.isSuccessful()) {
                    postBool(listener, com.getmedbd.core.contracts.ServiceResult.error("Profile update failed (HTTP " + resp.code() + ")"));
                    return;
                }
                if (context != null) syncAllAsync(context, true);
                postBool(listener, com.getmedbd.core.contracts.ServiceResult.success(true));
            } catch (Exception e) {
                postBool(listener, com.getmedbd.core.contracts.ServiceResult.error(e.getMessage() != null ? e.getMessage() : "Network error"));
            }
        });
    }

    public static void insertReviewLive(
            @Nullable Context context,
            @NonNull DemoModels.ReviewItem r,
            @Nullable com.getmedbd.core.contracts.ServiceResult.Listener<Boolean> listener
    ) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) {
            postBool(listener, com.getmedbd.core.contracts.ServiceResult.error("Sign in to publish a review."));
            return;
        }
        ReviewDto dto = new ReviewDto();
        dto.id = r.id;
        dto.userId = auth.userId;
        dto.targetId = r.targetId;
        dto.authorName = r.author;
        dto.rating = r.rating;
        dto.comment = r.comment;
        dto.createdAtLabel = r.date;
        dto.pharmacyReply = r.pharmacyReply != null ? r.pharmacyReply : "";
        EXECUTOR.execute(() -> {
            try {
                Response<Void> resp = SupabaseAccessService.getInstance().dataApi()
                        .insertReview(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, dto)
                        .execute();
                if (!resp.isSuccessful()) {
                    postBool(listener, com.getmedbd.core.contracts.ServiceResult.error("Review failed (HTTP " + resp.code() + ")"));
                    return;
                }
                if (context != null) syncAllAsync(context, true);
                postBool(listener, com.getmedbd.core.contracts.ServiceResult.success(true));
            } catch (Exception e) {
                postBool(listener, com.getmedbd.core.contracts.ServiceResult.error(e.getMessage() != null ? e.getMessage() : "Network error"));
            }
        });
    }

    private static void postBool(
            @Nullable com.getmedbd.core.contracts.ServiceResult.Listener<Boolean> listener,
            @NonNull com.getmedbd.core.contracts.ServiceResult<Boolean> result
    ) {
        if (listener == null) return;
        try {
            Looper main = Looper.getMainLooper();
            if (main != null) {
                new Handler(main).post(() -> listener.onResult(result));
                return;
            }
        } catch (RuntimeException ignored) {
        }
        listener.onResult(result);
    }

    public static void upsertDelivery(@Nullable Context context, @NonNull Delivery d, @NonNull String pharmacyId) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        DeliveryDto dto = new DeliveryDto();
        dto.id = d.getId();
        dto.orderId = d.getOrderId();
        dto.pharmacyId = pharmacyId;
        dto.pharmacyName = d.getPharmacyName();
        dto.pharmacyAddress = d.getPharmacyAddress() != null ? d.getPharmacyAddress() : "";
        dto.pharmacyPhone = d.getPharmacyPhone() != null ? d.getPharmacyPhone() : "";
        dto.customerName = d.getCustomerName();
        dto.customerPhone = d.getCustomerPhone() != null ? d.getCustomerPhone() : "";
        dto.deliveryAddress = d.getCustomerAddress();
        dto.riderId = d.getRiderId();
        dto.status = d.getStatus();
        dto.deliveryFee = d.getDeliveryFee();
        dto.codAmount = d.getCodAmount();
        dto.isCod = d.isCod();
        dto.distanceKm = d.getDistanceKm();
        dto.pickupOtp = d.getPickupOtp() != null ? d.getPickupOtp() : "3812";
        dto.deliveryOtp = d.getDeliveryOtp() != null ? d.getDeliveryOtp() : "4829";
        dto.medicinesSummary = d.getMedicinesSummary() != null ? d.getMedicinesSummary() : "";
        dto.assignedTime = d.getAssignedTime();
        dto.pickedUpTime = d.getPickedUpTime();
        dto.deliveredTime = d.getDeliveredTime();
        dto.proofPhotoUri = d.getProofPhotoUri();
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .upsertDelivery(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)));
    }

    public static void patchDeliveryState(@Nullable Context context, @NonNull Delivery d) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("status", d.getStatus());
        if (d.getRiderId() != null) body.put("rider_id", d.getRiderId());
        if (d.getAssignedTime() != null) body.put("assigned_time", d.getAssignedTime());
        if (d.getPickedUpTime() != null) body.put("picked_up_time", d.getPickedUpTime());
        if (d.getDeliveredTime() != null) body.put("delivered_time", d.getDeliveredTime());
        if (d.getProofPhotoUri() != null) body.put("proof_photo_uri", d.getProofPhotoUri());
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchDelivery(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + d.getId(), body)));
    }

    public static void insertReview(@Nullable Context context, @NonNull DemoModels.ReviewItem r) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        ReviewDto dto = new ReviewDto();
        dto.id = r.id;
        dto.userId = auth.userId;
        dto.targetId = r.targetId;
        dto.authorName = r.author;
        dto.rating = r.rating;
        dto.comment = r.comment;
        dto.createdAtLabel = r.date;
        dto.pharmacyReply = r.pharmacyReply != null ? r.pharmacyReply : "";
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .insertReview(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, dto)));
    }

    public static void patchPlatformSettings(@Nullable Context context, @NonNull DemoModels.PlatformSettings ps) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("commission_pct", ps.commissionPct);
        body.put("express_delivery_fee", ps.expressDeliveryFee);
        body.put("cold_chain_surcharge", ps.coldChainSurcharge);
        body.put("cold_chain_routing", ps.coldChainRouting);
        body.put("ai_ocr_simulation_enabled", ps.aiOcrSimulationEnabled);
        body.put("cod_enabled", ps.codEnabled);
        body.put("maintenance_mode", ps.maintenanceMode);
        body.put("ocr_model", ps.ocrModel != null && !ps.ocrModel.trim().isEmpty() ? ps.ocrModel.trim() : "gemini-3.5-flash-lite");
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .patchPlatformSettings(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq.1", body)));
    }

    public static void insertAuditEvent(@Nullable Context context, @NonNull String portal, @NonNull String actor, @NonNull String action) {
        AuthPair auth = resolveAuth(context);
        if (auth == null) return;
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", auth.userId);
        body.put("event_type", "portal_action");
        body.put("actor_role", portal);
        body.put("actor_name", actor);
        body.put("detail", action);
        EXECUTOR.execute(() -> execVoid(SupabaseAccessService.getInstance().dataApi()
                .insertAuditEvent(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, body)));
    }

    // --- Internal Helpers & DTO Converters ---

    private static final class AuthPair {
        final String userId;
        final String bearer;
        AuthPair(String userId, String bearer) {
            this.userId = userId;
            this.bearer = bearer;
        }
    }

    @Nullable
    private static AuthPair resolveAuth(@Nullable Context context) {
        if (context == null || !SupabaseAccessService.isConfigured()) return null;
        AuthSessionManager auth = AuthSessionManager.getInstance(context.getApplicationContext());
        String token = auth.getValidAccessTokenSync();
        CurrentSession s = auth.getSession();
        if (s == null || s.isGuest() || token == null || token.isEmpty()) {
            return null;
        }
        return new AuthPair(s.getUserId(), SupabaseAccessService.bearer(token));
    }

    @Nullable
    private static <T> T safeBody(@NonNull Call<T> call) {
        try {
            Response<T> resp = call.execute();
            if (resp.isSuccessful()) return resp.body();
        } catch (Exception e) {
            Log.w(TAG, "GET skipped: " + e.getMessage());
        }
        return null;
    }

    private static void execVoid(@NonNull Call<Void> call) {
        try {
            Response<Void> resp = call.execute();
            if (!resp.isSuccessful()) {
                Log.w(TAG, "Write HTTP " + resp.code() + " (" + resp.message() + ")");
            }
        } catch (Exception e) {
            Log.w(TAG, "Write failed: " + e.getMessage());
        }
    }

    private static Pharmacy toPharmacy(PharmacyDto d) {
        Pharmacy p = new Pharmacy();
        p.setId(d.id);
        p.setName(d.name != null ? d.name : "");
        p.setBranch(d.branch != null ? d.branch : "");
        p.setAddress(d.address != null ? d.address : "");
        p.setDgdaLicense(d.dgdaLicense != null ? d.dgdaLicense : "");
        p.setPharmacistReg(d.pharmacistReg != null ? d.pharmacistReg : "");
        p.setRating(d.rating != null ? d.rating : 4.8);
        p.setReviewCount(d.reviewCount != null ? d.reviewCount : 0);
        p.setEta(d.eta != null ? d.eta : "25 min");
        p.setEtaMinutes(d.etaMinutes != null ? d.etaMinutes : 25);
        p.setDistance(d.distance != null ? d.distance : "1.5 km");
        p.setDeliveryFee(d.deliveryFee != null ? d.deliveryFee : 40.0);
        p.setOperatingHours(d.operatingHours != null ? d.operatingHours : "Open 24 Hours");
        p.setVerified(Boolean.TRUE.equals(d.verified));
        p.setOpen(Boolean.TRUE.equals(d.isOpen));
        p.setColdChainCapable(Boolean.TRUE.equals(d.coldChainCapable));
        return p;
    }

    private static List<Medicine> mapMedicines(List<MedicineDto> list) {
        List<Medicine> out = new ArrayList<>();
        for (MedicineDto d : list) {
            Medicine m = new Medicine();
            m.setId(d.id);
            m.setName(d.name != null ? d.name : "");
            m.setStrength(d.strength != null ? d.strength : "");
            m.setGenericName(d.genericName != null ? d.genericName : "");
            m.setBrand(d.brand != null ? d.brand : "");
            m.setCategory(d.category != null ? d.category : "Daily Relief");
            m.setDosageForm(d.dosageForm != null ? d.dosageForm : "");
            m.setRxRequired(Boolean.TRUE.equals(d.rxRequired));
            m.setColdChain(Boolean.TRUE.equals(d.coldChain));
            m.setRating(d.rating != null ? d.rating : 4.8);
            m.setReviewCount(d.reviewCount != null ? d.reviewCount : 0);
            m.setModelType(d.modelType != null ? d.modelType : "vial");
            m.setLabelTheme(d.labelTheme != null ? d.labelTheme : "emerald");
            m.setBadge(d.badge != null ? d.badge : "");
            m.setBatchNo(d.batchNo != null ? d.batchNo : "");
            m.setExpiry(d.expiry != null ? d.expiry : "");
            m.setStock(d.stock != null ? d.stock : 0);
            m.setFeatured(Boolean.TRUE.equals(d.featured));
            m.setPrice(d.basePrice != null ? d.basePrice : 100.0);
            m.setDescription(d.description != null ? d.description : "");
            m.setUsageSafetyNote(d.usageSafetyNote != null ? d.usageSafetyNote : "");
            m.setPacks(d.packs != null ? d.packs : Collections.emptyList());
            m.setOffers(d.offers != null ? d.offers : Collections.emptyList());
            out.add(m);
        }
        return out;
    }

    private static MedicineDto toMedicineDto(Medicine m) {
        MedicineDto d = new MedicineDto();
        d.id = m.getId();
        d.name = m.getName();
        d.strength = m.getStrength();
        d.genericName = m.getGenericName();
        d.brand = m.getBrand();
        d.category = m.getCategory();
        d.dosageForm = m.getDosageForm();
        d.rxRequired = m.isRxRequired();
        d.coldChain = m.isColdChain();
        d.rating = m.getRating();
        d.reviewCount = m.getReviewCount();
        d.modelType = m.getModelType();
        d.labelTheme = m.getLabelTheme();
        d.badge = m.getBadge();
        d.batchNo = m.getBatchNo();
        d.expiry = m.getExpiry();
        d.stock = m.getStock();
        d.featured = m.isFeatured();
        d.basePrice = m.getBestPrice();
        d.description = m.getDescription();
        d.usageSafetyNote = m.getUsageSafetyNote();
        d.packs = m.getPacks();
        d.offers = m.getOffers();
        return d;
    }

    private static List<Order> mapOrders(List<OrderDto> list) {
        List<Order> out = new ArrayList<>();
        for (OrderDto d : list) {
            Order o = new Order();
            o.setId(d.id);
            o.setUserId(d.customerUserId);
            o.setCustomerName(d.customerName != null ? d.customerName : "");
            o.setCustomerArea(d.customerArea != null ? d.customerArea : "");
            o.setCustomerPhone(d.customerPhone != null ? d.customerPhone : "");
            o.setPharmacyId(d.pharmacyId != null ? d.pharmacyId : "p1");
            o.setPharmacyName(d.pharmacyName != null ? d.pharmacyName : "");
            o.setRiderName(d.riderName != null ? d.riderName : "Unassigned");
            o.setStatus(d.status != null ? d.status : "New Order");
            o.setRxStatus(d.rxStatus != null ? d.rxStatus : "Not Required");
            o.setColdChain(Boolean.TRUE.equals(d.coldChain));
            o.setTempReading(d.tempReading != null ? d.tempReading : "21.5°C");
            o.setPaymentMethod(d.paymentMethod != null ? d.paymentMethod : "COD");
            o.setOtp(d.deliveryOtp != null ? d.deliveryOtp : "4829");
            o.setCreatedAt(d.createdAtLabel != null ? d.createdAtLabel : "Just now");
            o.setSubtotal(d.subtotal != null ? d.subtotal : 0.0);
            o.setDeliveryFee(d.deliveryFee != null ? d.deliveryFee : 40.0);
            o.setColdSurcharge(d.coldSurcharge != null ? d.coldSurcharge : 0.0);
            o.setDiscount(d.discount != null ? d.discount : 0.0);
            o.setTotal(d.total != null ? d.total : 0.0);
            o.setItems(d.items != null ? d.items : Collections.emptyList());
            out.add(o);
        }
        return out;
    }

    private static OrderDto toOrderDto(Order o, String userId) {
        OrderDto d = new OrderDto();
        d.id = o.getId();
        d.customerUserId = userId;
        d.customerName = o.getCustomerName();
        d.customerArea = o.getCustomerArea();
        d.customerPhone = o.getCustomerPhone();
        d.pharmacyId = o.getPharmacyId();
        d.pharmacyName = o.getPharmacyName();
        d.riderName = o.getRiderName();
        d.status = o.getStatus();
        d.rxStatus = o.getRxStatus();
        d.coldChain = o.isColdChain();
        d.tempReading = o.getTempReading();
        d.paymentMethod = o.getPaymentMethod();
        d.deliveryOtp = o.getOtp();
        d.createdAtLabel = o.getCreatedAt();
        d.subtotal = o.getSubtotal();
        d.deliveryFee = o.getDeliveryFee();
        d.coldSurcharge = o.getColdSurcharge();
        d.discount = o.getDiscount();
        d.total = o.getTotal();
        d.items = o.getItems();
        return d;
    }

    private static List<DemoModels.DeliveryAddress> mapAddresses(List<AddressDto> list) {
        List<DemoModels.DeliveryAddress> out = new ArrayList<>();
        for (AddressDto d : list) {
            out.add(new DemoModels.DeliveryAddress(d.id, d.label, d.area, d.fullAddress, d.phone));
        }
        return out;
    }

    private static List<DemoModels.DemoPrescription> mapPrescriptions(List<PrescriptionDto> list) {
        List<DemoModels.DemoPrescription> out = new ArrayList<>();
        for (PrescriptionDto d : list) {
            DemoModels.DemoPrescription rx = new DemoModels.DemoPrescription(
                    d.id, d.orderId, d.customerName, d.area, d.pharmacyId, d.pharmacyName,
                    d.doctorName, d.bmdcReg, d.hospital, d.urgency,
                    d.ocrConfidence != null ? d.ocrConfidence : 95,
                    d.status, d.submittedAt
            );
            rx.clinicalNotes = d.clinicalNotes;
            if (d.lines != null) rx.lines.addAll(d.lines);
            out.add(rx);
        }
        return out;
    }

    private static List<DemoModels.ReviewItem> mapReviews(List<ReviewDto> list) {
        List<DemoModels.ReviewItem> out = new ArrayList<>();
        for (ReviewDto d : list) {
            out.add(new DemoModels.ReviewItem(
                    d.id, d.targetId, d.authorName,
                    d.rating != null ? d.rating : 5.0,
                    d.comment, d.createdAtLabel != null ? d.createdAtLabel : "Recent",
                    d.pharmacyReply != null ? d.pharmacyReply : ""
            ));
        }
        return out;
    }

    private static List<DemoModels.DisputeTicket> mapTickets(List<TicketDto> list) {
        List<DemoModels.DisputeTicket> out = new ArrayList<>();
        for (TicketDto d : list) {
            out.add(new DemoModels.DisputeTicket(
                    d.id, d.orderId, d.customerName, "GetMediBD Pharmacy",
                    d.subject, 0.0, d.priority != null ? d.priority : "Normal",
                    d.status != null ? d.status : "Open",
                    d.createdAt != null && d.createdAt.length() >= 10 ? d.createdAt.substring(0, 10) : "Recent"
            ));
        }
        return out;
    }

    private static List<DemoModels.RiderApplicant> mapRiders(List<RiderApplicantDto> list) {
        List<DemoModels.RiderApplicant> out = new ArrayList<>();
        for (RiderApplicantDto d : list) {
            out.add(new DemoModels.RiderApplicant(
                    d.id, d.name, d.phone, d.vehicle, d.plateNo, d.zone, d.status,
                    d.rating != null ? d.rating : 4.9,
                    d.completedTrips != null ? d.completedTrips : 0
            ));
        }
        return out;
    }

    private static List<DemoModels.AuditEvent> mapAudits(List<AuditEventDto> list) {
        List<DemoModels.AuditEvent> out = new ArrayList<>();
        for (AuditEventDto d : list) {
            String timeLabel = d.createdAt != null && d.createdAt.length() >= 16
                    ? d.createdAt.substring(11, 16) : "Live";
            out.add(new DemoModels.AuditEvent(
                    d.id != null ? d.id : "ev",
                    timeLabel,
                    d.actorRole != null ? d.actorRole : "System",
                    d.actorName != null ? d.actorName : (d.eventType != null ? d.eventType : "User"),
                    d.detail != null ? d.detail : d.eventType
            ));
        }
        return out;
    }

    private static DemoModels.PlatformSettings toSettings(PlatformSettingsDto d) {
        DemoModels.PlatformSettings ps = new DemoModels.PlatformSettings();
        ps.commissionPct = d.commissionPct != null ? d.commissionPct : 12;
        ps.expressDeliveryFee = d.expressDeliveryFee != null ? d.expressDeliveryFee : 40.0;
        ps.coldChainSurcharge = d.coldChainSurcharge != null ? d.coldChainSurcharge : 25.0;
        ps.coldChainRouting = Boolean.TRUE.equals(d.coldChainRouting);
        ps.aiOcrSimulationEnabled = Boolean.TRUE.equals(d.aiOcrSimulationEnabled);
        ps.codEnabled = Boolean.TRUE.equals(d.codEnabled);
        ps.maintenanceMode = Boolean.TRUE.equals(d.maintenanceMode);
        ps.ocrModel = (d.ocrModel != null && !d.ocrModel.trim().isEmpty()) ? d.ocrModel.trim() : "gemini-3.5-flash-lite";
        return ps;
    }

    private static List<Delivery> mapDeliveries(List<DeliveryDto> list) {
        List<Delivery> out = new ArrayList<>();
        for (DeliveryDto d : list) {
            Delivery del = new Delivery(
                    d.id, d.orderId, d.pharmacyName, d.customerName, d.deliveryAddress,
                    d.deliveryFee != null ? d.deliveryFee : 60.0,
                    d.codAmount != null ? d.codAmount : 0.0,
                    Boolean.TRUE.equals(d.isCod)
            );
            del.setRiderId(d.riderId);
            del.setStatus(d.status != null ? d.status : "AVAILABLE");
            del.setPharmacyAddress(d.pharmacyAddress);
            del.setPharmacyPhone(d.pharmacyPhone);
            del.setCustomerPhone(d.customerPhone);
            del.setDistanceKm(d.distanceKm != null ? d.distanceKm : 2.0);
            del.setPickupOtp(d.pickupOtp);
            del.setDeliveryOtp(d.deliveryOtp);
            del.setMedicinesSummary(d.medicinesSummary);
            del.setAssignedTime(d.assignedTime);
            del.setPickedUpTime(d.pickedUpTime);
            del.setDeliveredTime(d.deliveredTime);
            del.setProofPhotoUri(d.proofPhotoUri);
            out.add(del);
        }
        return out;
    }

    private static List<User> mapCustomers(List<ProfileDto> list) {
        List<User> out = new ArrayList<>();
        for (ProfileDto d : list) {
            User u = new User();
            u.setId(d.authUserId != null ? d.authUserId : d.id);
            u.setName(d.fullName != null && !d.fullName.isEmpty() ? d.fullName : "Registered User");
            u.setPhone(d.phoneE164 != null ? d.phoneE164 : "");
            u.setEmail(Boolean.TRUE.equals(d.phoneVerified) ? "Verified Phone" : "Email Verified");
            u.setDefaultArea(d.defaultArea != null ? d.defaultArea : "Dhaka");
            u.setRole("Customer");
            out.add(u);
        }
        return out;
    }

    private static List<DemoModels.NotificationItem> mapNotifications(List<NotificationDto> list) {
        List<DemoModels.NotificationItem> out = new ArrayList<>();
        for (NotificationDto d : list) {
            String timeLabel = d.createdAt != null && d.createdAt.length() >= 16
                    ? d.createdAt.substring(11, 16) : "Recent";
            out.add(new DemoModels.NotificationItem(
                    d.id != null ? d.id : "n",
                    d.portal != null ? d.portal : "Customer",
                    d.title != null ? d.title : "Update",
                    d.body != null ? d.body : "",
                    timeLabel,
                    Boolean.TRUE.equals(d.isRead)
            ));
        }
        return out;
    }

    private static List<DemoModels.AdminAccount> mapAdmins(
            List<SupabaseDataModels.UserRoleRowDto> roles,
            List<ProfileDto> profiles
    ) {
        Map<String, ProfileDto> byUid = new HashMap<>();
        for (ProfileDto p : profiles) {
            if (p.authUserId != null) byUid.put(p.authUserId, p);
        }
        List<DemoModels.AdminAccount> out = new ArrayList<>();
        for (SupabaseDataModels.UserRoleRowDto r : roles) {
            if (r.role == null) continue;
            if (!"admin".equalsIgnoreCase(r.role) && !"super_admin".equalsIgnoreCase(r.role)) continue;
            ProfileDto p = r.userId != null ? byUid.get(r.userId) : null;
            String name = (p != null && p.fullName != null && !p.fullName.isEmpty()) ? p.fullName : r.role.toUpperCase();
            String contact = (p != null && p.phoneE164 != null && !p.phoneE164.isEmpty()) ? p.phoneE164 : "Supabase Auth";
            String zone = (p != null && p.defaultArea != null && !p.defaultArea.isEmpty()) ? p.defaultArea : "Dhaka";
            String title = "super_admin".equalsIgnoreCase(r.role) ? "Super Admin" : "Operations Admin";
            boolean active = "active".equalsIgnoreCase(r.status);
            out.add(new DemoModels.AdminAccount(
                    r.userId != null ? r.userId : r.id,
                    name,
                    contact,
                    title,
                    zone,
                    active
            ));
        }
        return out;
    }
}
