package com.getmedbd.portals.superintendent.dashboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Simple donut chart for the SuperAdmin dashboard (Order Statistics).
 * Responsible: Asha (252-15-179)
 */
public class DonutChartView extends View {

    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();

    // Dummy data. Real numbers will come from the database later.
    private float[] values = {70f, 18f, 12f};
    private int[] colors = {
            Color.parseColor("#14B88A"),
            Color.parseColor("#F5B02E"),
            Color.parseColor("#F0525C")
    };
    private String centerTitle = "48.7K";
    private String centerSub = "Total Orders";

    public DonutChartView(Context context) {
        super(context);
        init();
    }

    public DonutChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public DonutChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        titlePaint.setColor(Color.parseColor("#111111"));
        titlePaint.setTextAlign(Paint.Align.CENTER);
        titlePaint.setFakeBoldText(true);

        subPaint.setColor(Color.parseColor("#5F6B66"));
        subPaint.setTextAlign(Paint.Align.CENTER);
    }

    /**
     * Change the chart data. values and colors must have the same length.
     */
    public void setData(float[] values, int[] colors, String centerTitle, String centerSub) {
        if (values == null || colors == null || values.length != colors.length) {
            return;
        }
        this.values = values;
        this.colors = colors;
        this.centerTitle = centerTitle;
        this.centerSub = centerSub;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float d = getResources().getDisplayMetrics().density;
        float stroke = 22f * d;
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float size = Math.min(getWidth(), getHeight());
        float radius = size / 2f - stroke / 2f - 4f * d;
        if (radius <= 0) {
            return;
        }

        float total = 0f;
        for (float v : values) {
            total += v;
        }
        if (total <= 0f) {
            return;
        }

        oval.set(cx - radius, cy - radius, cx + radius, cy + radius);
        arcPaint.setStrokeWidth(stroke);

        float start = -90f;
        for (int i = 0; i < values.length; i++) {
            float sweep = values[i] / total * 360f;
            arcPaint.setColor(colors[i]);
            canvas.drawArc(oval, start, sweep, false, arcPaint);
            start += sweep;
        }

        titlePaint.setTextSize(24f * d);
        subPaint.setTextSize(12f * d);
        canvas.drawText(centerTitle, cx, cy, titlePaint);
        canvas.drawText(centerSub, cx, cy + 18f * d, subPaint);
    }
}
