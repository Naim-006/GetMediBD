package com.getmedbd.db.remote.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import com.getmedbd.core.contracts.CatalogContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.MedicineDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PharmacyDto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import retrofit2.Response;

/**
 * Production Catalog Repository executing PostgREST catalog queries and atomic inventory RPCs.
 */
public final class SupabaseCatalogRepository implements CatalogContract {

    private final Context appContext;

    public SupabaseCatalogRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void fetchMedicines(@NonNull String category, @NonNull Callback<List<Medicine>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                Response<List<MedicineDto>> resp = SupabaseRepoSupport.dataApi().getMedicines("*", "id.asc").execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    SupabaseRepoSupport.MAIN.post(() -> callback.onError("Unable to load catalog."));
                    return;
                }
                List<Medicine> out = new ArrayList<>();
                for (MedicineDto d : resp.body()) {
                    Medicine m = toDomain(d);
                    if ("All Medicines".equalsIgnoreCase(category) || category.isEmpty() || category.equalsIgnoreCase(m.getCategory())) {
                        out.add(m);
                    }
                }
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(out));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Network error"));
            }
        });
    }

    @Override
    public void searchMedicines(@NonNull String query, @NonNull Callback<List<Medicine>> callback) {
        String q = query.trim().toLowerCase(Locale.US);
        fetchMedicines("All Medicines", new Callback<List<Medicine>>() {
            @Override public void onSuccess(@NonNull List<Medicine> data) {
                if (q.isEmpty()) { callback.onSuccess(data); return; }
                List<Medicine> filtered = new ArrayList<>();
                for (Medicine m : data) {
                    if (m.getName().toLowerCase(Locale.US).contains(q)
                            || m.getGenericName().toLowerCase(Locale.US).contains(q)
                            || m.getBrand().toLowerCase(Locale.US).contains(q)) {
                        filtered.add(m);
                    }
                }
                callback.onSuccess(filtered);
            }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    @Override
    public void fetchVerifiedPharmacies(@NonNull String zone, @NonNull Callback<List<Pharmacy>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                Response<List<PharmacyDto>> resp = SupabaseRepoSupport.dataApi().getPharmacies("*", "id.asc").execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    SupabaseRepoSupport.MAIN.post(() -> callback.onError("Unable to load pharmacies."));
                    return;
                }
                List<Pharmacy> out = new ArrayList<>();
                for (PharmacyDto d : resp.body()) {
                    if (Boolean.TRUE.equals(d.verified)) {
                        Pharmacy p = new Pharmacy();
                        p.setId(d.id);
                        p.setName(d.name != null ? d.name : "");
                        p.setBranch(d.branch != null ? d.branch : "");
                        p.setAddress(d.address != null ? d.address : "");
                        p.setVerified(true);
                        p.setOpen(Boolean.TRUE.equals(d.isOpen));
                        p.setRating(d.rating != null ? d.rating : 4.8);
                        out.add(p);
                    }
                }
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(out));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Network error"));
            }
        });
    }

    @Override
    public void fetchPharmacyCatalog(@NonNull String pharmacyId, @NonNull Callback<List<Medicine>> callback) {
        fetchMedicines("All Medicines", new Callback<List<Medicine>>() {
            @Override public void onSuccess(@NonNull List<Medicine> data) {
                List<Medicine> filtered = new ArrayList<>();
                for (Medicine m : data) {
                    if (m.getOfferForPharmacy(pharmacyId) != null) filtered.add(m);
                }
                callback.onSuccess(filtered);
            }
            @Override public void onError(@NonNull String message) { callback.onError(message); }
        });
    }

    @Override
    public void adjustStockAtomic(@NonNull String medicineId, int delta, @NonNull String reason, @NonNull ServiceResult.Listener<Integer> listener) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;
                Map<String, Object> body = new HashMap<>();
                body.put("p_medicine_id", medicineId);
                body.put("p_delta", delta);
                body.put("p_reason", reason);
                Response<Integer> resp = SupabaseRepoSupport.dataApi().adjustPharmacyStockAtomic(auth.bearer, body).execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(resp.body()));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    @Override
    public void saveMedicineSku(@NonNull Medicine m, @NonNull ServiceResult.Listener<Medicine> listener) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;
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

                Response<Void> resp = SupabaseRepoSupport.dataApi()
                        .upsertMedicine(auth.bearer, SupabaseDataApi.PREFER_UPSERT, d).execute();
                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(m));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    private Medicine toDomain(MedicineDto d) {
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
        m.setStock(d.stock != null ? d.stock : 0);
        m.setPrice(d.basePrice != null ? d.basePrice : 100.0);
        m.setPacks(d.packs != null ? d.packs : Collections.emptyList());
        m.setOffers(d.offers != null ? d.offers : Collections.emptyList());
        return m;
    }
}
