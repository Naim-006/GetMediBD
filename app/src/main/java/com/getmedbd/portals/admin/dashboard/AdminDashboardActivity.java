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
        GlassMotionHelper.attachSpringPress(binding.btnAdminMenu);
        binding.btnAdminMenu.setOnClickListener(v ->
                binding.adminDrawer.openDrawer(androidx.core.view.GravityCompat.START));

        if (savedInstanceState != null) {
            selectedIdx = savedInstanceState.getInt("admin_tab", 0);
        }
        renderDock();
        renderDrawer();
        switchToTab(selectedIdx, false);

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.adminDrawer.isDrawerOpen(androidx.core.view.GravityCompat.START)) {
                    binding.adminDrawer.closeDrawer(androidx.core.view.GravityCompat.START);
                } else if (selectedIdx != 0) {
                    switchToTab(0, true);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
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

    private void renderDrawer() {
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(this).getSession();
        String actor = (sess != null && !sess.getFullName().isEmpty()) ? sess.getFullName() : "Operations Admin";
        String meta = (sess != null && !sess.getEmail().isEmpty()) ? sess.getEmail() : "Marketplace Operations";
        java.util.List<PortalUiHelper.DrawerItem> items = java.util.Arrays.asList(
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_home, "Operations Overview", selectedIdx == 0, () -> {
                    binding.adminDrawer.closeDrawers();
                    switchToTab(0, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_orders, "Live Orders & Dispatch", selectedIdx == 1, () -> {
                    binding.adminDrawer.closeDrawers();
                    switchToTab(1, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_shield_check, "Pharmacy & Rider KYC", selectedIdx == 2, () -> {
                    binding.adminDrawer.closeDrawers();
                    switchToTab(2, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_wallet, "Catalog & Settlements", selectedIdx == 3, () -> {
                    binding.adminDrawer.closeDrawers();
                    switchToTab(3, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_bell, "Support, Rx & Reports", selectedIdx == 4, () -> {
                    binding.adminDrawer.closeDrawers();
                    switchToTab(4, true);
                })
        );
        PortalUiHelper.renderDrawerContent(this, binding.adminDrawerContainer,
                "ADMIN PORTAL", actor, meta, items,
                () -> {
                    com.getmedbd.core.theme.ThemeManager.toggleTheme(this);
                    recreate();
                },
                () -> {
                    com.getmedbd.core.auth.AuthSessionManager.getInstance(this).signOut(false);
                    com.getmedbd.core.navigation.NavigationCoordinator.routeToWelcome(this);
                });
    }

    private void switchToTab(int idx, boolean animate) {
        selectedIdx = idx;
        renderDock();
        renderDrawer();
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
