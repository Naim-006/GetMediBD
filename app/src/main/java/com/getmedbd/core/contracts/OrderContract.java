package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Order;
import java.util.List;

/**
 * Shared Order Lifecycle Contract spanning Customer, Pharmacy, Rider, and Admin portals.
 */
public interface OrderContract {
    interface Callback<T> {
        void onSuccess(@NonNull T data);
        void onError(@NonNull String message);
    }

    final class MultiVendorCheckoutResult {
        @NonNull public final String checkoutGroupId;
        @NonNull public final List<String> orderIds;

        public MultiVendorCheckoutResult(@NonNull String checkoutGroupId, @NonNull List<String> orderIds) {
            this.checkoutGroupId = checkoutGroupId;
            this.orderIds = orderIds;
        }
    }

    void createOrder(@NonNull Order draftOrder, @NonNull Callback<Order> callback);
    void fetchCustomerOrders(@NonNull String userId, @NonNull Callback<List<Order>> callback);
    void fetchPharmacyOrders(@NonNull String pharmacyId, @NonNull Callback<List<Order>> callback);
    void updateOrderStatus(@NonNull String orderId, @NonNull String nextStatus, @NonNull Callback<Order> callback);

    void checkoutCartMultiVendor(
            @NonNull String customerName,
            @NonNull String customerArea,
            @NonNull String customerPhone,
            @NonNull String paymentMethod,
            boolean urgent,
            @NonNull String slotLabel,
            @NonNull List<DemoModels.CartItem> items,
            @NonNull ServiceResult.Listener<MultiVendorCheckoutResult> listener
    );
}
