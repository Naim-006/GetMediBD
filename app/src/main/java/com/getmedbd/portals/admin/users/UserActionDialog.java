package com.getmedbd.portals.admin.users;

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
import com.getmedbd.databinding.DialogAdminUserActionBinding;
import com.getmedbd.portals.admin.model.AccountStatus;
import com.getmedbd.portals.admin.model.AdminUserRecord;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Material 3 BottomSheet dialog displaying user account details and allowing the admin
 * to activate or suspend the account after explicit confirmation.
 */
public class UserActionDialog extends BottomSheetDialogFragment {

    /**
     * Callback contract for confirmed account status changes.
     */
    public interface OnUserStatusActionListener {
        void onStatusChangeConfirmed(
                @NonNull AdminUserRecord user,
                @NonNull AccountStatus targetStatus
        );
    }

    @Nullable
    private DialogAdminUserActionBinding binding;
    @Nullable
    private AdminUserRecord user;
    @Nullable
    private OnUserStatusActionListener actionListener;

    @NonNull
    public static UserActionDialog newInstance(
            @NonNull AdminUserRecord user,
            @NonNull OnUserStatusActionListener listener
    ) {
        UserActionDialog dialog = new UserActionDialog();
        dialog.user = user;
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
        binding = DialogAdminUserActionBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null || user == null) {
            dismissAllowingStateLoss();
            return;
        }
        bindUserDetails(binding, user);
        setupAction(binding, user);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void bindUserDetails(
            @NonNull DialogAdminUserActionBinding binding,
            @NonNull AdminUserRecord record
    ) {
        AccountStatus status = record.getStatus();
        binding.tvDialogUserName.setText(record.getFullName());
        binding.tvDialogUserEmail.setText(record.getEmail());
        binding.tvDialogUserPhone.setText(
                getString(R.string.admin_pharmacy_phone_format, record.getPhone())
        );
        binding.tvDialogUserRole.setText(record.getRole().getLabelRes());
        binding.tvDialogUserOrders.setText(
                getString(R.string.admin_user_orders_format, record.getTotalOrders())
        );

        binding.tvDialogUserStatus.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvDialogUserStatus,
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), status.getBadgeColorRes()))
        );

        boolean isActive = status == AccountStatus.ACTIVE;
        binding.btnDialogUserAction.setText(
                isActive ? R.string.admin_user_suspend : R.string.admin_user_activate
        );
        int buttonColor = ContextCompat.getColor(
                requireContext(),
                isActive ? R.color.error : R.color.primary
        );
        binding.btnDialogUserAction.setBackgroundTintList(ColorStateList.valueOf(buttonColor));
    }

    private void setupAction(
            @NonNull DialogAdminUserActionBinding binding,
            @NonNull AdminUserRecord record
    ) {
        GlassMotionHelper.attachSpringPress(binding.btnDialogUserAction);
        binding.btnDialogUserAction.setOnClickListener(v -> {
            boolean isActive = record.getStatus() == AccountStatus.ACTIVE;
            AccountStatus targetStatus = isActive ? AccountStatus.SUSPENDED : AccountStatus.ACTIVE;
            int titleRes = isActive
                    ? R.string.admin_user_confirm_suspend_title
                    : R.string.admin_user_confirm_activate_title;
            int msgRes = isActive
                    ? R.string.admin_user_confirm_suspend_msg
                    : R.string.admin_user_confirm_activate_msg;

            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(titleRes)
                    .setMessage(getString(msgRes, record.getFullName()))
                    .setNegativeButton(R.string.admin_user_cancel, null)
                    .setPositiveButton(R.string.admin_user_confirm, (d, which) -> {
                        if (actionListener != null) {
                            actionListener.onStatusChangeConfirmed(record, targetStatus);
                        }
                        dismiss();
                    })
                    .show();
        });
    }
}
