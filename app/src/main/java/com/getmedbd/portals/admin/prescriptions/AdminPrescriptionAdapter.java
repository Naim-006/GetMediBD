package com.getmedbd.portals.admin.prescriptions;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.databinding.ItemAdminPrescriptionBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminPrescriptionRecord;
import com.getmedbd.portals.admin.model.OcrSource;
import com.getmedbd.portals.admin.model.PrescriptionReviewStatus;

import java.util.Locale;

/**
 * RecyclerView adapter for {@link AdminPrescriptionRecord} items in Prescription Monitoring.
 */
public class AdminPrescriptionAdapter
        extends BaseAdminAdapter<AdminPrescriptionRecord, ItemAdminPrescriptionBinding> {

    public AdminPrescriptionAdapter(
            @NonNull OnAdminItemClickListener<AdminPrescriptionRecord> itemClickListener
    ) {
        super(itemClickListener);
    }

    @NonNull
    @Override
    protected ItemAdminPrescriptionBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminPrescriptionBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminPrescriptionBinding binding,
            @NonNull AdminPrescriptionRecord item
    ) {
        Context context = binding.getRoot().getContext();
        PrescriptionReviewStatus reviewStatus = item.getReviewStatus();
        OcrSource ocrSource = item.getOcrSource();

        binding.tvRxCode.setText(item.getPrescriptionCode());
        binding.tvRxCustomerName.setText(item.getCustomerName());

        binding.tvRxStatusBadge.setText(reviewStatus.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvRxStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, reviewStatus.getBadgeColorRes()))
        );

        binding.tvRxOcrSourceBadge.setText(ocrSource.getLabelRes());
        ViewCompat.setBackgroundTintList(
                binding.tvRxOcrSourceBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, ocrSource.getBadgeColorRes()))
        );

        binding.tvRxConfidencePill.setText(String.format(
                Locale.US,
                context.getString(R.string.admin_rx_confidence_format),
                item.getOcrConfidencePercent()
        ));
        int confidenceColor = ContextCompat.getColor(
                context,
                item.isLowConfidence() ? R.color.error : R.color.success
        );
        ViewCompat.setBackgroundTintList(
                binding.tvRxConfidencePill,
                ColorStateList.valueOf(confidenceColor)
        );
    }
}
