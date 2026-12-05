package com.getmedbd.portals.admin.medicines;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.databinding.ItemAdminCategoryBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminCategoryRecord;

/**
 * RecyclerView adapter for {@link AdminCategoryRecord} items in the Categories tab.
 */
public class AdminCategoryAdapter
        extends BaseAdminAdapter<AdminCategoryRecord, ItemAdminCategoryBinding> {

    /**
     * Action listener interface for Edit and Delete buttons on category cards.
     */
    public interface OnCategoryActionListener extends OnAdminItemClickListener<AdminCategoryRecord> {
        void onEditCategory(@NonNull AdminCategoryRecord category);
        void onDeleteCategory(@NonNull AdminCategoryRecord category);
    }

    @NonNull
    private final OnCategoryActionListener actionListener;

    public AdminCategoryAdapter(@NonNull OnCategoryActionListener actionListener) {
        super(actionListener);
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    protected ItemAdminCategoryBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminCategoryBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminCategoryBinding binding,
            @NonNull AdminCategoryRecord item
    ) {
        Context context = binding.getRoot().getContext();

        binding.tvCategoryName.setText(item.getName());
        binding.tvCategoryDescription.setText(item.getDescription());
        binding.tvCategoryCount.setText(
                context.getString(R.string.admin_category_count_format, item.getMedicineCount())
        );

        boolean active = item.isActive();
        binding.tvCategoryStatusPill.setText(
                active ? R.string.admin_status_active : R.string.admin_status_inactive
        );
        int statusColor = ContextCompat.getColor(
                context,
                active ? R.color.success : R.color.text_secondary
        );
        ViewCompat.setBackgroundTintList(
                binding.tvCategoryStatusPill,
                ColorStateList.valueOf(statusColor)
        );

        binding.btnEditCategory.setOnClickListener(v -> actionListener.onEditCategory(item));
        binding.btnDeleteCategory.setOnClickListener(v -> actionListener.onDeleteCategory(item));
    }
}
