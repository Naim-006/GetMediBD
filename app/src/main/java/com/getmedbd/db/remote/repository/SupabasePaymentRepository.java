package com.getmedbd.db.remote.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import com.getmedbd.core.contracts.PaymentContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.PaymentDto;
import java.util.List;
import retrofit2.Response;

/**
 * Production Payment Repository initiating tracked payment sessions with idempotency keys.
 * Client never self-declares digital payments verified; server webhook / gateway verification is required.
 */
public final class SupabasePaymentRepository implements PaymentContract {

    private final Context appContext;

    public SupabasePaymentRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void initiatePaymentSession(
            @NonNull String checkoutGroupId,
            @NonNull List<String> orderIds,
            @NonNull Provider provider,
            double amountBdt,
            @NonNull String idempotencyKey,
            @NonNull ServiceResult.Listener<PaymentSession> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;

                PaymentDto req = new PaymentDto();
                req.checkoutGroupId = checkoutGroupId;
                req.orderId = orderIds.isEmpty() ? null : orderIds.get(0);
                req.userId = auth.userId;
                req.provider = provider.slug;
                req.amount = amountBdt;
                req.currency = "BDT";
                req.idempotencyKey = idempotencyKey;
                req.status = "initiated";

                Response<List<PaymentDto>> resp = SupabaseRepoSupport.dataApi()
                        .insertPayment(auth.bearer, "return=representation", req)
                        .execute();

                if (!resp.isSuccessful() || resp.body() == null || resp.body().isEmpty()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }
                PaymentDto created = resp.body().get(0);
                PaymentSession session = new PaymentSession(
                        created.id != null ? created.id : idempotencyKey,
                        checkoutGroupId,
                        orderIds,
                        provider,
                        created.amount != null ? created.amount : amountBdt,
                        idempotencyKey,
                        created.status != null ? created.status : "initiated",
                        null
                );
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(session));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    @Override
    public void checkServerPaymentStatus(
            @NonNull String paymentId,
            @NonNull ServiceResult.Listener<PaymentSession> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener);
                if (auth == null) return;

                Response<List<PaymentDto>> resp = SupabaseRepoSupport.dataApi()
                        .getPaymentById(auth.bearer, "eq." + paymentId, "*")
                        .execute();

                if (!resp.isSuccessful() || resp.body() == null || resp.body().isEmpty()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }
                PaymentDto dto = resp.body().get(0);
                PaymentSession ps = new PaymentSession(
                        dto.id,
                        dto.checkoutGroupId != null ? dto.checkoutGroupId : "",
                        dto.orderId != null ? java.util.Collections.singletonList(dto.orderId) : java.util.Collections.emptyList(),
                        Provider.fromUiLabel(dto.provider),
                        dto.amount != null ? dto.amount : 0.0,
                        dto.idempotencyKey != null ? dto.idempotencyKey : "",
                        dto.status != null ? dto.status : "initiated",
                        null
                );
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(ps));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }
}
