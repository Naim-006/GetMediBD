package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;

/**
 * Server-Verified Payment Architecture Contract supporting bKash, Nagad, SSLCommerz & COD.
 * Client initiates sessions with an idempotency key; only backend webhook/verification marks an order paid.
 */
public interface PaymentContract {

    enum Provider {
        BKASH("bkash"),
        NAGAD("nagad"),
        SSLCOMMERZ("sslcommerz"),
        COD("cod");

        public final String slug;
        Provider(String slug) { this.slug = slug; }

        @NonNull
        public static Provider fromUiLabel(@Nullable String label) {
            if (label == null) return COD;
            String clean = label.trim().toLowerCase(java.util.Locale.US);
            if (clean.contains("bkash")) return BKASH;
            if (clean.contains("nagad")) return NAGAD;
            if (clean.contains("card") || clean.contains("ssl")) return SSLCOMMERZ;
            return COD;
        }
    }

    final class PaymentSession {
        @NonNull public final String paymentId;
        @NonNull public final String checkoutGroupId;
        @NonNull public final List<String> orderIds;
        @NonNull public final Provider provider;
        public final double amountBdt;
        @NonNull public final String idempotencyKey;
        @NonNull public final String status; // initiated, pending, verified, failed
        @Nullable public final String gatewayRedirectUrl;

        public PaymentSession(
                @NonNull String paymentId,
                @NonNull String checkoutGroupId,
                @NonNull List<String> orderIds,
                @NonNull Provider provider,
                double amountBdt,
                @NonNull String idempotencyKey,
                @NonNull String status,
                @Nullable String gatewayRedirectUrl
        ) {
            this.paymentId = paymentId;
            this.checkoutGroupId = checkoutGroupId;
            this.orderIds = orderIds;
            this.provider = provider;
            this.amountBdt = amountBdt;
            this.idempotencyKey = idempotencyKey;
            this.status = status;
            this.gatewayRedirectUrl = gatewayRedirectUrl;
        }
    }

    void initiatePaymentSession(
            @NonNull String checkoutGroupId,
            @NonNull List<String> orderIds,
            @NonNull Provider provider,
            double amountBdt,
            @NonNull String idempotencyKey,
            @NonNull ServiceResult.Listener<PaymentSession> listener
    );

    void checkServerPaymentStatus(
            @NonNull String paymentId,
            @NonNull ServiceResult.Listener<PaymentSession> listener
    );
}
