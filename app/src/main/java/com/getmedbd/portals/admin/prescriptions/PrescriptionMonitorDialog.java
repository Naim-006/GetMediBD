package com.getmedbd.portals.admin.prescriptions;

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
import com.getmedbd.databinding.DialogAdminPrescriptionMonitorBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminPrescriptionRecord;
import com.getmedbd.portals.admin.model.PrescriptionReviewStatus;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.Locale;

/**
 * Material 3 BottomSheet dialog allowing an admin to inspect OCR-extracted prescription
 * details and either verify, flag for review, or reject with a validated reviewer note.
 */
public class PrescriptionMonitorDialog extends BottomSheetDialogFragment {

    /**
     * Callback contract for prescription review decisions.
     */
    public interface OnPrescriptionDecisionListener {
        void onVerify(@NonNull AdminPrescriptionRecord prescription);
        void onFlag(@NonNull AdminPrescriptionRecord prescription, @NonNull String note);
        void onReject(@NonNull AdminPrescriptionRecord prescription, @NonNull String note);
    }

    @Nullable
    private DialogAdminPrescriptionMonitorBinding binding;
    @Nullable
    private AdminPrescriptionRecord prescription;
    @Nullable
    private OnPrescriptionDecisionListener decisionListener;

    @NonNull
    public static PrescriptionMonitorDialog newInstance(
            @NonNull AdminPrescriptionRecord prescription,
            @NonNull OnPrescriptionDecisionListener listener
    ) {
        PrescriptionMonitorDialog dialog = new PrescriptionMonitorDialog();
        dialog.prescription = prescription;
        dialog.decisionListener = listener;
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
        binding = DialogAdminPrescriptionMonitorBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null || prescription == null) {
            dismissAllowingStateLoss();
            return;
        }
        bindPrescriptionDetails(binding, prescription);
        setupActions(binding, prescription);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void bindPrescriptionDetails(
            @NonNull DialogAdminPrescriptionMonitorBinding binding,
            @NonNull AdminPrescriptionRecord record
    ) {
        PrescriptionReviewStatus status = record.getReviewStatus();
        binding.tvDialogRxCode.setText(record.getPrescriptionCode());
        binding.tvDialogRxStatus.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvDialogRxStatus,
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), status.getBadgeColorRes()))
        );

        String linkedOrder = record.getLinkedOrderCode() != null
                && !record.getLinkedOrderCode().trim().isEmpty()
                ? getString(R.string.admin_rx_linked_order_format, record.getLinkedOrderCode())
                : getString(R.string.admin_rx_linked_order_none);
        binding.tvDialogRxCustomerOrder.setText(record.getCustomerName() + " • " + linkedOrder);

        String ocrInfo = getString(record.getOcrSource().getLabelRes())
                + " • "
                + String.format(
                        Locale.US,
                        getString(R.string.admin_rx_confidence_format),
                        record.getOcrConfidencePercent()
                );
        binding.tvDialogRxOcrInfo.setText(ocrInfo);
        binding.tvDialogRxExtractedSummary.setText(record.getExtractedSummary());

        String imageUrl = record.getImageUrl();
        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            binding.tvDialogRxImageUrl.setText(getString(R.string.admin_rx_image_format, imageUrl));
        } else {
            binding.tvDialogRxImageUrl.setText(R.string.admin_rx_image_none);
        }

        if (record.getReviewerNote() != null) {
            binding.etRxNote.setText(record.getReviewerNote());
        }
    }

    private void setupActions(
            @NonNull DialogAdminPrescriptionMonitorBinding binding,
            @NonNull AdminPrescriptionRecord record
    ) {
        GlassMotionHelper.attachSpringPress(binding.btnDialogRxVerify);
        GlassMotionHelper.attachSpringPress(binding.btnDialogRxFlag);
        GlassMotionHelper.attachSpringPress(binding.btnDialogRxReject);
        binding.btnDialogRxVerify.setOnClickListener(v -> {
            if (decisionListener != null) {
                decisionListener.onVerify(record);
            }
            dismiss();
        });

        binding.btnDialogRxFlag.setOnClickListener(v -> {
            String note = validateAndGetNote(binding);
            if (note != null) {
                if (decisionListener != null) {
                    decisionListener.onFlag(record, note);
                }
                dismiss();
            }
        });

        binding.btnDialogRxReject.setOnClickListener(v -> {
            String note = validateAndGetNote(binding);
            if (note != null) {
                if (decisionListener != null) {
                    decisionListener.onReject(record, note);
                }
                dismiss();
            }
        });
    }

    @Nullable
    private String validateAndGetNote(@NonNull DialogAdminPrescriptionMonitorBinding binding) {
        String note = binding.etRxNote.getText() != null
                ? binding.etRxNote.getText().toString()
                : "";
        ValidationResult result = AdminInputValidator.validateAdminNote(requireContext(), note);
        if (!result.isValid()) {
            binding.tilRxNote.setError(result.getErrorMessage());
            return null;
        }
        binding.tilRxNote.setError(null);
        return note.trim();
    }
}
