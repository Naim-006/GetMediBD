package com.getmedbd.ui.components;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.core.theme.ThemeManager;
import com.getmedbd.databinding.FragmentPortalPlaceholderBinding;

/**
 * Reusable luxury glassmorphic placeholder base fragment for planned features
 * across Customer, Pharmacy, Admin, and SuperAdmin portals.
 */
public abstract class PortalPlaceholderFragment extends Fragment {

    private FragmentPortalPlaceholderBinding binding;

    @NonNull
    protected abstract String getPortalBadge();

    @NonNull
    protected abstract String getFeatureTitle();

    @NonNull
    protected abstract String getFeatureSubtitle();

    @NonNull
    protected abstract String getFeatureScopeBullets();

    protected boolean applyStatusBarInset() {
        return true;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPortalPlaceholderBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (applyStatusBarInset()) {
            GlassMotionHelper.applyTopStatusInsets(binding.placeholderRoot, 6);
        }

        binding.tvPlaceholderPortalBadge.setText(getPortalBadge());
        binding.tvPlaceholderTitle.setText(getFeatureTitle());
        binding.tvPlaceholderSubtitle.setText(getFeatureSubtitle());
        binding.tvPlaceholderPackage.setText("Class: " + getClass().getName());
        binding.tvPlaceholderScope.setText(getFeatureScopeBullets());

        boolean dark = ThemeManager.isDarkBotanical(requireContext());
        binding.tvPlaceholderThemeState.setText(dark ? "Active: Dark Botanical Glass" : "Active: Editorial Sage Light");

        GlassMotionHelper.attachSpringPress(binding.btnPlaceholderThemeToggle);
        binding.btnPlaceholderThemeToggle.setOnClickListener(v -> {
            ThemeManager.toggleTheme(requireContext());
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
