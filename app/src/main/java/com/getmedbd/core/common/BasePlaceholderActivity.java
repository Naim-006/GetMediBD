package com.getmedbd.core.common;

import android.os.Bundle;
import androidx.annotation.NonNull;
import com.getmedbd.databinding.ActivityPortalDestinationPlaceholderBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Shared Base Activity for destination placeholders across portals.
 */
public abstract class BasePlaceholderActivity extends BaseActivity {

    @NonNull
    protected abstract String getPortalBadge();

    @NonNull
    protected abstract String getFeatureTitle();

    @NonNull
    protected abstract String getFeatureSubtitle();

    @NonNull
    protected abstract String getFeatureScopeBullets();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityPortalDestinationPlaceholderBinding binding =
                ActivityPortalDestinationPlaceholderBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.destActivityRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnDestBack);
        binding.btnDestBack.setOnClickListener(v -> finish());

        binding.tvDestBadge.setText(getPortalBadge());
        binding.tvDestTitle.setText(getFeatureTitle());
        binding.tvDestSubtitle.setText(getFeatureSubtitle());
        binding.tvDestScope.setText("Class: " + getClass().getName() + "\n\n" + getFeatureScopeBullets());
    }
}
