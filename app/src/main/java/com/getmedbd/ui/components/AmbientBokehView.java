package com.getmedbd.ui.components;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;

/**
 * Slow-drifting organic botanical emerald bokeh orbs rendered behind frosted glass surfaces
 * so BlurView visibly refracts depth as the user scrolls.
 */
public class AmbientBokehView extends View {

    private final Paint orbPaintA = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint orbPaintB = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint orbPaintC = new Paint(Paint.ANTI_ALIAS_FLAG);
    private ValueAnimator driftAnimator;
    private float phase = 0f;
    private int lastW = 0;
    private int lastH = 0;

    public AmbientBokehView(Context context) {
        this(context, null);
    }

    public AmbientBokehView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public AmbientBokehView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setWillNotDraw(false);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        startDrift();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (driftAnimator != null) {
            driftAnimator.cancel();
            driftAnimator = null;
        }
        super.onDetachedFromWindow();
    }

    private void startDrift() {
        if (!com.getmedbd.core.theme.ThemeManager.isDarkBotanical(getContext())) {
            setVisibility(View.GONE);
            return;
        }
        setVisibility(View.VISIBLE);
        if (driftAnimator != null) return;
        driftAnimator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
        driftAnimator.setDuration(18000L);
        driftAnimator.setRepeatCount(ValueAnimator.INFINITE);
        driftAnimator.setInterpolator(new LinearInterpolator());
        driftAnimator.addUpdateListener(anim -> {
            phase = (float) anim.getAnimatedValue();
            invalidate();
        });
        driftAnimator.start();
    }

    private void rebuildShaders(int w, int h) {
        if (w <= 0 || h <= 0) return;
        lastW = w;
        lastH = h;
        int cA = ContextCompat.getColor(getContext(), R.color.gm_orb_primary);
        int cB = ContextCompat.getColor(getContext(), R.color.gm_orb_secondary);
        int cC = ContextCompat.getColor(getContext(), R.color.gm_orb_tertiary);

        float rA = w * 0.58f;
        float rB = w * 0.52f;
        float rC = w * 0.62f;

        orbPaintA.setShader(new RadialGradient(0f, 0f, rA, new int[]{cA, 0x00000000}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        orbPaintB.setShader(new RadialGradient(0f, 0f, rB, new int[]{cB, 0x00000000}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
        orbPaintC.setShader(new RadialGradient(0f, 0f, rC, new int[]{cC, 0x00000000}, new float[]{0f, 1f}, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        rebuildShaders(w, h);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;
        if (w != lastW || h != lastH) {
            rebuildShaders(w, h);
        }

        float dxA = (float) Math.sin(phase) * (w * 0.08f);
        float dyA = (float) Math.cos(phase) * (h * 0.04f);
        canvas.save();
        canvas.translate(w * 0.14f + dxA, h * 0.11f + dyA);
        canvas.drawCircle(0f, 0f, w * 0.58f, orbPaintA);
        canvas.restore();

        float dxB = (float) Math.cos(phase * 0.8f) * (w * 0.09f);
        float dyB = (float) Math.sin(phase * 0.8f) * (h * 0.05f);
        canvas.save();
        canvas.translate(w * 0.88f + dxB, h * 0.44f + dyB);
        canvas.drawCircle(0f, 0f, w * 0.52f, orbPaintB);
        canvas.restore();

        float dxC = (float) Math.sin(phase + 2.0f) * (w * 0.07f);
        float dyC = (float) Math.cos(phase + 1.2f) * (h * 0.04f);
        canvas.save();
        canvas.translate(w * 0.25f + dxC, h * 0.86f + dyC);
        canvas.drawCircle(0f, 0f, w * 0.62f, orbPaintC);
        canvas.restore();
    }
}
