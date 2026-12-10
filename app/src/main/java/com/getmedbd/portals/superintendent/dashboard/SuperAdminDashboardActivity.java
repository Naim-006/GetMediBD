package com.getmedbd.portals.superintendent.dashboard;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import com.getmedbd.BuildConfig;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.databinding.ActivitySuperadminDashboardBinding;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.PortalUiHelper;

/**
 * SuperAdmin Governance Console (4 Primary Tabs): Overview · Access · Finance · System.
 * Separates executive oversight & IAM/security controls from daily marketplace ops.
 */
public class SuperAdminDashboardActivity extends BaseActivity {

    private static final String[] TAB_LABELS = {"Overview", "Access", "Finance", "System"};
    private static final int[] TAB_ICONS = {
            R.drawable.ic_gm_home,
            R.drawable.ic_gm_profile,
            R.drawable.ic_gm_wallet,
            R.drawable.ic_gm_shield_check
    };

    private ActivitySuperadminDashboardBinding binding;
    private int selectedIdx = 0;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.SUPER_ADMIN;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivitySuperadminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.superAdminHeaderContainer, 4);
        GlassMotionHelper.applyBottomDockInsets(binding.superAdminBottomDock, 8);
        GlassMotionHelper.setupBlur(binding.superAdminDockBlur, binding.superAdminBlurTarget, this, 18f);
        GlassMotionHelper.attachSpringPress(binding.btnSuperAdminThemeToggle);
        boolean dark = com.getmedbd.core.theme.ThemeManager.isDarkBotanical(this);
        binding.btnSuperAdminThemeToggle.setImageResource(dark ? R.drawable.ic_gm_sun : R.drawable.ic_gm_moon);
        binding.btnSuperAdminThemeToggle.setOnClickListener(v -> {
            com.getmedbd.core.theme.ThemeManager.toggleTheme(this);
            recreate();
        });

        if (savedInstanceState != null) {
            selectedIdx = savedInstanceState.getInt("super_tab", 0);
        }
        renderDock();
        switchToTab(selectedIdx, false);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("super_tab", selectedIdx);
    }

    private void renderDock() {
        PortalUiHelper.renderBottomDock(this, binding.superAdminBottomDock, TAB_LABELS, TAB_ICONS, selectedIdx,
                idx -> switchToTab(idx, true));
    }

    private void switchToTab(int idx, boolean animate) {
        selectedIdx = idx;
        renderDock();
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        if (animate) tx.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);

        String tag = "SUPER_TAB_" + idx;
        Fragment target = fm.findFragmentByTag(tag);
        for (int i = 0; i < TAB_LABELS.length; i++) {
            Fragment existing = fm.findFragmentByTag("SUPER_TAB_" + i);
            if (existing != null && existing != target) {
                tx.hide(existing);
            }
        }
        if (target == null) {
            target = createTab(idx);
            tx.add(binding.superAdminFragmentContainer.getId(), target, tag);
        } else {
            tx.show(target);
        }
        tx.commit();
    }

    @NonNull
    private Fragment createTab(int idx) {
        switch (idx) {
            case 1:
                return new SuperAdminSectionHosts.AccessHostFragment();
            case 2:
                return new SuperAdminSectionHosts.FinanceHostFragment();
            case 3:
                return new SuperAdminSectionHosts.SystemHostFragment();
            case 0:
            default:
                return new SuperOverviewFragment();
        }
    }
}
