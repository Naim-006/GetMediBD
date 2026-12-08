package com.getmedbd.portals.admin.reports;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import com.getmedbd.databinding.ItemAdminReportBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminReportDefinition;

/**
 * RecyclerView adapter for selectable {@link AdminReportDefinition} cards in the Reports tab.
 */
public class AdminReportAdapter
        extends BaseAdminAdapter<AdminReportDefinition, ItemAdminReportBinding> {

    public AdminReportAdapter(
            @NonNull OnAdminItemClickListener<AdminReportDefinition> itemClickListener
    ) {
        super(itemClickListener);
    }

    @NonNull
    @Override
    protected ItemAdminReportBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminReportBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminReportBinding binding,
            @NonNull AdminReportDefinition item
    ) {
        binding.tvReportTitle.setText(item.getTitleRes());
        binding.tvReportDescription.setText(item.getDescriptionRes());
    }
}
