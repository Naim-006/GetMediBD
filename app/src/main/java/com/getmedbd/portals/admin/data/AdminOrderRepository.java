package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminOrderRecord;
import com.getmedbd.portals.admin.model.OrderStatus;

import java.util.List;

/**
 * Repository contract for Admin Order Monitoring operations.
 */
public interface AdminOrderRepository {

    void getAllOrders(@NonNull AdminDataCallback<List<AdminOrderRecord>> callback);

    void updateOrderStatus(
            @NonNull String orderId,
            @NonNull OrderStatus newStatus,
            @NonNull AdminDataCallback<AdminOrderRecord> callback
    );

    void cancelOrderWithReason(
            @NonNull String orderId,
            @NonNull String reason,
            @NonNull AdminDataCallback<AdminOrderRecord> callback
    );
}
