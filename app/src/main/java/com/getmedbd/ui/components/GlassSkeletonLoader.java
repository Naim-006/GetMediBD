package com.getmedbd.ui.components;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.R;

/**
 * Shimmering frosted glass skeleton loader shown while data loads.
 */
public class GlassSkeletonLoader extends FrameLayout {

    private ObjectAnimator shimmerAnimator;

    public GlassSkeletonLoader(@NonNull Context context) {
        this(context, null);
    }

    public GlassSkeletonLoader(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GlassSkeletonLoader(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        LayoutInflater.from(context).inflate(R.layout.view_glass_skeleton, this, true);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getVisibility() == View.VISIBLE) {
            startPulse();
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        stopPulse();
        super.onDetachedFromWindow();
    }

    public void startPulse() {
        if (shimmerAnimator != null) return;
        shimmerAnimator = ObjectAnimator.ofFloat(this, View.ALPHA, 0.45f, 0.92f);
        shimmerAnimator.setDuration(950L);
        shimmerAnimator.setRepeatCount(ValueAnimator.INFINITE);
        shimmerAnimator.setRepeatMode(ValueAnimator.REVERSE);
        shimmerAnimator.start();
    }

    public void stopPulse() {
        if (shimmerAnimator != null) {
            shimmerAnimator.cancel();
            shimmerAnimator = null;
        }
        setAlpha(1f);
    }
}
