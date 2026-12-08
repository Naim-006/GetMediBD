package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.model.AdminCommissionRule;
import com.getmedbd.portals.admin.model.AdminPaymentRecord;

import java.util.List;

/**
 * Repository contract for Admin Payment Ledger &amp; Commission Rule Management.
 */
public interface AdminPaymentRepository {

    void getAllPayments(@NonNull AdminDataCallback<List<AdminPaymentRecord>> callback);

    void markPaymentSettled(
            @NonNull String paymentId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPaymentRecord> callback
    );

    void refundPayment(
            @NonNull String paymentId,
            @NonNull String note,
            @NonNull AdminDataCallback<AdminPaymentRecord> callback
    );

    void getAllCommissionRules(@NonNull AdminDataCallback<List<AdminCommissionRule>> callback);

    void addCommissionRule(
            @NonNull AdminCommissionRule rule,
            @NonNull AdminDataCallback<AdminCommissionRule> callback
    );

    void updateCommissionRule(
            @NonNull AdminCommissionRule rule,
            @NonNull AdminDataCallback<AdminCommissionRule> callback
    );

    void deleteCommissionRule(
            @NonNull String ruleId,
            @NonNull AdminDataCallback<Boolean> callback
    );
}
