package com.getmedbd.ui.components;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.R;

/**
 * Reusable frosted glass empty state with CTA pill button.
 */
public class FrostedEmptyState extends FrameLayout {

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
        ivIcon.setImageResource(iconRes);
        tvTitle.setText(title);
        tvSubtitle.setText(subtitle);
        btnCta.setText(ctaText);
        btnCta.setOnClickListener(onCtaClick);
    }
}
