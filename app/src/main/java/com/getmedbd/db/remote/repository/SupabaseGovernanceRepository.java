package com.getmedbd.db.remote.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import com.getmedbd.core.contracts.GovernanceContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.contracts.StorageContract;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.AuditEventDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PharmacyDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.RiderApplicantDto;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Response;

/**
 * Production Governance Repository handling Partner KYC onboarding, verification documents,
 * Admin atomic approval RPCs, and immutable audit trail queries.
 */
public final class SupabaseGovernanceRepository implements GovernanceContract {

    private final Context appContext;

    public SupabaseGovernanceRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void fetchPendingKycPharmacies(@NonNull Callback<List<Pharmacy>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                Response<List<PharmacyDto>> resp = SupabaseRepoSupport.dataApi().getPharmacies("*", "created_at.desc").execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    SupabaseRepoSupport.MAIN.post(() -> callback.onError("Unable to load pending pharmacies."));
                    return;
                }
                List<Pharmacy> pending = new ArrayList<>();
                for (PharmacyDto d : resp.body()) {
                    if (!Boolean.TRUE.equals(d.verified)) {
                        Pharmacy p = new Pharmacy();
                        p.setId(d.id);
                        p.setName(d.name);
                        p.setBranch(d.branch);
                        p.setAddress(d.address);
                        p.setDgdaLicense(d.dgdaLicense);
                        p.setPharmacistReg(d.pharmacistReg);
                        pending.add(p);
                    }
                }
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(pending));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Network error"));
            }
        });
    }

    @Override
    public void setPharmacyVerification(@NonNull String pharmacyId, boolean approved, @NonNull Callback<Boolean> callback) {
        reviewPartnerKycAtomic("pharmacy", pharmacyId, approved,
                approved ? "DGDA & PCB verified" : "Verification rejected",
                res -> {
                    if (res.isSuccess() && res.data != null) callback.onSuccess(res.data);
                    else if (res.errorMessage != null) callback.onError(res.errorMessage);
                });
    }

    @Override
    public void fetchAuditTrail(@NonNull Callback<List<String>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                ServiceResult.Listener<List<String>> bridge = res -> {
                    if (res.isSuccess() && res.data != null) callback.onSuccess(res.data);
                    else if (res.errorMessage != null) callback.onError(res.errorMessage);
                };
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, bridge);
                if (auth == null) return;
                Response<List<AuditEventDto>> resp = SupabaseRepoSupport.dataApi()
                        .getAuditEvents(auth.bearer, "*", "created_at.desc", 50).execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    SupabaseRepoSupport.postHttpError(bridge, resp);
                    return;
                }
                List<String> out = new ArrayList<>();
                for (AuditEventDto e : resp.body()) {
                    out.add("[" + e.actorRole + "] " + (e.detail != null ? e.detail : e.eventType));
                }
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(out));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError("Audit log unavailable."));
            }
        });
    }

    @Override
    public void submitPharmacyKycApplication(
            @NonNull Pharmacy p,
            @NonNull List<StorageContract.UploadedObject> documents,
            @NonNull ServiceResult.Listener<Pharmacy> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;

                Map<String, Object> body = new HashMap<>();
                body.put("id", p.getId());
                body.put("owner_user_id", auth.userId);
                body.put("name", p.getName());
                body.put("branch", p.getBranch());
                body.put("address", p.getAddress());
                body.put("dgda_license", p.getDgdaLicense());
                body.put("pharmacist_reg", p.getPharmacistReg());
                body.put("verified", false);
                body.put("is_open", false);
                body.put("status", "Pending Review");
                body.put("cold_chain_capable", p.isColdChainCapable());

                Response<Void> resp = SupabaseRepoSupport.dataApi()
                        .upsertPharmacy(auth.bearer, SupabaseDataApi.PREFER_UPSERT, body)
                        .execute();
                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }

                persistVerificationDocsAndRequest(auth, "pharmacy", p.getId(), documents);
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(p));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    @Override
    public void submitRiderKycApplication(
            @NonNull DemoModels.RiderApplicant r,
            @NonNull List<StorageContract.UploadedObject> documents,
            @NonNull ServiceResult.Listener<DemoModels.RiderApplicant> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;

                RiderApplicantDto dto = new RiderApplicantDto();
                dto.id = r.id;
                dto.userId = auth.userId;
                dto.name = r.name;
                dto.phone = r.phone;
                dto.vehicle = r.vehicle;
                dto.plateNo = r.plateNo;
                dto.zone = r.zone;
                dto.status = "Pending KYC";
                dto.rating = 5.0;
                dto.completedTrips = 0;

                Response<Void> resp = SupabaseRepoSupport.dataApi()
                        .upsertRiderApplicant(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)
                        .execute();
                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }

                persistVerificationDocsAndRequest(auth, "rider", r.id, documents);
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(r));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    @Override
    public void reviewPartnerKycAtomic(
            @NonNull String targetRole,
            @NonNull String entityId,
            boolean approved,
            @NonNull String note,
            @NonNull ServiceResult.Listener<Boolean> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;

                Map<String, Object> rpc = new HashMap<>();
                rpc.put("p_target_role", targetRole);
                rpc.put("p_entity_id", entityId);
                rpc.put("p_approve", approved);
                rpc.put("p_note", note);

                Response<Void> resp = SupabaseRepoSupport.dataApi()
                        .reviewPartnerKyc(auth.bearer, rpc)
                        .execute();
                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(true));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    private void persistVerificationDocsAndRequest(
            @NonNull SupabaseRepoSupport.AuthContext auth,
            @NonNull String portalType,
            @NonNull String entityId,
            @NonNull List<StorageContract.UploadedObject> docs
    ) throws Exception {
        for (int i = 0; i < docs.size(); i++) {
            StorageContract.UploadedObject obj = docs.get(i);
            Map<String, Object> docRow = new HashMap<>();
            docRow.put("applicant_user_id", auth.userId);
            docRow.put("portal_type", portalType);
            docRow.put("entity_id", entityId);
            docRow.put("doc_type", "document_" + (i + 1));
            docRow.put("bucket_id", obj.bucketId);
            docRow.put("storage_path", obj.storagePath);
            docRow.put("mime_type", obj.mimeType);
            SupabaseRepoSupport.dataApi()
                    .insertVerificationDocument(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, docRow)
                    .execute();
        }
        Map<String, Object> reqRow = new HashMap<>();
        reqRow.put("applicant_user_id", auth.userId);
        reqRow.put("target_role", portalType);
        reqRow.put("entity_id", entityId);
        reqRow.put("status", "pending");
        SupabaseRepoSupport.dataApi()
                .insertApprovalRequest(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, reqRow)
                .execute();
    }
}
