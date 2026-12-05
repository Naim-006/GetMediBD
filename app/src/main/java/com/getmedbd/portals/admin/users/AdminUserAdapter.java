package com.getmedbd.portals.admin.users;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.databinding.ItemAdminUserBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AccountStatus;
import com.getmedbd.portals.admin.model.AdminUserRecord;

/**
 * Adapter for displaying {@link AdminUserRecord} items in the User Management list.
 */
public class AdminUserAdapter extends BaseAdminAdapter<AdminUserRecord, ItemAdminUserBinding> {

    public AdminUserAdapter(@NonNull OnAdminItemClickListener<AdminUserRecord> itemClickListener) {
        super(itemClickListener);
    }

    @NonNull
    @Override
    protected ItemAdminUserBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminUserBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminUserBinding binding,
            @NonNull AdminUserRecord item
    ) {
        Context context = binding.getRoot().getContext();
        AccountStatus status = item.getStatus();

        binding.tvUserAvatarInitial.setText(item.getAvatarInitial());
        binding.tvUserName.setText(item.getFullName());
        binding.tvUserEmail.setText(item.getEmail());
        binding.tvUserRoleTag.setText(item.getRole().getLabelRes());

        binding.tvUserStatusPill.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvUserStatusPill,
                ColorStateList.valueOf(ContextCompat.getColor(context, status.getBadgeColorRes()))
        );
    }
}
