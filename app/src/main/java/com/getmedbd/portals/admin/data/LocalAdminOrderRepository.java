package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminOrderRecord;
import com.getmedbd.portals.admin.model.OrderStatus;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Default {@link AdminOrderRepository} backed by an empty in-memory collection.
 * Starts empty (no fake records) while keeping status updates and cancellations
 * functional until Supabase Retrofit endpoints are wired.
 */
public class LocalAdminOrderRepository implements AdminOrderRepository {

    private final Map<String, AdminOrderRecord> store = new LinkedHashMap<>();

    /**
     * TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/orders?select=*
     */
    @Override
    public void getAllOrders(@NonNull AdminDataCallback<List<AdminOrderRecord>> callback) {
        callback.onSuccess(new ArrayList<>(store.values()));
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/orders?id=eq.<orderId>
     */
    @Override
    public void updateOrderStatus(
            @NonNull String orderId,
            @NonNull OrderStatus newStatus,
            @NonNull AdminDataCallback<AdminOrderRecord> callback
    ) {
        updateOrder(orderId, newStatus, null, callback);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/orders?id=eq.<orderId>
     */
    @Override
    public void cancelOrderWithReason(
            @NonNull String orderId,
            @NonNull String reason,
            @NonNull AdminDataCallback<AdminOrderRecord> callback
    ) {
        AdminOrderRecord existing = store.get(orderId);
        if (existing == null) {
            callback.onError("Order record not found: " + orderId);
            return;
        }
        if (!existing.getOrderStatus().canAdminCancel()) {
            callback.onError("Order cannot be cancelled in its current state.");
            return;
        }
        updateOrder(orderId, OrderStatus.CANCELLED, reason.trim(), callback);
    }

    private void updateOrder(
            @NonNull String orderId,
            @NonNull OrderStatus newStatus,
            @Nullable String note,
            @NonNull AdminDataCallback<AdminOrderRecord> callback
    ) {
        AdminOrderRecord existing = store.get(orderId);
        if (existing == null) {
            callback.onError("Order record not found: " + orderId);
            return;
        }
        AdminOrderRecord updated = existing.withStatusUpdate(
                newStatus,
                note != null ? note : existing.getAdminNote()
        );
        store.put(orderId, updated);
        callback.onSuccess(updated);
    }
}
