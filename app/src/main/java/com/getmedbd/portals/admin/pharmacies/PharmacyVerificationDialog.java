package com.getmedbd.portals.admin.pharmacies;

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
import com.getmedbd.databinding.DialogAdminPharmacyVerificationBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminPharmacyRecord;
import com.getmedbd.portals.admin.model.VerificationStatus;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * Material 3 BottomSheet dialog allowing an admin to inspect pharmacy license details
 * and either approve, suspend, or reject (with validated reason) the application.
 */
public class PharmacyVerificationDialog extends BottomSheetDialogFragment {

    /**
     * Callback contract for verification decisions made inside the dialog.
     */
    public interface OnVerificationDecisionListener {
        void onApprove(@NonNull AdminPharmacyRecord pharmacy);
        void onReject(@NonNull AdminPharmacyRecord pharmacy, @NonNull String reason);
        void onSuspend(@NonNull AdminPharmacyRecord pharmacy);
    }

    @Nullable
    private DialogAdminPharmacyVerificationBinding binding;
    @Nullable
    private AdminPharmacyRecord pharmacy;
    @Nullable
    private OnVerificationDecisionListener decisionListener;

    @NonNull
    public static PharmacyVerificationDialog newInstance(
            @NonNull AdminPharmacyRecord pharmacy,
            @NonNull OnVerificationDecisionListener listener
    ) {
        PharmacyVerificationDialog dialog = new PharmacyVerificationDialog();
        dialog.pharmacy = pharmacy;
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
        binding = DialogAdminPharmacyVerificationBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null || pharmacy == null) {
            dismissAllowingStateLoss();
            return;
        }
        bindPharmacyDetails(binding, pharmacy);
        setupActions(binding, pharmacy);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void bindPharmacyDetails(
            @NonNull DialogAdminPharmacyVerificationBinding binding,
            @NonNull AdminPharmacyRecord record
    ) {
        VerificationStatus status = record.getStatus();
        binding.tvDialogPharmacyName.setText(record.getName());
        binding.tvDialogPharmacyStatus.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvDialogPharmacyStatus,
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), status.getBadgeColorRes()))
        );

        binding.tvDialogOwner.setText(
                getString(R.string.admin_pharmacy_owner_format, record.getOwnerName())
        );
        binding.tvDialogLicense.setText(
                getString(R.string.admin_pharmacy_license_format, record.getLicenseNumber())
        );
        binding.tvDialogPhone.setText(
                getString(R.string.admin_pharmacy_phone_format, record.getPhone())
        );
        binding.tvDialogAddress.setText(record.getAddress());

        String docUrl = record.getDocumentUrl();
        if (docUrl != null && !docUrl.trim().isEmpty()) {
            binding.tvDialogDocument.setText(
                    getString(R.string.admin_pharmacy_document_format, docUrl)
            );
        } else {
            binding.tvDialogDocument.setText(R.string.admin_pharmacy_document_none);
        }

        if (record.getRejectionReason() != null) {
            binding.etRejectionReason.setText(record.getRejectionReason());
        }

        binding.btnDialogSuspend.setVisibility(
                status == VerificationStatus.VERIFIED ? View.VISIBLE : View.GONE
        );
        binding.btnDialogApprove.setVisibility(
                status == VerificationStatus.VERIFIED ? View.GONE : View.VISIBLE
        );
    }

    private void setupActions(
            @NonNull DialogAdminPharmacyVerificationBinding binding,
            @NonNull AdminPharmacyRecord record
    ) {
        GlassMotionHelper.attachSpringPress(binding.btnDialogApprove);
        GlassMotionHelper.attachSpringPress(binding.btnDialogReject);
        GlassMotionHelper.attachSpringPress(binding.btnDialogSuspend);
        binding.btnDialogApprove.setOnClickListener(v -> {
            if (decisionListener != null) {
                decisionListener.onApprove(record);
            }
            dismiss();
        });

        binding.btnDialogSuspend.setOnClickListener(v -> {
            if (decisionListener != null) {
                decisionListener.onSuspend(record);
            }
            dismiss();
        });

        binding.btnDialogReject.setOnClickListener(v -> {
            String reason = binding.etRejectionReason.getText() != null
                    ? binding.etRejectionReason.getText().toString()
                    : "";
            ValidationResult result =
                    AdminInputValidator.validateRejectionReason(requireContext(), reason);

            if (!result.isValid()) {
                binding.tilRejectionReason.setError(result.getErrorMessage());
                return;
            }
            binding.tilRejectionReason.setError(null);
            if (decisionListener != null) {
                decisionListener.onReject(record, reason.trim());
            }
            dismiss();
        });
    }
}
