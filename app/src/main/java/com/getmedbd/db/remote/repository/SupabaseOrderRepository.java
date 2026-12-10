package com.getmedbd.db.remote.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import com.getmedbd.core.contracts.OrderContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.remote.supabase.SupabaseDataApi;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.CheckoutMultiVendorResponse;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.OrderDto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Response;

/**
 * Production Order Repository invoking atomic multi-vendor checkout RPCs and scoped PostgREST order queries.
 */
public final class SupabaseOrderRepository implements OrderContract {

    private final Context appContext;

    public SupabaseOrderRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void createOrder(@NonNull Order draftOrder, @NonNull Callback<Order> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                ServiceResult.Listener<Order> bridge = res -> {
                    if (res.isSuccess() && res.data != null) callback.onSuccess(res.data);
                    else if (res.errorMessage != null) callback.onError(res.errorMessage);
                };
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, bridge);
                if (auth == null) return;

                OrderDto dto = new OrderDto();
                dto.id = draftOrder.getId();
                dto.customerUserId = auth.userId;
                dto.customerName = draftOrder.getCustomerName();
                dto.customerArea = draftOrder.getCustomerArea();
                dto.customerPhone = draftOrder.getCustomerPhone();
                dto.pharmacyId = draftOrder.getPharmacyId();
                dto.pharmacyName = draftOrder.getPharmacyName();
                dto.riderName = draftOrder.getRiderName();
                dto.status = draftOrder.getStatus();
                dto.rxStatus = draftOrder.getRxStatus();
                dto.coldChain = draftOrder.isColdChain();
                dto.tempReading = draftOrder.getTempReading();
                dto.paymentMethod = draftOrder.getPaymentMethod();
                dto.deliveryOtp = draftOrder.getOtp();
                dto.createdAtLabel = draftOrder.getCreatedAt();
                dto.subtotal = draftOrder.getSubtotal();
                dto.deliveryFee = draftOrder.getDeliveryFee();
                dto.coldSurcharge = draftOrder.getColdSurcharge();
                dto.discount = draftOrder.getDiscount();
                dto.total = draftOrder.getTotal();
                dto.items = draftOrder.getItems();

                Response<Void> resp = SupabaseRepoSupport.dataApi()
                        .upsertOrder(auth.bearer, SupabaseDataApi.PREFER_UPSERT, dto)
                        .execute();
                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(bridge, resp);
                    return;
                }
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(draftOrder));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Order creation failed"));
            }
        });
    }

    @Override
    public void fetchCustomerOrders(@NonNull String userId, @NonNull Callback<List<Order>> callback) {
        fetchOrdersInternal(callback);
    }

    @Override
    public void fetchPharmacyOrders(@NonNull String pharmacyId, @NonNull Callback<List<Order>> callback) {
        fetchOrdersInternal(callback);
    }

    private void fetchOrdersInternal(@NonNull Callback<List<Order>> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                ServiceResult.Listener<List<Order>> bridge = res -> {
                    if (res.isSuccess() && res.data != null) callback.onSuccess(res.data);
                    else if (res.errorMessage != null) callback.onError(res.errorMessage);
                };
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, bridge);
                if (auth == null) return;

                Response<List<OrderDto>> resp = SupabaseRepoSupport.dataApi()
                        .getOrders(auth.bearer, "*", "created_at.desc")
                        .execute();
                if (!resp.isSuccessful() || resp.body() == null) {
                    SupabaseRepoSupport.postHttpError(bridge, resp);
                    return;
                }
                List<Order> out = new ArrayList<>();
                for (OrderDto d : resp.body()) {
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
                    o.setOtp(d.deliveryOtp != null ? d.deliveryOtp : "");
                    o.setCreatedAt(d.createdAtLabel != null ? d.createdAtLabel : "Recent");
                    o.setSubtotal(d.subtotal != null ? d.subtotal : 0.0);
                    o.setDeliveryFee(d.deliveryFee != null ? d.deliveryFee : 40.0);
                    o.setColdSurcharge(d.coldSurcharge != null ? d.coldSurcharge : 0.0);
                    o.setDiscount(d.discount != null ? d.discount : 0.0);
                    o.setTotal(d.total != null ? d.total : 0.0);
                    o.setItems(d.items != null ? d.items : Collections.emptyList());
                    out.add(o);
                }
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(out));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Unable to load orders"));
            }
        });
    }

    @Override
    public void updateOrderStatus(@NonNull String orderId, @NonNull String nextStatus, @NonNull Callback<Order> callback) {
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                ServiceResult.Listener<Order> bridge = res -> {
                    if (res.isSuccess() && res.data != null) callback.onSuccess(res.data);
                    else if (res.errorMessage != null) callback.onError(res.errorMessage);
                };
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, bridge);
                if (auth == null) return;

                Map<String, Object> body = new HashMap<>();
                body.put("status", nextStatus);
                Response<Void> resp = SupabaseRepoSupport.dataApi()
                        .patchOrder(auth.bearer, SupabaseDataApi.PREFER_MINIMAL, "eq." + orderId, body)
                        .execute();
                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(bridge, resp);
                    return;
                }
                Order updated = new Order();
                updated.setId(orderId);
                updated.setStatus(nextStatus);
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.MAIN.post(() -> callback.onSuccess(updated));
            } catch (Exception e) {
                SupabaseRepoSupport.MAIN.post(() -> callback.onError(e.getMessage() != null ? e.getMessage() : "Order update failed"));
            }
        });
    }

    @Override
    public void checkoutCartMultiVendor(
            @NonNull String customerName,
            @NonNull String customerArea,
            @NonNull String customerPhone,
            @NonNull String paymentMethod,
            boolean urgent,
            @NonNull String slotLabel,
            @NonNull List<DemoModels.CartItem> items,
            @NonNull ServiceResult.Listener<MultiVendorCheckoutResult> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;

                List<Map<String, Object>> jsonItems = new ArrayList<>();
                for (DemoModels.CartItem ci : items) {
                    Map<String, Object> row = new HashMap<>();
                    row.put("medicine_id", ci.medicine.getId());
                    row.put("medicine_name", ci.medicine.getName());
                    row.put("pharmacy_id", ci.pharmacyId);
                    row.put("pack_label", ci.packLabel);
                    row.put("unit_price", ci.unitPrice);
                    row.put("quantity", ci.quantity);
                    row.put("cold_chain", ci.medicine.isColdChain());
                    row.put("rx_required", ci.medicine.isRxRequired());
                    jsonItems.add(row);
                }

                Map<String, Object> rpcBody = new HashMap<>();
                rpcBody.put("p_customer_name", customerName);
                rpcBody.put("p_customer_area", customerArea);
                rpcBody.put("p_customer_phone", customerPhone);
                rpcBody.put("p_payment_method", paymentMethod);
                rpcBody.put("p_urgent", urgent);
                rpcBody.put("p_slot_label", slotLabel);
                rpcBody.put("p_items", jsonItems);

                Response<CheckoutMultiVendorResponse> resp = SupabaseRepoSupport.dataApi()
                        .checkoutCartMultiVendor(auth.bearer, rpcBody)
                        .execute();

                if (!resp.isSuccessful() || resp.body() == null || resp.body().orderIds == null || resp.body().orderIds.isEmpty()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }

                MultiVendorCheckoutResult result = new MultiVendorCheckoutResult(
                        resp.body().checkoutGroupId != null ? resp.body().checkoutGroupId : "",
                        resp.body().orderIds
                );
                DemoEcosystemRepository.getInstance().refreshFromRemote(true);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(result));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }
}
