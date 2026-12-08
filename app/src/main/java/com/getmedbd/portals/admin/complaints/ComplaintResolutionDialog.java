package com.getmedbd.portals.admin.complaints;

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
import com.getmedbd.databinding.DialogAdminComplaintResolutionBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminComplaintRecord;
import com.getmedbd.portals.admin.model.TicketStatus;
import com.getmedbd.portals.admin.model.TicketType;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * GlassBottomSheet dialog for state-guarded ticket transitions
 * ({@link TicketStatus#canTransitionTo(TicketStatus)}).
 */
public class ComplaintResolutionDialog extends BottomSheetDialogFragment {

    public interface OnTicketTransitionListener {
        void onTransitionRequested(
                @NonNull AdminComplaintRecord ticket,
                @NonNull TicketStatus targetStatus,
                @NonNull String note
        );
    }

    @Nullable
    private DialogAdminComplaintResolutionBinding binding;
    @Nullable
    private AdminComplaintRecord ticket;
    @Nullable
    private OnTicketTransitionListener transitionListener;

    @NonNull
    public static ComplaintResolutionDialog newInstance(
            @NonNull AdminComplaintRecord ticket,
            @NonNull OnTicketTransitionListener listener
    ) {
        ComplaintResolutionDialog dialog = new ComplaintResolutionDialog();
        dialog.ticket = ticket;
        dialog.transitionListener = listener;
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
        binding = DialogAdminComplaintResolutionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null || ticket == null) {
            dismissAllowingStateLoss();
            return;
        }
        bindTicket(binding, ticket);
        setupActions(binding, ticket);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void bindTicket(
            @NonNull DialogAdminComplaintResolutionBinding binding,
            @NonNull AdminComplaintRecord record
    ) {
        TicketStatus status = record.getStatus();
        binding.tvDialogTicketHeader.setText(record.getTicketCode() + " — " + record.getSubject());
        binding.tvDialogTicketParties.setText(getString(
                R.string.admin_ticket_parties_format,
                record.getRaisedByName(),
                record.getAgainstName()
        ));
        binding.tvDialogTicketDescription.setText(record.getDescription());

        binding.tvDialogTicketStatus.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvDialogTicketStatus,
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), status.getBadgeColorRes()))
        );

        boolean showDisputed = record.getTicketType() == TicketType.DISPUTE
                && record.getDisputedAmount() > 0.0;
        binding.tvDialogTicketDisputedAmount.setVisibility(showDisputed ? View.VISIBLE : View.GONE);
        if (showDisputed) {
            binding.tvDialogTicketDisputedAmount.setText(getString(
                    R.string.admin_ticket_disputed_amount_format,
                    CurrencyUtils.formatBdtExact(record.getDisputedAmount())
            ));
        }

        if (record.getResolutionNote() != null) {
            binding.etTicketNote.setText(record.getResolutionNote());
        }

        binding.btnTicketReview.setVisibility(
                status.canTransitionTo(TicketStatus.IN_REVIEW) ? View.VISIBLE : View.GONE
        );
        binding.btnTicketEscalate.setVisibility(
                status.canTransitionTo(TicketStatus.ESCALATED) ? View.VISIBLE : View.GONE
        );
        binding.btnTicketResolve.setVisibility(
                status.canTransitionTo(TicketStatus.RESOLVED) ? View.VISIBLE : View.GONE
        );
        binding.btnTicketDismiss.setVisibility(
                status.canTransitionTo(TicketStatus.DISMISSED) ? View.VISIBLE : View.GONE
        );
        boolean isOpen = status != TicketStatus.RESOLVED && status != TicketStatus.DISMISSED;
        binding.tilTicketNote.setVisibility(isOpen ? View.VISIBLE : View.GONE);
    }

    private void setupActions(
            @NonNull DialogAdminComplaintResolutionBinding binding,
            @NonNull AdminComplaintRecord record
    ) {
        GlassMotionHelper.attachSpringPress(binding.btnTicketReview);
        GlassMotionHelper.attachSpringPress(binding.btnTicketEscalate);
        GlassMotionHelper.attachSpringPress(binding.btnTicketResolve);
        GlassMotionHelper.attachSpringPress(binding.btnTicketDismiss);

        binding.btnTicketReview.setOnClickListener(
                v -> submitTransition(binding, record, TicketStatus.IN_REVIEW)
        );
        binding.btnTicketEscalate.setOnClickListener(
                v -> submitTransition(binding, record, TicketStatus.ESCALATED)
        );
        binding.btnTicketResolve.setOnClickListener(
                v -> submitTransition(binding, record, TicketStatus.RESOLVED)
        );
        binding.btnTicketDismiss.setOnClickListener(
                v -> submitTransition(binding, record, TicketStatus.DISMISSED)
        );
    }

    private void submitTransition(
            @NonNull DialogAdminComplaintResolutionBinding binding,
            @NonNull AdminComplaintRecord record,
            @NonNull TicketStatus target
    ) {
        String note = binding.etTicketNote.getText() != null
                ? binding.etTicketNote.getText().toString()
                : "";
        ValidationResult result = AdminInputValidator.validateResolutionNote(requireContext(), note);
        if (!result.isValid()) {
            binding.tilTicketNote.setError(result.getErrorMessage());
            return;
        }
        binding.tilTicketNote.setError(null);
        if (transitionListener != null) {
            transitionListener.onTransitionRequested(record, target, note.trim());
        }
        dismiss();
    }
}
