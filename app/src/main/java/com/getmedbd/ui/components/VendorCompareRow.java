package com.getmedbd.ui.components;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.R;
import java.util.Locale;

/**
 * Reusable Pharmacy / Vendor comparison row for Medicine Details.
 */
public class VendorCompareRow extends FrameLayout {

    private final LinearLayout root;
    private final TextView tvName;
    private final TextView tvEta;
    private final TextView tvBranchStock;
    private final TextView tvPrice;

    public VendorCompareRow(@NonNull Context context) {
        this(context, null);
    }

    public VendorCompareRow(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public VendorCompareRow(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        LayoutInflater.from(context).inflate(R.layout.view_vendor_compare_row, this, true);
        root = findViewById(R.id.vendorCompareRoot);
        tvName = findViewById(R.id.tvCompareVendorName);
        tvEta = findViewById(R.id.tvCompareEta);
        tvBranchStock = findViewById(R.id.tvCompareBranchStock);
        tvPrice = findViewById(R.id.tvComparePrice);
        GlassMotionHelper.attachSpringPress(this);
    }

    public void bind(
            @NonNull String pharmacyName,
            @NonNull String branchAndNote,
            @NonNull String eta,
            double price,
            boolean selected,
            @NonNull OnClickListener onSelect
    ) {
        tvName.setText(pharmacyName);
        tvEta.setText(eta);
        tvBranchStock.setText(branchAndNote);
        tvPrice.setText(String.format(Locale.US, "৳%.0f", price));
        root.setBackgroundResource(selected ? R.drawable.bg_glass_card_selected : R.drawable.bg_glass_subtle);
        setOnClickListener(onSelect);
    }
}
