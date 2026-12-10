package com.getmedbd.ui.components;

import android.app.Activity;
import android.content.Context;
import android.util.AttributeSet;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.R;
import eightbitlab.com.blurview.BlurView;

/**
 * Reusable frosted glass container supporting specular hairline border,
 * optional spring press feedback, and real-time BlurView attachment.
 */
public class GlassCardView extends FrameLayout {

    private BlurView blurView;

    public GlassCardView(@NonNull Context context) {
        this(context, null);
    }

    public GlassCardView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public GlassCardView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setBackgroundResource(R.drawable.bg_glass_card);
        setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        setClipToOutline(true);
    }

    public void enableSpringPress() {
        GlassMotionHelper.attachSpringPress(this);
    }

    /**
     * Attaches an internal BlurView layer beneath child content targeting rootBlurTarget.
     */
    public void attachRealTimeBlur(@NonNull ViewGroup rootBlurTarget, @Nullable Activity activity, float radiusDp) {
        if (blurView == null) {
            blurView = new BlurView(getContext());
            blurView.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
            addView(blurView, 0);
        }
        GlassMotionHelper.setupBlur(blurView, rootBlurTarget, activity, radiusDp);
    }
}
