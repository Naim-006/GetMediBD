package com.getmedbd.portals.admin.payments;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.DialogAdminPaymentDetailBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminPaymentRecord;
import com.getmedbd.portals.admin.model.PaymentStatus;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * GlassBottomSheet dialog displaying payment breakdown and settlement/refund controls.
 */
public class PaymentDetailDialog extends BottomSheetDialogFragment {

    public interface OnPaymentActionListener {
        void onMarkSettled(@NonNull AdminPaymentRecord payment, @NonNull String note);
        void onRefund(@NonNull AdminPaymentRecord payment, @NonNull String note);
    }

    @Nullable
    private DialogAdminPaymentDetailBinding binding;
    @Nullable
    private AdminPaymentRecord payment;
    @Nullable
    private OnPaymentActionListener actionListener;

    @NonNull
    public static PaymentDetailDialog newInstance(
            @NonNull AdminPaymentRecord payment,
            @NonNull OnPaymentActionListener listener
    ) {
        PaymentDetailDialog dialog = new PaymentDetailDialog();
        dialog.payment = payment;
        dialog.actionListener = listener;
        return dialog;
    }

    @Override
    public int getTheme() {
        return R.style.ThemeOverlay_GetMediBD_GlassBottomSheet;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = DialogAdminPaymentDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null || payment == null) {
            dismissAllowingStateLoss();
            return;
        }
        bindDetails(binding, payment);
        setupActions(binding, payment);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void bindDetails(
            @NonNull DialogAdminPaymentDetailBinding binding,
            @NonNull AdminPaymentRecord record
    ) {
        PaymentStatus status = record.getPaymentStatus();
        binding.tvDialogPaymentCodes.setText(
                record.getTransactionCode() + " • " + record.getOrderCode()
        );
        binding.tvDialogPaymentParties.setText(getString(
                R.string.admin_order_customer_pharmacy_format,
                record.getCustomerName(),
                record.getPharmacyName()
        ));

        String breakdown = getString(
                R.string.admin_payment_gross_format,
                CurrencyUtils.formatBdtExact(record.getGrossAmount())
        ) + "\n" + getString(
                R.string.admin_payment_commission_format,
                record.getCommissionRatePercent(),
                CurrencyUtils.formatBdtExact(record.getCommissionAmount())
        ) + "\n" + getString(
                R.string.admin_payment_net_format,
                CurrencyUtils.formatBdtExact(record.getNetPayoutAmount())
        );
        binding.tvDialogPaymentBreakdown.setText(breakdown);

        binding.tvDialogPaymentStatus.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvDialogPaymentStatus,
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), status.getBadgeColorRes()))
        );

        binding.btnDialogSettle.setVisibility(status.canMarkSettled() ? View.VISIBLE : View.GONE);
        binding.btnDialogRefund.setVisibility(status.canRefund() ? View.VISIBLE : View.GONE);
        boolean anyAction = status.canMarkSettled() || status.canRefund();
        binding.tilPaymentNote.setVisibility(anyAction ? View.VISIBLE : View.GONE);
        if (record.getAdminNote() != null) {
            binding.etPaymentNote.setText(record.getAdminNote());
        }
    }

    private void setupActions(
            @NonNull DialogAdminPaymentDetailBinding binding,
            @NonNull AdminPaymentRecord record
    ) {
        GlassMotionHelper.attachSpringPress(binding.btnDialogSettle);
        GlassMotionHelper.attachSpringPress(binding.btnDialogRefund);

        binding.btnDialogSettle.setOnClickListener(v -> {
            String note = validateNote(binding);
            if (note != null) {
                if (actionListener != null) {
                    actionListener.onMarkSettled(record, note);
                }
                dismiss();
            }
        });

        binding.btnDialogRefund.setOnClickListener(v -> {
            String note = validateNote(binding);
            if (note != null) {
                if (actionListener != null) {
                    actionListener.onRefund(record, note);
                }
                dismiss();
            }
        });
    }

    @Nullable
    private String validateNote(@NonNull DialogAdminPaymentDetailBinding binding) {
        String note = binding.etPaymentNote.getText() != null
                ? binding.etPaymentNote.getText().toString()
                : "";
        ValidationResult result = AdminInputValidator.validateResolutionNote(requireContext(), note);
        if (!result.isValid()) {
            binding.tilPaymentNote.setError(result.getErrorMessage());
            return null;
        }
        binding.tilPaymentNote.setError(null);
        return note.trim();
    }
}
