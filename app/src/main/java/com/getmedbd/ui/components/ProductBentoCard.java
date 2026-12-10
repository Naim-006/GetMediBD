package com.getmedbd.ui.components;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.R;
import com.getmedbd.db.models.Medicine;
import java.util.Locale;

/**
 * Reusable Asymmetric Bento 3D product card with spring press & quick-add button.
 */
public class ProductBentoCard extends FrameLayout {

    private final TextView tvBadge;
    private final ImageView ivColdChain;
    private final ImageView ivRender;
    private final TextView tvTitle;
    private final TextView tvMeta;
    private final TextView tvPrice;
    private final TextView tvVendors;
    private final ImageButton btnAdd;

    public ProductBentoCard(@NonNull Context context) {
        this(context, null);
    }

    public ProductBentoCard(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ProductBentoCard(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        LayoutInflater.from(context).inflate(R.layout.view_product_bento_card, this, true);
        tvBadge = findViewById(R.id.tvBentoBadge);
        ivColdChain = findViewById(R.id.ivBentoColdChain);
        ivRender = findViewById(R.id.ivBentoRender);
        tvTitle = findViewById(R.id.tvBentoTitle);
        tvMeta = findViewById(R.id.tvBentoMeta);
        tvPrice = findViewById(R.id.tvBentoPrice);
        tvVendors = findViewById(R.id.tvBentoVendors);
        btnAdd = findViewById(R.id.btnBentoAdd);
        GlassMotionHelper.attachSpringPress(this);
        GlassMotionHelper.attachSpringPress(btnAdd);
    }

    public void bind(@NonNull Medicine med, @NonNull OnClickListener onOpen, @NonNull OnClickListener onQuickAdd) {
        if (med.isRxRequired()) {
            tvBadge.setVisibility(View.VISIBLE);
            tvBadge.setText("Rx");
        } else {
            tvBadge.setVisibility(View.GONE);
        }
        ivColdChain.setVisibility(med.isColdChain() ? View.VISIBLE : View.GONE);
        ivRender.setImageBitmap(Product3DSnapshotCache.getRender(
                getContext(),
                med.getId(),
                med.getModelType(),
                med.getName(),
                med.getStrength(),
                med.getLabelTheme()
        ));
        tvTitle.setText(med.getName());
        tvMeta.setText(med.getGenericName() != null && !med.getGenericName().isEmpty()
                ? med.getGenericName() + " · " + med.getStrength()
                : med.getStrength());
        tvPrice.setText(String.format(Locale.US, "৳%.0f", med.getBestPrice()));
        int stores = med.getOffers() != null ? med.getOffers().size() : 1;
        tvVendors.setText(String.format(Locale.US, "%d %s", stores, stores == 1 ? "pharmacy" : "pharmacies"));
        setOnClickListener(onOpen);
        btnAdd.setOnClickListener(v -> {
            GlassMotionHelper.popScale(btnAdd);
            onQuickAdd.onClick(v);
        });
    }
}
