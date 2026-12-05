package com.getmedbd.portals.admin.pharmacies;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.databinding.ItemAdminPharmacyBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminPharmacyRecord;
import com.getmedbd.portals.admin.model.VerificationStatus;

/**
 * Adapter for displaying {@link AdminPharmacyRecord} items in the Pharmacy Verification list.
 * Inherits {@link androidx.recyclerview.widget.DiffUtil} list handling from {@link BaseAdminAdapter}.
 */
public class AdminPharmacyAdapter
        extends BaseAdminAdapter<AdminPharmacyRecord, ItemAdminPharmacyBinding> {

    /**
     * Action listener interface for pharmacy card buttons.
     */
    public interface OnPharmacyActionListener extends OnAdminItemClickListener<AdminPharmacyRecord> {
        void onQuickApproveClick(@NonNull AdminPharmacyRecord pharmacy);
    }

    @NonNull
    private final OnPharmacyActionListener actionListener;

    public AdminPharmacyAdapter(@NonNull OnPharmacyActionListener actionListener) {
        super(actionListener);
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    protected ItemAdminPharmacyBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminPharmacyBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminPharmacyBinding binding,
            @NonNull AdminPharmacyRecord item
    ) {
        Context context = binding.getRoot().getContext();
        VerificationStatus status = item.getStatus();

        binding.tvPharmacyName.setText(item.getName());
        binding.tvPharmacyLicense.setText(
                context.getString(R.string.admin_pharmacy_license_format, item.getLicenseNumber())
        );
        binding.tvPharmacyAddress.setText(item.getAddress());

        binding.tvPharmacyStatusBadge.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvPharmacyStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, status.getBadgeColorRes()))
        );

        boolean canQuickApprove = status == VerificationStatus.PENDING;
        binding.btnQuickApprove.setVisibility(canQuickApprove ? View.VISIBLE : View.GONE);
        binding.btnQuickApprove.setOnClickListener(v -> actionListener.onQuickApproveClick(item));
        binding.btnReviewPharmacy.setOnClickListener(v -> actionListener.onItemClick(item));
    }
}
