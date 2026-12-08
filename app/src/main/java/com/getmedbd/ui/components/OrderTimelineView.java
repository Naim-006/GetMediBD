package com.getmedbd.ui.components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import com.getmedbd.R;
import java.util.Arrays;
import java.util.List;

/**
 * Clean vertical animated delivery stage timeline for Order Details & Live Tracking:
 * Order Placed -> Pharmacy Confirmed -> Packed -> Rider Picked Up -> Delivered
 */
public class OrderTimelineView extends View {

    private final List<String> stages = Arrays.asList(
            "Order Placed",
            "Pharmacy Confirmed",
            "Packed & Sealed",
            "Rider Picked Up",
            "Delivered"
    );

    private int activeStepIndex = 1;
    private final Paint lineBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lineActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeInactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titleActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titleInactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public OrderTimelineView(@NonNull Context context) {
        this(context, null);
    }

    public OrderTimelineView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public OrderTimelineView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        float d = getResources().getDisplayMetrics().density;

        int accent = ContextCompat.getColor(context, R.color.gm_success);
        int muted = ContextCompat.getColor(context, R.color.gm_border);
        int textPri = ContextCompat.getColor(context, R.color.gm_text_primary);
        int textSec = ContextCompat.getColor(context, R.color.gm_text_secondary);

        lineBgPaint.setColor(muted);
        lineBgPaint.setStrokeWidth(2.5f * d);
        lineActivePaint.setColor(accent);
        lineActivePaint.setStrokeWidth(3f * d);

        nodeActivePaint.setColor(accent);
        nodeGlowPaint.setColor((accent & 0x00FFFFFF) | 0x33000000);
        nodeInactivePaint.setColor(muted);

        Typeface sansSemi = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_semibold);
        Typeface sansReg = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_regular);

        titleActivePaint.setColor(textPri);
        titleActivePaint.setTextSize(13.5f * getResources().getDisplayMetrics().scaledDensity);
        if (sansSemi != null) titleActivePaint.setTypeface(sansSemi);

        titleInactivePaint.setColor(textSec);
        titleInactivePaint.setTextSize(13f * getResources().getDisplayMetrics().scaledDensity);
        if (sansReg != null) titleInactivePaint.setTypeface(sansReg);

        subPaint.setColor(textSec);
        subPaint.setTextSize(11f * getResources().getDisplayMetrics().scaledDensity);
        if (sansReg != null) subPaint.setTypeface(sansReg);
    }

    public void setStatus(@Nullable String status) {
        if (status == null) {
            activeStepIndex = 0;
        } else {
            switch (status) {
                case "Delivered":
                    activeStepIndex = 4;
                    break;
                case "Picked Up":
                    activeStepIndex = 3;
                    break;
                case "Ready for Rider":
                case "Packing":
                    activeStepIndex = 2;
                    break;
                case "New Order":
                    activeStepIndex = 1;
                    break;
                case "Pending Rx":
                default:
                    activeStepIndex = 0;
                    break;
            }
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int d = Math.round(getResources().getDisplayMetrics().density);
        int desiredH = stages.size() * 48 * d;
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), resolveSize(desiredH, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float d = getResources().getDisplayMetrics().density;
        float cx = 18f * d;
        float rowH = (float) getHeight() / stages.size();

        for (int i = 0; i < stages.size(); i++) {
            float cy = rowH * i + rowH * 0.42f;
            if (i < stages.size() - 1) {
                float nextY = rowH * (i + 1) + rowH * 0.42f;
                canvas.drawLine(cx, cy, cx, nextY, i < activeStepIndex ? lineActivePaint : lineBgPaint);
            }

            boolean reached = i <= activeStepIndex;
            boolean current = i == activeStepIndex;
            if (current) {
                canvas.drawCircle(cx, cy, 11f * d, nodeGlowPaint);
            }
            canvas.drawCircle(cx, cy, (reached ? 6f : 4.5f) * d, reached ? nodeActivePaint : nodeInactivePaint);

            float tx = 40f * d;
            canvas.drawText(stages.get(i), tx, cy + 4f * d, reached ? titleActivePaint : titleInactivePaint);
            String note = current ? "In progress · Live pharmacy sync" : (reached ? "Completed" : "Pending");
            canvas.drawText(note, tx, cy + 20f * d, subPaint);
        }
    }
}
