package com.getmedbd.db.remote.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import com.getmedbd.core.contracts.CatalogContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.CategoryDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.InventoryRowDto;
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
 * Reads only real tables: medicines, medicine_categories, pharmacies, pharmacy_inventory.
 */
public final class SupabaseCatalogRepository implements CatalogContract {

    private static final String ALL_MEDICINES = "All Medicines";
    private static final String INVENTORY_SELECT =
            "*,medicine:medicines(id,name,strength,generic_name,brand,category,dosage_form,"
                    + "rx_required,cold_chain,base_price,model_type,label_theme,badge,rating,review_count,"
                    + "expiry,batch_no,stock,featured,description,usage_safety_note,packs,offers)";

    private final Context appContext;

    public SupabaseCatalogRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void fetchMedicines(@NonNull String category, @NonNull Callback<List<Medicine>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                Response<List<MedicineDto>> resp;
                if (isAll(category)) {
                    resp = SupabaseRepoSupport.dataApi().getMedicines("*", "name.asc").execute();
                } else {
                    resp = SupabaseRepoSupport.dataApi()
                            .getMedicinesByCategory("*", "eq." + category, "name.asc")
                            .execute();
                }
                if (!resp.isSuccessful() || resp.body() == null) {
                    postError(callback, "Unable to load medicines.");
                    return;
                }
                List<Medicine> out = new ArrayList<>();
                for (MedicineDto d : resp.body()) out.add(toDomain(d));
                postSuccess(callback, out);
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error.");
            }
        });
    }

    @Override
    public void fetchCategories(@NonNull Callback<List<String>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                Response<List<CategoryDto>> resp = SupabaseRepoSupport.dataApi()
                        .getCategories("name", "sort_order.asc")
                        .execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    postError(callback, "Unable to load categories.");
                    return;
                }
                List<String> names = new ArrayList<>();
                names.add(ALL_MEDICINES);
                for (CategoryDto d : resp.body()) {
                    if (d != null && d.name != null && !d.name.trim().isEmpty()) names.add(d.name);
                }
                postSuccess(callback, names);
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error.");
            }
        });
    }

    @Override
    public void searchMedicines(@NonNull String query, @NonNull Callback<List<Medicine>> callback) {
        String q = sanitize(query);
        if (q.isEmpty()) {
            fetchMedicines(ALL_MEDICINES, callback);
            return;
        }
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                String orFilter = "(name.ilike.*" + q + "*,generic_name.ilike.*" + q + "*,brand.ilike.*" + q + "*)";
                Response<List<MedicineDto>> resp = SupabaseRepoSupport.dataApi()
                        .searchMedicines("*", orFilter, "name.asc")
                        .execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    postError(callback, "Search failed. Check your connection.");
                    return;
                }
                List<Medicine> out = new ArrayList<>();
                for (MedicineDto d : resp.body()) out.add(toDomain(d));
                postSuccess(callback, out);
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error.");
            }
        });
    }

    @Override
    public void fetchVerifiedPharmacies(@NonNull String zone, @NonNull Callback<List<Pharmacy>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                Response<List<PharmacyDto>> resp = SupabaseRepoSupport.dataApi()
                        .getVerifiedPharmacies("*", "eq.true", "id.asc")
                        .execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    postError(callback, "Unable to load pharmacies.");
                    return;
                }
                List<Pharmacy> out = new ArrayList<>();
                for (PharmacyDto d : resp.body()) {
                    if (Boolean.TRUE.equals(d.verified)) out.add(toDomain(d));
                }
                postSuccess(callback, out);
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error.");
            }
        });
    }

    @Override
    public void fetchPharmacyCatalog(@NonNull String pharmacyId, @NonNull Callback<List<Medicine>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                Response<List<InventoryRowDto>> resp = SupabaseRepoSupport.dataApi()
                        .getInventory(INVENTORY_SELECT, "eq." + pharmacyId, "eq.true", "medicine_id.asc")
                        .execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    postError(callback, "Unable to load pharmacy stock.");
                    return;
                }
                List<Medicine> out = new ArrayList<>();
                for (InventoryRowDto row : resp.body()) {
                    if (row == null || row.medicine == null) continue;
                    Medicine m = toDomain(row.medicine);
                    double price = row.unitPrice != null ? row.unitPrice : m.getPrice();
                    int stock = row.stockQty != null ? row.stockQty : 0;
                    m.setStock(stock);
                    m.setPrice(price);
                    m.setOffers(Collections.singletonList(new Medicine.VendorOffer(
                            pharmacyId,
                            price,
                            "In stock",
                            stock + " packs available",
                            stock > 0
                    )));
                    out.add(m);
                }
                postSuccess(callback, out);
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "Network error.");
            }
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
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(m));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    private boolean isAll(@NonNull String category) {
        return category.trim().isEmpty() || ALL_MEDICINES.equalsIgnoreCase(category.trim());
    }

    private String sanitize(@NonNull String query) {
        return query.trim()
                .replace("*", "")
                .replace(",", " ")
                .replace("(", " ")
                .replace(")", " ")
                .trim();
    }

    private Medicine toDomain(MedicineDto d) {
        Medicine m = new Medicine();
        m.setId(d.id);
        m.setName(d.name != null ? d.name : "");
        m.setStrength(d.strength != null ? d.strength : "");
        m.setGenericName(d.genericName != null ? d.genericName : "");
        m.setBrand(d.brand != null ? d.brand : "");
        m.setCategory(d.category != null ? d.category : ALL_MEDICINES);
        m.setDosageForm(d.dosageForm != null ? d.dosageForm : "");
        m.setRxRequired(Boolean.TRUE.equals(d.rxRequired));
        m.setColdChain(Boolean.TRUE.equals(d.coldChain));
        m.setRating(d.rating != null ? d.rating : 0.0);
        m.setReviewCount(d.reviewCount != null ? d.reviewCount : 0);
        m.setStock(d.stock != null ? d.stock : 0);
        m.setPrice(d.basePrice != null ? d.basePrice : 0.0);
        m.setModelType(d.modelType != null ? d.modelType : "vial");
        m.setLabelTheme(d.labelTheme != null ? d.labelTheme : "emerald");
        m.setBadge(d.badge != null ? d.badge : "");
        m.setBatchNo(d.batchNo != null ? d.batchNo : "");
        m.setExpiry(d.expiry != null ? d.expiry : "");
        m.setFeatured(Boolean.TRUE.equals(d.featured));
        m.setDescription(d.description != null ? d.description : "");
        m.setUsageSafetyNote(d.usageSafetyNote != null ? d.usageSafetyNote : "");
        m.setPacks(d.packs != null ? d.packs : Collections.emptyList());
        m.setOffers(d.offers != null ? d.offers : Collections.emptyList());
        return m;
    }

    private Pharmacy toDomain(PharmacyDto d) {
        Pharmacy p = new Pharmacy();
        p.setId(d.id);
        p.setName(d.name != null ? d.name : "");
        p.setBranch(d.branch != null ? d.branch : "");
        p.setAddress(d.address != null ? d.address : "");
        p.setVerified(Boolean.TRUE.equals(d.verified));
        p.setOpen(Boolean.TRUE.equals(d.isOpen));
        p.setRating(d.rating != null ? d.rating : 0.0);
        return p;
    }

    private <T> void postSuccess(@NonNull Callback<T> callback, @NonNull T data) {
        SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(data));
    }

    private <T> void postError(@NonNull Callback<T> callback, @NonNull String message) {
        SupabaseRepoSupport.MAIN.post(() -> callback.onError(message));
    }
}
