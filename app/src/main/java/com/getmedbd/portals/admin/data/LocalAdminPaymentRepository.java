package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminCommissionRule;
import com.getmedbd.portals.admin.model.AdminPaymentRecord;
import com.getmedbd.portals.admin.model.PaymentStatus;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Default {@link AdminPaymentRepository} backed by empty in-memory collections.
 * Starts empty (no fake records) while supporting live payment settlements, refunds,
 * and commission rule CRUD until Supabase Retrofit endpoints are connected.
 */
public class LocalAdminPaymentRepository implements AdminPaymentRepository {

    private final Map<String, AdminPaymentRecord> paymentStore = new LinkedHashMap<>();
    private final Map<String, AdminCommissionRule> ruleStore = new LinkedHashMap<>();

    /**
     * TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/payments?select=*
     */
    @Override
    public void getAllPayments(@NonNull AdminDataCallback<List<AdminPaymentRecord>> callback) {
        callback.onSuccess(new ArrayList<>(paymentStore.values()));
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/payments?id=eq.<paymentId>
     */
    @Override
    public void markPaymentSettled(
            @NonNull String paymentId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPaymentRecord> callback
    ) {
        AdminPaymentRecord existing = paymentStore.get(paymentId);
        if (existing == null) {
            callback.onError("Payment record not found: " + paymentId);
            return;
        }
        if (!existing.getPaymentStatus().canMarkSettled()) {
            callback.onError("Payment cannot be settled from its current state.");
            return;
        }
        AdminPaymentRecord updated = existing.withStatus(PaymentStatus.SETTLED, note.trim());
        paymentStore.put(paymentId, updated);
        callback.onSuccess(updated);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/payments?id=eq.<paymentId>
     */
    @Override
    public void refundPayment(
            @NonNull String paymentId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPaymentRecord> callback
    ) {
        AdminPaymentRecord existing = paymentStore.get(paymentId);
        if (existing == null) {
            callback.onError("Payment record not found: " + paymentId);
            return;
        }
        if (!existing.getPaymentStatus().canRefund()) {
            callback.onError("Payment cannot be refunded from its current state.");
            return;
        }
        AdminPaymentRecord updated = existing.withStatus(PaymentStatus.REFUNDED, note.trim());
        paymentStore.put(paymentId, updated);
        callback.onSuccess(updated);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit GET /rest/v1/commission_rules?select=*
     */
    @Override
    public void getAllCommissionRules(
            @NonNull AdminDataCallback<List<AdminCommissionRule>> callback
    ) {
        callback.onSuccess(new ArrayList<>(ruleStore.values()));
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit POST /rest/v1/commission_rules
     */
    @Override
    public void addCommissionRule(
            @NonNull AdminCommissionRule rule,
            @NonNull AdminDataCallback<AdminCommissionRule> callback
    ) {
        String id = rule.getId().trim().isEmpty() ? UUID.randomUUID().toString() : rule.getId();
        String createdAt = rule.getCreatedAt().trim().isEmpty() ? formatNow() : rule.getCreatedAt();
        AdminCommissionRule saved = new AdminCommissionRule(
                id,
                rule.getRuleName(),
                rule.getCategoryName(),
                rule.getRatePercent(),
                rule.getMaxCapAmount(),
                rule.isActive(),
                createdAt
        );
        ruleStore.put(id, saved);
        callback.onSuccess(saved);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit PATCH /rest/v1/commission_rules?id=eq.<id>
     */
    @Override
    public void updateCommissionRule(
            @NonNull AdminCommissionRule rule,
            @NonNull AdminDataCallback<AdminCommissionRule> callback
    ) {
        if (!ruleStore.containsKey(rule.getId())) {
            callback.onError("Commission rule not found: " + rule.getId());
            return;
        }
        ruleStore.put(rule.getId(), rule);
        callback.onSuccess(rule);
    }

    /**
     * TODO (Supabase Hook): Replace with Retrofit DELETE /rest/v1/commission_rules?id=eq.<id>
     */
    @Override
    public void deleteCommissionRule(
            @NonNull String ruleId,
            @NonNull AdminDataCallback<Boolean> callback
    ) {
        AdminCommissionRule removed = ruleStore.remove(ruleId);
        if (removed == null) {
            callback.onError("Commission rule not found: " + ruleId);
            return;
        }
        callback.onSuccess(true);
    }

    @NonNull
    private String formatNow() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
    }
}
