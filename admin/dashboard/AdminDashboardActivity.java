package com.getmedbd.portals.admin.dashboard;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import com.getmedbd.BuildConfig;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.databinding.ActivityAdminDashboardBinding;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.PortalUiHelper;

/**
 * Operations Admin Console (5 Primary Tabs): Overview · Orders · Directory · Market · Support.
 * Secondary screens live neatly inside grouped host containers with preserved tab state.
 */
public class AdminDashboardActivity extends BaseActivity {

    private static final String[] TAB_LABELS = {"Overview", "Orders", "Directory", "Market", "Support"};
    private static final int[] TAB_ICONS = {
            R.drawable.ic_gm_home,
            R.drawable.ic_gm_orders,
            R.drawable.ic_gm_shield_check,
            R.drawable.ic_gm_wallet,
            R.drawable.ic_gm_bell
    };

    private ActivityAdminDashboardBinding binding;
    private int selectedIdx = 0;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.ADMIN;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.adminHeaderContainer, 4);
        GlassMotionHelper.applyBottomDockInsets(binding.adminBottomDock, 8);
        GlassMotionHelper.setupBlur(binding.adminDockBlur, binding.adminBlurTarget, this, 18f);
        GlassMotionHelper.attachSpringPress(binding.btnAdminThemeToggle);
        boolean dark = com.getmedbd.core.theme.ThemeManager.isDarkBotanical(this);
        binding.btnAdminThemeToggle.setImageResource(dark ? R.drawable.ic_gm_sun : R.drawable.ic_gm_moon);
        binding.btnAdminThemeToggle.setOnClickListener(v -> {
            com.getmedbd.core.theme.ThemeManager.toggleTheme(this);
            recreate();
        });

        if (savedInstanceState != null) {
            selectedIdx = savedInstanceState.getInt("admin_tab", 0);
        }
        renderDock();
        switchToTab(selectedIdx, false);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("admin_tab", selectedIdx);
    }

    public void openTab(int index) {
        switchToTab(index, true);
    }

    private void renderDock() {
        PortalUiHelper.renderBottomDock(this, binding.adminBottomDock, TAB_LABELS, TAB_ICONS, selectedIdx,
                idx -> switchToTab(idx, true));
    }

    private void switchToTab(int idx, boolean animate) {
        selectedIdx = idx;
        renderDock();
        FragmentManager fm = getSupportFragmentManager();
        FragmentTransaction tx = fm.beginTransaction();
        if (animate) tx.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);

        String tag = "ADMIN_TAB_" + idx;
        Fragment target = fm.findFragmentByTag(tag);
        for (int i = 0; i < TAB_LABELS.length; i++) {
            Fragment existing = fm.findFragmentByTag("ADMIN_TAB_" + i);
            if (existing != null && existing != target) {
                tx.hide(existing);
            }
        }
        if (target == null) {
            target = createTab(idx);
            tx.add(binding.adminFragmentContainer.getId(), target, tag);
        } else {
            tx.show(target);
        }
        tx.commit();
    }

    @NonNull
    private Fragment createTab(int idx) {
        switch (idx) {
            case 1:
                return new AdminSectionHosts.OrdersHostFragment();
            case 2:
                return new AdminSectionHosts.DirectoryHostFragment();
            case 3:
                return new AdminSectionHosts.MarketHostFragment();
            case 4:
                return new AdminSectionHosts.SupportHostFragment();
            case 0:
            default:
                return new AdminOverviewFragment();
        }
    }
}
