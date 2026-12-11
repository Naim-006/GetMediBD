package com.getmedbd.db.remote.repository;

import android.content.Context;

import androidx.annotation.NonNull;

import com.getmedbd.core.contracts.CartContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.CartDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.CartItemDto;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.MedicineDto;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import retrofit2.Response;

/**
 * Server-backed cart repository. The carts / cart_items tables are the only source of truth,
 * so the cart survives app restarts and is visible on a second device.
 */
public final class SupabaseCartRepository implements CartContract {

    private static final String ITEM_SELECT =
            "*,medicine:medicines(id,name,strength,generic_name,brand,category,dosage_form,"
                    + "rx_required,cold_chain,base_price,model_type,label_theme,badge,rating,review_count,"
                    + "expiry,batch_no,stock,featured,description,usage_safety_note,packs,offers)";
    private static final String CONFLICT_KEY = "cart_id,medicine_id,pharmacy_id,pack_label,saved_for_later";

    private final Context appContext;

    public SupabaseCartRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    private interface Operation {
        @NonNull Snapshot run(@NonNull SupabaseRepoSupport.AuthContext auth) throws Exception;
    }

    private static final class HttpStatusException extends Exception {
        final int status;

        HttpStatusException(int status) {
            this.status = status;
        }
    }

    @Override
    public void fetchCart(@NonNull ServiceResult.Listener<Snapshot> listener) {
        execute(listener, this::loadSnapshot);
    }

    @Override
    public void addItem(
            @NonNull String medicineId,
            @NonNull String pharmacyId,
            @NonNull String packLabel,
            double unitPrice,
            int quantity,
            @NonNull ServiceResult.Listener<Snapshot> listener
    ) {
        execute(listener, auth -> {
            String cartId = ensureCart(auth);
            Map<String, Object> body = new HashMap<>();
            body.put("cart_id", cartId);
            body.put("medicine_id", medicineId);
            body.put("pharmacy_id", pharmacyId);
            body.put("pack_label", packLabel);
            body.put("unit_price", unitPrice);
            body.put("quantity", Math.max(1, quantity));
            Response<Void> resp = SupabaseRepoSupport.dataApi()
                    .insertCartItem(auth.bearer, SupabaseDataApi.PREFER_UPSERT, CONFLICT_KEY, body)
                    .execute();
            requireSuccess(resp);
            return loadSnapshot(auth);
        });
    }

    @Override
    public void updateQuantity(@NonNull String lineId, int quantity, @NonNull ServiceResult.Listener<Snapshot> listener) {
        execute(listener, auth -> {
            Map<String, Object> body = new HashMap<>();
            body.put("quantity", Math.max(1, quantity));
            Response<Void> resp = SupabaseRepoSupport.dataApi()
                    .patchCartItem(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + lineId, body)
                    .execute();
            requireSuccess(resp);
            return loadSnapshot(auth);
        });
    }

    @Override
    public void removeItem(@NonNull String lineId, @NonNull ServiceResult.Listener<Snapshot> listener) {
        execute(listener, auth -> {
            Response<Void> resp = SupabaseRepoSupport.dataApi()
                    .deleteCartItem(auth.bearer, "eq." + lineId)
                    .execute();
            requireSuccess(resp);
            return loadSnapshot(auth);
        });
    }

    @Override
    public void clearCart(@NonNull ServiceResult.Listener<Snapshot> listener) {
        execute(listener, auth -> {
            String cartId = ensureCart(auth);
            Response<Void> resp = SupabaseRepoSupport.dataApi()
                    .clearCartItems(auth.bearer, "eq." + cartId)
                    .execute();
            requireSuccess(resp);
            return loadSnapshot(auth);
        });
    }

    private void execute(@NonNull ServiceResult.Listener<Snapshot> listener, @NonNull Operation operation) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
            if (auth == null) return;
            try {
                Snapshot snapshot = operation.run(auth);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(snapshot));
            } catch (HttpStatusException e) {
                if (e.status == 401) {
                    SupabaseRepoSupport.postResult(listener, ServiceResult.authExpired("Please sign in again to use the cart."));
                } else {
                    SupabaseRepoSupport.postResult(listener, ServiceResult.error("Cart request failed (" + e.status + ").", e.status));
                }
            } catch (Exception e) {
                String message = e.getMessage() != null ? e.getMessage() : "Cart request failed.";
                SupabaseRepoSupport.postResult(listener, ServiceResult.error(message, 0));
            }
        });
    }

    private void requireSuccess(@NonNull Response<?> response) throws HttpStatusException {
        if (!response.isSuccessful()) throw new HttpStatusException(response.code());
    }

    @NonNull
    private Snapshot loadSnapshot(@NonNull SupabaseRepoSupport.AuthContext auth) throws Exception {
        String cartId = findCartId(auth);
        if (cartId == null || cartId.isEmpty()) return Snapshot.empty();

        Response<List<CartItemDto>> resp = SupabaseRepoSupport.dataApi()
                .getCartItems(auth.bearer, "eq." + cartId, ITEM_SELECT, "created_at.asc")
                .execute();
        requireSuccess(resp);
        List<CartItemDto> rows = resp.body() != null ? resp.body() : Collections.emptyList();

        List<Line> lines = new ArrayList<>();
        for (CartItemDto row : rows) {
            if (row == null || row.id == null) continue;
            MedicineDto med = row.medicine;
            lines.add(new Line(
                    row.id,
                    row.medicineId != null ? row.medicineId : "",
                    med != null && med.name != null ? med.name : "",
                    med != null && med.strength != null ? med.strength : "",
                    row.pharmacyId != null ? row.pharmacyId : "",
                    row.packLabel != null ? row.packLabel : "Standard",
                    row.unitPrice != null ? row.unitPrice : 0.0,
                    row.quantity != null ? row.quantity : 1
            ));
        }
        return new Snapshot(lines, "");
    }

    @NonNull
    private String ensureCart(@NonNull SupabaseRepoSupport.AuthContext auth) throws Exception {
        String existing = findCartId(auth);
        if (existing != null && !existing.isEmpty()) return existing;

        Map<String, Object> body = new HashMap<>();
        body.put("user_id", auth.userId);
        Response<Void> create = SupabaseRepoSupport.dataApi()
                .insertCart(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, body)
                .execute();
        if (!create.isSuccessful() && create.code() != 409) {
            throw new HttpStatusException(create.code());
        }
        String created = findCartId(auth);
        if (created == null || created.isEmpty()) {
            throw new IllegalStateException("Unable to create a cart for this account.");
        }
        return created;
    }

    private String findCartId(@NonNull SupabaseRepoSupport.AuthContext auth) throws Exception {
        Response<List<CartDto>> resp = SupabaseRepoSupport.dataApi()
                .getCarts(auth.bearer, "eq." + auth.userId, "id")
                .execute();
        if (!resp.isSuccessful()) throw new HttpStatusException(resp.code());
        List<CartDto> rows = resp.body();
        if (rows == null || rows.isEmpty()) return null;
        return rows.get(0).id;
    }
}
