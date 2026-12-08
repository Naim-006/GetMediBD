package com.getmedbd.portals.admin.orders;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.databinding.DialogAdminOrderDetailBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminOrderRecord;
import com.getmedbd.portals.admin.model.OrderStatus;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * Material 3 BottomSheet dialog displaying full order summary and admin status/cancellation controls.
 */
public class OrderDetailDialog extends BottomSheetDialogFragment {

    /**
     * Callback contract for order status updates or admin cancellations.
     */
    public interface OnOrderActionListener {
        void onUpdateOrderStatus(@NonNull AdminOrderRecord order, @NonNull OrderStatus newStatus);
        void onCancelOrder(@NonNull AdminOrderRecord order, @NonNull String reason);
    }

    @Nullable
    private DialogAdminOrderDetailBinding binding;
    @Nullable
    private AdminOrderRecord order;
    @Nullable
    private OnOrderActionListener actionListener;
    private OrderStatus selectedStatus = OrderStatus.PENDING;

    @NonNull
    public static OrderDetailDialog newInstance(
            @NonNull AdminOrderRecord order,
            @NonNull OnOrderActionListener listener
    ) {
        OrderDetailDialog dialog = new OrderDetailDialog();
        dialog.order = order;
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
        binding = DialogAdminOrderDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null || order == null) {
            dismissAllowingStateLoss();
            return;
        }
        bindOrderDetails(binding, order);
        setupStatusDropdown(binding, order);
        setupActions(binding, order);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void bindOrderDetails(
            @NonNull DialogAdminOrderDetailBinding binding,
            @NonNull AdminOrderRecord record
    ) {
        OrderStatus status = record.getOrderStatus();
        binding.tvDialogOrderCode.setText(record.getOrderCode());
        binding.tvDialogOrderParties.setText(getString(
                R.string.admin_order_customer_pharmacy_format,
                record.getCustomerName(),
                record.getPharmacyName()
        ));

        String rider = record.getRiderName();
        if (rider != null && !rider.trim().isEmpty()) {
            binding.tvDialogOrderRider.setText(getString(R.string.admin_order_rider_format, rider));
        } else {
            binding.tvDialogOrderRider.setText(R.string.admin_order_rider_unassigned);
        }

        String summary = getString(R.string.admin_order_items_format, record.getItemCount())
                + " • "
                + getString(R.string.admin_price_bdt_format, record.getTotalAmount());
        binding.tvDialogOrderSummary.setText(summary);

        binding.tvDialogOrderStatus.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvDialogOrderStatus,
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), status.getBadgeColorRes()))
        );

        boolean canCancel = status.canAdminCancel();
        binding.tilOrderCancelReason.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        binding.btnDialogCancelOrder.setVisibility(canCancel ? View.VISIBLE : View.GONE);
        if (record.getAdminNote() != null) {
            binding.etOrderCancelReason.setText(record.getAdminNote());
        }
    }

    private void setupStatusDropdown(
            @NonNull DialogAdminOrderDetailBinding binding,
            @NonNull AdminOrderRecord record
    ) {
        OrderStatus[] statuses = OrderStatus.values();
        String[] labels = new String[statuses.length];
        for (int i = 0; i < statuses.length; i++) {
            labels[i] = getString(statuses[i].getLabelRes());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                labels
        );
        binding.actvOrderStatus.setAdapter(adapter);
        selectedStatus = record.getOrderStatus();
        binding.actvOrderStatus.setText(getString(selectedStatus.getLabelRes()), false);
        binding.actvOrderStatus.setOnItemClickListener((parent, v, pos, id) ->
                selectedStatus = statuses[pos]
        );
    }

    private void setupActions(
            @NonNull DialogAdminOrderDetailBinding binding,
            @NonNull AdminOrderRecord record
    ) {
        GlassMotionHelper.attachSpringPress(binding.btnDialogUpdateOrder);
        GlassMotionHelper.attachSpringPress(binding.btnDialogCancelOrder);
        binding.btnDialogUpdateOrder.setOnClickListener(v -> {
            if (actionListener != null) {
                actionListener.onUpdateOrderStatus(record, selectedStatus);
            }
            dismiss();
        });

        binding.btnDialogCancelOrder.setOnClickListener(v -> {
            String reason = binding.etOrderCancelReason.getText() != null
                    ? binding.etOrderCancelReason.getText().toString()
                    : "";
            ValidationResult result =
                    AdminInputValidator.validateAdminNote(requireContext(), reason);

            if (!result.isValid()) {
                binding.tilOrderCancelReason.setError(result.getErrorMessage());
                return;
            }
            binding.tilOrderCancelReason.setError(null);
            if (actionListener != null) {
                actionListener.onCancelOrder(record, reason.trim());
            }
            dismiss();
        });
    }
}
