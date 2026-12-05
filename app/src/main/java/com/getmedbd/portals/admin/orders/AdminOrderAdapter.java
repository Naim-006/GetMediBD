package com.getmedbd.portals.admin.orders;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.databinding.ItemAdminOrderBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminOrderRecord;
import com.getmedbd.portals.admin.model.OrderStatus;

/**
 * RecyclerView adapter for {@link AdminOrderRecord} items in Order Monitoring.
 */
public class AdminOrderAdapter extends BaseAdminAdapter<AdminOrderRecord, ItemAdminOrderBinding> {

    public AdminOrderAdapter(@NonNull OnAdminItemClickListener<AdminOrderRecord> itemClickListener) {
        super(itemClickListener);
    }

    @NonNull
    @Override
    protected ItemAdminOrderBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminOrderBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminOrderBinding binding,
            @NonNull AdminOrderRecord item
    ) {
        Context context = binding.getRoot().getContext();
        OrderStatus status = item.getOrderStatus();

        binding.tvOrderCode.setText(item.getOrderCode());
        binding.tvOrderCustomerPharmacy.setText(context.getString(
                R.string.admin_order_customer_pharmacy_format,
                item.getCustomerName(),
                item.getPharmacyName()
        ));
        binding.tvOrderItemCount.setText(
                context.getString(R.string.admin_order_items_format, item.getItemCount())
        );
        binding.tvOrderPaymentMethod.setText(item.getPaymentMethod().getLabelRes());
        binding.tvOrderTotalAmount.setText(
                context.getString(R.string.admin_price_bdt_format, item.getTotalAmount())
        );

        binding.tvOrderRxTag.setVisibility(
                item.isPrescriptionAttached() ? View.VISIBLE : View.GONE
        );
        if (item.isPrescriptionAttached()) {
            ViewCompat.setBackgroundTintList(
                    binding.tvOrderRxTag,
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.accent))
            );
        }

        binding.tvOrderStatusBadge.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvOrderStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, status.getBadgeColorRes()))
        );
    }
}
