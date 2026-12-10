package com.getmedbd.ui.components;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import eightbitlab.com.blurview.BlurAlgorithm;
import eightbitlab.com.blurview.BlurView;
import eightbitlab.com.blurview.RenderEffectBlur;
import eightbitlab.com.blurview.RenderScriptBlur;

/**
 * Centralized glassmorphism, spring physics, levitation, blur, and inset helper.
 */
public final class GlassMotionHelper {

    private GlassMotionHelper() {}

    /**
     * Attaches tactile SpringAnimation scale press (0.96f bounce) with haptic feedback.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachSpringPress(@NonNull View view) {
        final SpringAnimation scaleX = new SpringAnimation(view, DynamicAnimation.SCALE_X, 1f);
        final SpringAnimation scaleY = new SpringAnimation(view, DynamicAnimation.SCALE_Y, 1f);

        SpringForce downForce = new SpringForce(0.96f)
                .setStiffness(SpringForce.STIFFNESS_MEDIUM)
                .setDampingRatio(SpringForce.DAMPING_RATIO_NO_BOUNCY);
        SpringForce upForce = new SpringForce(1f)
                .setStiffness(SpringForce.STIFFNESS_LOW)
                .setDampingRatio(SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY);

        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    scaleX.setSpring(downForce).animateToFinalPosition(0.96f);
                    scaleY.setSpring(downForce).animateToFinalPosition(0.96f);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    scaleX.setSpring(upForce).animateToFinalPosition(1f);
                    scaleY.setSpring(upForce).animateToFinalPosition(1f);
                    break;
            }
            return false;
        });
    }

    /**
     * Spring pop animation used on cart badges and wishlist hearts.
     */
    public static void popScale(@NonNull View view) {
        view.setScaleX(0.75f);
        view.setScaleY(0.75f);
        SpringForce force = new SpringForce(1f)
                .setStiffness(SpringForce.STIFFNESS_MEDIUM)
                .setDampingRatio(0.45f);
        new SpringAnimation(view, DynamicAnimation.SCALE_X, 1f).setSpring(force).start();
        new SpringAnimation(view, DynamicAnimation.SCALE_Y, 1f).setSpring(force).start();
    }

    /**
     * Zero-gravity floating levitation (±6dp, 3200ms, infinite reverse).
     */
    @NonNull
    public static ObjectAnimator startLevitation(@NonNull View view) {
        float dp6 = 6f * view.getResources().getDisplayMetrics().density;
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, View.TRANSLATION_Y, -dp6, dp6);
        animator.setDuration(3200L);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.start();
        return animator;
    }

    /**
     * Smooth upward fade-and-glide reveal animation for cards, banners, and sections.
     */
    public static void animateEntrance(@NonNull View view, int index) {
        float offsetPx = 14f * view.getResources().getDisplayMetrics().density;
        view.setAlpha(0f);
        view.setTranslationY(offsetPx);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(Math.min(index * 45L, 260L))
                .setDuration(320L)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
    }

    /**
     * Staggers entrance animations across all visible children in a container.
     */
    public static void staggerChildren(@NonNull ViewGroup container) {
        int count = container.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = container.getChildAt(i);
            if (child.getVisibility() == View.VISIBLE) {
                animateEntrance(child, i);
            }
        }
    }

    /**
     * Smooth Rx OCR vertical scan beam animation mirroring TSX `animate-scan`.
     */
    @NonNull
    public static ObjectAnimator startScanSweep(@NonNull View beamView, float travelDp) {
        float px = travelDp * beamView.getResources().getDisplayMetrics().density;
        beamView.setTranslationY(0f);
        ObjectAnimator animator = ObjectAnimator.ofFloat(beamView, View.TRANSLATION_Y, 0f, px);
        animator.setDuration(1400L);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setRepeatMode(ValueAnimator.REVERSE);
        animator.start();
        return animator;
    }

    /**
     * Configures real-time frosted glass blur in both Light Clinical Glass and Dark Botanical Glass
     * using RenderEffectBlur (API 31+) with RenderScriptBlur fallback for API 24-30.
     */
    public static void setupBlur(
            @NonNull BlurView blurView,
            @NonNull ViewGroup rootContainer,
            @Nullable Activity activity,
            float radiusDp
    ) {
        blurView.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        blurView.setClipToOutline(true);

        boolean darkMode = com.getmedbd.core.theme.ThemeManager.isDarkBotanical(blurView.getContext());
        float effectiveRadius = darkMode ? Math.min(25f, Math.max(8f, radiusDp)) : Math.min(18f, Math.max(8f, radiusDp * 0.7f));
        blurView.setBlurEnabled(true);

        BlurAlgorithm algorithm;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            algorithm = new RenderEffectBlur();
        } else {
            algorithm = new RenderScriptBlur(blurView.getContext());
        }

        Drawable windowBg = activity != null ? activity.getWindow().getDecorView().getBackground() : null;
        if (windowBg != null) {
            blurView.setupWith(rootContainer, algorithm)
                    .setFrameClearDrawable(windowBg)
                    .setBlurRadius(effectiveRadius);
        } else {
            blurView.setupWith(rootContainer, algorithm)
                    .setBlurRadius(effectiveRadius);
        }
    }

    public static void applyTopStatusInsets(@NonNull View view, int extraTopDp) {
        final int baseTop = view.getPaddingTop();
        final int extraPx = Math.round(extraTopDp * view.getResources().getDisplayMetrics().density);
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(v.getPaddingLeft(), baseTop + sys.top + extraPx, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }

    public static void applyBottomDockInsets(@NonNull View view, int extraBottomDp) {
        final int baseBottom = view.getPaddingBottom();
        final int extraPx = Math.round(extraBottomDp * view.getResources().getDisplayMetrics().density);
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottom + sys.bottom + extraPx);
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }

    public static void applyBottomNavInsets(@NonNull View view, int extraBottomDp) {
        final ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        final int baseBottom = lp != null ? lp.bottomMargin : 0;
        final int extraPx = Math.round(extraBottomDp * view.getResources().getDisplayMetrics().density);
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets sys = insets.getInsets(WindowInsetsCompat.Type.navigationBars());
            ViewGroup.LayoutParams raw = v.getLayoutParams();
            if (raw instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) raw;
                mlp.bottomMargin = baseBottom + sys.bottom + extraPx;
                v.setLayoutParams(mlp);
            }
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }
}
