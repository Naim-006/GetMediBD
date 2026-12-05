package com.getmedbd.portals.admin.medicines;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.databinding.ItemAdminMedicineBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminMedicineRecord;

/**
 * RecyclerView adapter for {@link AdminMedicineRecord} items in the Medicine Catalog tab.
 */
public class AdminMedicineAdapter
        extends BaseAdminAdapter<AdminMedicineRecord, ItemAdminMedicineBinding> {

    /**
     * Action listener interface for Edit and Delete buttons on medicine cards.
     */
    public interface OnMedicineActionListener extends OnAdminItemClickListener<AdminMedicineRecord> {
        void onEditMedicine(@NonNull AdminMedicineRecord medicine);
        void onDeleteMedicine(@NonNull AdminMedicineRecord medicine);
    }

    @NonNull
    private final OnMedicineActionListener actionListener;

    public AdminMedicineAdapter(@NonNull OnMedicineActionListener actionListener) {
        super(actionListener);
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    protected ItemAdminMedicineBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminMedicineBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminMedicineBinding binding,
            @NonNull AdminMedicineRecord item
    ) {
        Context context = binding.getRoot().getContext();

        binding.tvMedicineBrandName.setText(item.getBrandName());
        binding.tvMedicineGenericStrength.setText(context.getString(
                R.string.admin_generic_strength_format,
                item.getGenericName(),
                item.getStrength()
        ));
        binding.tvMedicinePrice.setText(
                context.getString(R.string.admin_price_bdt_format, item.getUnitPrice())
        );

        binding.tvMedicineDosageBadge.setText(item.getDosageForm().getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvMedicineDosageBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, R.color.info))
        );

        boolean rx = item.isPrescriptionRequired();
        binding.tvMedicineRxBadge.setText(rx ? R.string.admin_rx_badge : R.string.admin_otc_badge);
        int rxColor = ContextCompat.getColor(context, rx ? R.color.accent : R.color.primary);
        ViewCompat.setBackgroundTintList(
                binding.tvMedicineRxBadge,
                ColorStateList.valueOf(rxColor)
        );

        binding.btnEditMedicine.setOnClickListener(v -> actionListener.onEditMedicine(item));
        binding.btnDeleteMedicine.setOnClickListener(v -> actionListener.onDeleteMedicine(item));
    }
}
