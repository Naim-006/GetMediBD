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
        GlassMotionHelper.attachSpringPress(binding.btnPharmacyThemeToggle);
        GlassMotionHelper.attachSpringPress(binding.btnPharmacyProfile);
        boolean dark = com.getmedbd.core.theme.ThemeManager.isDarkBotanical(this);
        binding.btnPharmacyThemeToggle.setImageResource(dark ? R.drawable.ic_gm_sun : R.drawable.ic_gm_moon);
        binding.btnPharmacyThemeToggle.setOnClickListener(v -> {
            com.getmedbd.core.theme.ThemeManager.toggleTheme(this);
            recreate();
        });
        binding.btnPharmacyProfile.setOnClickListener(v ->
                startActivity(new Intent(this, PharmacyProfileActivity.class))
        );

        if (savedInstanceState != null) {
            selectedIdx = savedInstanceState.getInt("pharmacy_tab", 0);
        }
        renderDock();
        switchToTab(selectedIdx, false);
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

    private void switchToTab(int idx, boolean animate) {
        selectedIdx = idx;
        renderDock();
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
