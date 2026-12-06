package com.getmedbd.portals.superintendent.dashboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Simple bar chart for the SuperAdmin dashboard (Revenue Chart).
 * Two bars per month, values are in lakh (L).
 * Responsible: Asha (252-15-179)
 */
public class BarChartView extends View {

    private final Paint lightPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint darkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();

    // Dummy data. Real numbers will come from the database later.
    private String[] labels = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    private float[] light = {5f, 6.5f, 8f, 7f, 9f, 10f, 9.5f, 11f, 8.5f, 12f, 10.5f, 13f};
    private float[] dark = {7f, 8.5f, 10f, 9f, 11.5f, 12.5f, 12f, 13.5f, 11f, 14.5f, 13f, 15f};

    public BarChartView(Context context) {
        super(context);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BarChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        lightPaint.setStyle(Paint.Style.FILL);
        lightPaint.setColor(Color.parseColor("#2DD4A8"));

        darkPaint.setStyle(Paint.Style.FILL);
        darkPaint.setColor(Color.parseColor("#0FA67F"));

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setColor(Color.parseColor("#D5E2DC"));

        labelPaint.setColor(Color.parseColor("#5F6B66"));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        axisPaint.setColor(Color.parseColor("#5F6B66"));
        axisPaint.setTextAlign(Paint.Align.RIGHT);
    }

    /**
     * Change the chart data. All three arrays must have the same length.
     */
    public void setData(String[] labels, float[] light, float[] dark) {
        if (labels == null || light == null || dark == null
                || labels.length == 0
                || labels.length != light.length
                || labels.length != dark.length) {
            return;
        }
        this.labels = labels;
        this.light = light;
        this.dark = dark;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float d = getResources().getDisplayMetrics().density;
        float leftPad = 36f * d;
        float rightPad = 6f * d;
        float topPad = 8f * d;
        float bottomPad = 24f * d;

        float chartW = getWidth() - leftPad - rightPad;
        float chartH = getHeight() - topPad - bottomPad;
        if (chartW <= 0 || chartH <= 0) {
            return;
        }

        float maxVal = 1f;
        for (int i = 0; i < labels.length; i++) {
            maxVal = Math.max(maxVal, Math.max(light[i], dark[i]));
        }
        float step = maxVal <= 20f ? 5f : 10f;
        int divisions = (int) Math.ceil(maxVal / step);
        float niceMax = divisions * step;

        gridPaint.setStrokeWidth(d);
        axisPaint.setTextSize(11f * d);
        labelPaint.setTextSize(10f * d);

        // grid lines and left side labels (0L, 5L, 10L ...)
        for (int i = 0; i <= divisions; i++) {
            float y = topPad + chartH - chartH * i / divisions;
            canvas.drawLine(leftPad, y, getWidth() - rightPad, y, gridPaint);
            String text = ((int) (i * step)) + "L";
            canvas.drawText(text, leftPad - 6f * d, y + 4f * d, axisPaint);
        }

        // bars
        int n = labels.length;
        float slot = chartW / n;
        float barW = Math.min(slot * 0.32f, 14f * d);
        for (int i = 0; i < n; i++) {
            float xCenter = leftPad + slot * (i + 0.5f);
            float bottom = topPad + chartH;

            float hLight = chartH * light[i] / niceMax;
            bar.set(xCenter - barW, bottom - hLight, xCenter, bottom);
            canvas.drawRoundRect(bar, 2f * d, 2f * d, lightPaint);

            float hDark = chartH * dark[i] / niceMax;
            bar.set(xCenter, bottom - hDark, xCenter + barW, bottom);
            canvas.drawRoundRect(bar, 2f * d, 2f * d, darkPaint);

            canvas.drawText(labels[i], xCenter, getHeight() - 6f * d, labelPaint);
        }
    }
}
