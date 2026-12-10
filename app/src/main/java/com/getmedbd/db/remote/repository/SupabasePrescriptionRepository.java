package com.getmedbd.db.remote.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.contracts.PrescriptionContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.contracts.StorageContract;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.models.PrescriptionMatchResult;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PrescriptionDto;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Response;

/**
 * Production Prescription Repository handling private attachment linking and pharmacist Rx review.
 * Dispensing approval strictly requires pharmacist review (OCR extraction never self-authorizes).
 */
public final class SupabasePrescriptionRepository implements PrescriptionContract {

    private final Context appContext;

    public SupabasePrescriptionRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void submitPrescriptionImage(@NonNull String localUri, @NonNull String customerId, @NonNull Callback<PrescriptionMatchResult> callback) {
        PrescriptionMatchResult res = new PrescriptionMatchResult();
        res.setPrescriptionId("RX-" + (System.currentTimeMillis() % 100000L));
        res.setRawExtractedText("Uploaded prescription awaits registered pharmacist review.");
        res.setOverallConfidence(0.0);
        callback.onSuccess(res);
    }

    @Override
    public void updatePrescriptionReview(@NonNull String prescriptionId, @NonNull String decision, @NonNull String clinicalNotes, @NonNull Callback<Boolean> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                ServiceResult.Listener<Boolean> bridge = res -> {
                    if (res.isSuccess() && res.data != null) callback.onSuccess(res.data);
                    else if (res.errorMessage != null) callback.onError(res.errorMessage);
                };
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, bridge);
                if (auth == null) return;

                Map<String, Object> patch = new HashMap<>();
                patch.put("status", decision);
                patch.put("clinical_notes", clinicalNotes);
                Response<Void> resp = SupabaseRepoSupport.dataApi()
                        .patchPrescription(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + prescriptionId, patch)
                        .execute();
                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(bridge, resp);
                    return;
                }
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(true));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Review update failed"));
            }
        });
    }

    @Override
    public void submitPrescriptionWithAttachment(
            @NonNull String pharmacyId,
            @NonNull String customerName,
            @NonNull String area,
            @Nullable String doctorName,
            @Nullable String hospital,
            @NonNull List<DemoModels.DetectedLine> items,
            @Nullable StorageContract.UploadedObject attachment,
            @NonNull ServiceResult.Listener<DemoModels.DemoPrescription> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;

                Pharmacy ph = DemoEcosystemRepository.getInstance().getPharmacyById(pharmacyId);
                String phName = ph != null ? ph.getName() + " · " + ph.getBranch() : "Verified Pharmacy";
                String rxId = "RX-" + (10000 + (System.currentTimeMillis() % 89999L));

                PrescriptionDto dto = new PrescriptionDto();
                dto.id = rxId;
                dto.userId = auth.userId;
                dto.customerName = customerName;
                dto.area = area;
                dto.pharmacyId = pharmacyId;
                dto.pharmacyName = phName;
                dto.doctorName = doctorName != null ? doctorName : "Uploaded Prescription";
                dto.bmdcReg = "Pending Pharmacist Check";
                dto.hospital = hospital != null ? hospital : "Dhaka Clinic";
                dto.urgency = "Standard";
                dto.ocrConfidence = 0;
                dto.status = "Pending Review";
                dto.submittedAt = "Just now";
                dto.clinicalNotes = attachment != null ? "Private Rx scan attached (" + attachment.storagePath + ")" : "";
                dto.lines = items;

                Response<Void> rxResp = SupabaseRepoSupport.dataApi()
                        .upsertPrescription(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)
                        .execute();
                if (!rxResp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(listener, rxResp);
                    return;
                }

                if (attachment != null) {
                    Map<String, Object> att = new HashMap<>();
                    att.put("prescription_id", rxId);
                    att.put("user_id", auth.userId);
                    att.put("bucket_id", attachment.bucketId);
                    att.put("storage_path", attachment.storagePath);
                    att.put("mime_type", attachment.mimeType);
                    SupabaseRepoSupport.dataApi()
                            .insertPrescriptionAttachment(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, att)
                            .execute();
                }

                DemoModels.DemoPrescription created = new DemoModels.DemoPrescription(
                        rxId, null, customerName, area, pharmacyId, phName,
                        dto.doctorName, dto.bmdcReg, dto.hospital, dto.urgency,
                        0, dto.status, dto.submittedAt
                );
                created.clinicalNotes = dto.clinicalNotes;
                created.lines.addAll(items);
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(created));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }
}
