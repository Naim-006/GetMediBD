package com.getmedbd.portals.pharmacy.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import com.getmedbd.BuildConfig;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.databinding.ActivityPharmacyDashboardBinding;
import com.getmedbd.portals.pharmacy.inventory.InventoryFragment;
import com.getmedbd.portals.pharmacy.orders.PharmacyOrdersFragment;
import com.getmedbd.portals.pharmacy.profile.PharmacyProfileActivity;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.PortalUiHelper;

/**
 * Pharmacy Partner Console (4 Primary Tabs): Dashboard · Orders · Inventory · Business.
 * Preserves fragment scroll & filter state cleanly across tab switches.
 */
public class PharmacyDashboardActivity extends BaseActivity {

    private static final String[] TAB_LABELS = {"Dashboard", "Orders", "Inventory", "Business"};
    private static final int[] TAB_ICONS = {
            R.drawable.ic_gm_home,
            R.drawable.ic_gm_orders,
            R.drawable.ic_gm_layers,
            R.drawable.ic_gm_explore
    };

    private ActivityPharmacyDashboardBinding binding;
    private int selectedIdx = 0;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.PHARMACY;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityPharmacyDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.pharmacyHeaderContainer, 4);
        GlassMotionHelper.applyBottomDockInsets(binding.pharmacyBottomDock, 8);
        GlassMotionHelper.setupBlur(binding.pharmacyDockBlur, binding.pharmacyBlurTarget, this, 18f);
        GlassMotionHelper.attachSpringPress(binding.btnPharmacyMenu);
        GlassMotionHelper.attachSpringPress(binding.btnPharmacyProfile);
        binding.btnPharmacyMenu.setOnClickListener(v ->
                binding.pharmacyDrawer.openDrawer(androidx.core.view.GravityCompat.START));
        binding.btnPharmacyProfile.setOnClickListener(v ->
                startActivity(new Intent(this, PharmacyProfileActivity.class))
        );

        com.getmedbd.db.models.Pharmacy activePh =
                com.getmedbd.db.demo.DemoEcosystemRepository.getInstance().getActivePharmacy();
        if (activePh != null && !activePh.getName().isEmpty()) {
            binding.tvPharmacySubtitle.setText(activePh.getName()
                    + (activePh.getBranch() != null && !activePh.getBranch().isEmpty() ? " · " + activePh.getBranch() : ""));
        }

        if (savedInstanceState != null) {
            selectedIdx = savedInstanceState.getInt("pharmacy_tab", 0);
        }
        renderDock();
        renderDrawer();
        switchToTab(selectedIdx, false);

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.pharmacyDrawer.isDrawerOpen(androidx.core.view.GravityCompat.START)) {
                    binding.pharmacyDrawer.closeDrawer(androidx.core.view.GravityCompat.START);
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
        outState.putInt("pharmacy_tab", selectedIdx);
    }

    public void openTab(int index) {
        switchToTab(index, true);
    }

    public void openRxDesk() {
        switchToTab(3, true);
        Fragment biz = getSupportFragmentManager().findFragmentByTag("PHARM_TAB_3");
        if (biz instanceof PharmacyBusinessFragment) {
            ((PharmacyBusinessFragment) biz).selectSubTab("Rx Desk");
        }
    }

    private void renderDock() {
        PortalUiHelper.renderBottomDock(this, binding.pharmacyBottomDock, TAB_LABELS, TAB_ICONS, selectedIdx,
                idx -> switchToTab(idx, true));
    }

    private void renderDrawer() {
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(this).getSession();
        String actor = (sess != null && !sess.getFullName().isEmpty()) ? sess.getFullName() : "Pharmacy Partner";
        String meta = binding.tvPharmacySubtitle.getText() != null ? binding.tvPharmacySubtitle.getText().toString() : "Verified Branch";
        java.util.List<PortalUiHelper.DrawerItem> items = java.util.Arrays.asList(
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_home, "Dashboard Overview", selectedIdx == 0, () -> {
                    binding.pharmacyDrawer.closeDrawers();
                    switchToTab(0, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_orders, "Incoming & Active Orders", selectedIdx == 1, () -> {
                    binding.pharmacyDrawer.closeDrawers();
                    switchToTab(1, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_layers, "Inventory & Stock", selectedIdx == 2, () -> {
                    binding.pharmacyDrawer.closeDrawers();
                    switchToTab(2, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_scan, "Prescription Rx Desk", false, () -> {
                    binding.pharmacyDrawer.closeDrawers();
                    openRxDesk();
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_explore, "Business & Earnings", selectedIdx == 3, () -> {
                    binding.pharmacyDrawer.closeDrawers();
                    switchToTab(3, true);
                }),
                new PortalUiHelper.DrawerItem(R.drawable.ic_gm_profile, "Branch Profile & Hours", false, () -> {
                    binding.pharmacyDrawer.closeDrawers();
                    startActivity(new Intent(this, PharmacyProfileActivity.class));
                })
        );
        PortalUiHelper.renderDrawerContent(this, binding.pharmacyDrawerContainer,
                "PHARMACY PORTAL", actor, meta, items,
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

        String targetTag = "PHARM_TAB_" + idx;
        Fragment target = fm.findFragmentByTag(targetTag);
        for (int i = 0; i < TAB_LABELS.length; i++) {
            Fragment existing = fm.findFragmentByTag("PHARM_TAB_" + i);
            if (existing != null && existing != target) {
                tx.hide(existing);
            }
        }
        if (target == null) {
            target = createTab(idx);
            tx.add(binding.pharmacyFragmentContainer.getId(), target, targetTag);
        } else {
            tx.show(target);
        }
        tx.commit();
    }

    @NonNull
    private Fragment createTab(int idx) {
        switch (idx) {
            case 1:
                return new PharmacyOrdersFragment();
            case 2:
                return new InventoryFragment();
            case 3:
                return new PharmacyBusinessFragment();
            case 0:
            default:
                return new PharmacyOverviewFragment();
        }
    }
}
