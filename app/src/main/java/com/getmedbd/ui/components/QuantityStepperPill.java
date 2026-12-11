package com.getmedbd.ui.components;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.R;
import java.util.Locale;

/**
 * Reusable pill quantity stepper (- 01 +) with tactile spring bounce.
 */
public class QuantityStepperPill extends LinearLayout {

    public interface OnQuantityChangeListener {
        void onQuantityChanged(int newQuantity);
    }

    private final ImageButton btnMinus;
    private final ImageButton btnPlus;
    private final TextView tvQty;
    private int quantity = 1;
    private int minQuantity = 1;
    private OnQuantityChangeListener listener;

    public QuantityStepperPill(@NonNull Context context) {
        this(context, null);
    }

    public QuantityStepperPill(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public QuantityStepperPill(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(HORIZONTAL);
        setBackgroundResource(R.drawable.bg_pill_glass);
        LayoutInflater.from(context).inflate(R.layout.view_quantity_stepper, this, true);

        btnMinus = findViewById(R.id.btnStepperMinus);
        btnPlus = findViewById(R.id.btnStepperPlus);
        tvQty = findViewById(R.id.tvStepperQty);

        GlassMotionHelper.attachSpringPress(btnMinus);
        GlassMotionHelper.attachSpringPress(btnPlus);

        btnMinus.setOnClickListener(v -> {
            if (quantity > minQuantity) {
                setQuantity(quantity - 1);
                GlassMotionHelper.popScale(tvQty);
                if (listener != null) listener.onQuantityChanged(quantity);
            }
        });

        btnPlus.setOnClickListener(v -> {
            if (quantity < 99) {
                setQuantity(quantity + 1);
                GlassMotionHelper.popScale(tvQty);
                if (listener != null) listener.onQuantityChanged(quantity);
            }
        });

        render();
    }

    public void setMinQuantity(int minQuantity) {
        this.minQuantity = Math.max(0, minQuantity);
    }

    public void setQuantity(int qty) {
        this.quantity = Math.max(minQuantity, qty);
        render();
    }

    public int getQuantity() {
        return quantity;
    }

    public void setOnQuantityChangeListener(@Nullable OnQuantityChangeListener listener) {
        this.listener = listener;
    }

    private void render() {
        tvQty.setText(String.format(Locale.US, "%02d", quantity));
    }
}
