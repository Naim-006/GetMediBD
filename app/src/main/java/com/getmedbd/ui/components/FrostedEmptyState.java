package com.getmedbd.ui.components;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.R;

/**
 * Unified reusable state panel supporting Loading, Empty, and Error + Retry modes across all portals.
 */
public class FrostedEmptyState extends FrameLayout {

    private final ProgressBar pbLoading;
    private final FrameLayout iconFrame;
    private final ImageView ivIcon;
    private final TextView tvTitle;
    private final TextView tvSubtitle;
    private final TextView btnCta;

    public FrostedEmptyState(@NonNull Context context) {
        this(context, null);
    }

    public FrostedEmptyState(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public FrostedEmptyState(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        LayoutInflater.from(context).inflate(R.layout.view_frosted_empty_state, this, true);
        pbLoading = findViewById(R.id.pbEmptyLoading);
        iconFrame = findViewById(R.id.emptyIconFrame);
        ivIcon = findViewById(R.id.ivEmptyIcon);
        tvTitle = findViewById(R.id.tvEmptyTitle);
        tvSubtitle = findViewById(R.id.tvEmptySubtitle);
        btnCta = findViewById(R.id.btnEmptyCta);
        GlassMotionHelper.attachSpringPress(btnCta);
    }

    public void bind(
            @DrawableRes int iconRes,
            @NonNull String title,
            @NonNull String subtitle,
            @NonNull String ctaText,
            @Nullable OnClickListener onCtaClick
    ) {
        pbLoading.setVisibility(View.GONE);
        iconFrame.setVisibility(View.VISIBLE);
        ivIcon.setImageResource(iconRes);
        tvTitle.setText(title);
        tvSubtitle.setText(subtitle);
        if (ctaText.isEmpty() || onCtaClick == null) {
            btnCta.setVisibility(View.GONE);
        } else {
            btnCta.setVisibility(View.VISIBLE);
            btnCta.setText(ctaText);
            btnCta.setOnClickListener(onCtaClick);
        }
    }

    public void showLoading(@NonNull String message) {
        iconFrame.setVisibility(View.GONE);
        pbLoading.setVisibility(View.VISIBLE);
        tvTitle.setText("Loading");
        tvSubtitle.setText(message);
        btnCta.setVisibility(View.GONE);
    }

    public void showError(@NonNull String title, @NonNull String message, @Nullable OnClickListener onRetry) {
        bind(R.drawable.ic_gm_shield_check, title, message, onRetry != null ? "Retry" : "", onRetry);
    }
}
