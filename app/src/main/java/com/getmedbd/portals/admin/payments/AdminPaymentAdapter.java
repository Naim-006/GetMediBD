package com.getmedbd.portals.admin.payments;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ItemAdminPaymentBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminPaymentRecord;
import com.getmedbd.portals.admin.model.PaymentStatus;

/**
 * RecyclerView adapter for {@link AdminPaymentRecord} items in the Payments tab.
 */
public class AdminPaymentAdapter
        extends BaseAdminAdapter<AdminPaymentRecord, ItemAdminPaymentBinding> {

    public AdminPaymentAdapter(
            @NonNull OnAdminItemClickListener<AdminPaymentRecord> itemClickListener
    ) {
        super(itemClickListener);
    }

    @NonNull
    @Override
    protected ItemAdminPaymentBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminPaymentBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminPaymentBinding binding,
            @NonNull AdminPaymentRecord item
    ) {
        Context context = binding.getRoot().getContext();
        PaymentStatus status = item.getPaymentStatus();

        binding.tvPaymentTxnCode.setText(
                item.getTransactionCode() + " • " + item.getOrderCode()
        );
        binding.tvPaymentParties.setText(context.getString(
                R.string.admin_order_customer_pharmacy_format,
                item.getCustomerName(),
                item.getPharmacyName()
        ));
        binding.tvPaymentMethod.setText(item.getPaymentMethod().getLabelRes());
        binding.tvPaymentGrossAmount.setText(CurrencyUtils.formatBdtExact(item.getGrossAmount()));

        String feeAndNet = context.getString(
                R.string.admin_payment_commission_format,
                item.getCommissionRatePercent(),
                CurrencyUtils.formatBdtExact(item.getCommissionAmount())
        ) + " • " + context.getString(
                R.string.admin_payment_net_format,
                CurrencyUtils.formatBdtExact(item.getNetPayoutAmount())
        );
        binding.tvPaymentCommissionNet.setText(feeAndNet);

        binding.tvPaymentStatusBadge.setText(status.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvPaymentStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, status.getBadgeColorRes()))
        );
    }
}
