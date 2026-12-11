package com.getmedbd.portals.customer.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityMainBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.portals.customer.cart.CartBottomSheetDialogFragment;
import com.getmedbd.portals.customer.medicines.MedicinesFragment;
import com.getmedbd.portals.customer.orders.OrdersFragment;
import com.getmedbd.portals.customer.prescription.PrescriptionFragment;
import com.getmedbd.portals.customer.profile.ProfileFragment;
import com.getmedbd.ui.components.FloatingGlassBottomNav;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.Locale;

/**
 * Customer Portal Host Activity featuring edge-to-edge botanical bokeh,
 * real-time frosted FloatingGlassBottomNav, and contextual Go-To-Cart pill.
 */
public class MainActivity extends BaseActivity implements DemoEcosystemRepository.EcosystemListener {

    public static final String EXTRA_START_TAB = "extra_start_tab";
    public static final String EXTRA_OPEN_CART = "extra_open_cart";

    private ActivityMainBinding binding;
    private FloatingGlassBottomNav.Tab currentTab = FloatingGlassBottomNav.Tab.HOME;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected boolean allowGuestAccess() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.floatingBottomNav.attachBlur(binding.mainBlurTarget, this);
        android.view.View dockContent = binding.floatingBottomNav.findViewById(com.getmedbd.R.id.dockTabsRow);
        if (dockContent != null) {
            GlassMotionHelper.applyBottomDockInsets(dockContent, 8);
        }
        GlassMotionHelper.applyBottomNavInsets(binding.floatingGoToCartBar, 8);
        GlassMotionHelper.attachSpringPress(binding.floatingGoToCartBar);

        binding.floatingBottomNav.setOnTabSelectedListener(tab -> switchFragment(tab, true));
        binding.floatingGoToCartBar.setOnClickListener(v -> openCartSheet());

        if (savedInstanceState == null) {
            FloatingGlassBottomNav.Tab startTab = parseTab(getIntent().getStringExtra(EXTRA_START_TAB));
            switchFragment(startTab, false);
            binding.floatingBottomNav.setActiveTab(startTab);
        }

        if (getIntent().getBooleanExtra(EXTRA_OPEN_CART, false)) {
            binding.getRoot().post(this::openCartSheet);
        }

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                    getSupportFragmentManager().popBackStack();
                } else if (currentTab != FloatingGlassBottomNav.Tab.HOME) {
                    openTab(FloatingGlassBottomNav.Tab.HOME);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String requested = intent.getStringExtra(EXTRA_START_TAB);
        if (requested != null) openTab(parseTab(requested));
        if (intent.getBooleanExtra(EXTRA_OPEN_CART, false)) openCartSheet();
    }

    @Override
    protected void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        onEcosystemUpdated();
    }

    @Override
    protected void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        binding.tvCustomerMaintenanceBanner.setVisibility(
                repo.getPlatformSettings().maintenanceMode ? View.VISIBLE : View.GONE
        );
        int count = repo.getCartTotalCount();
        if (count > 0 && currentTab != FloatingGlassBottomNav.Tab.PROFILE) {
            binding.floatingGoToCartBar.setVisibility(View.VISIBLE);
            binding.tvFloatingCartCount.setText(String.format(Locale.US, "Go To Cart (%d)", count));
            binding.tvFloatingCartTotal.setText(CurrencyUtils.formatBdt(repo.getCartSubtotal()));
        } else {
            binding.floatingGoToCartBar.setVisibility(View.GONE);
        }
    }

    public void openTab(@NonNull FloatingGlassBottomNav.Tab tab) {
        binding.floatingBottomNav.setActiveTab(tab);
        switchFragment(tab, true);
    }

    public void openDestinationFragment(@NonNull Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .add(binding.customerFragmentContainer.getId(), fragment)
                .addToBackStack("sub_dest")
                .commit();
    }

    public void openCartSheet() {
        if (getSupportFragmentManager().findFragmentByTag("cart_sheet") != null) return;
        new CartBottomSheetDialogFragment().show(getSupportFragmentManager(), "cart_sheet");
    }

    private void switchFragment(@NonNull FloatingGlassBottomNav.Tab tab, boolean animate) {
        currentTab = tab;
        androidx.fragment.app.FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }

        String tag = "TAB_" + tab.name();
        Fragment target = fm.findFragmentByTag(tag);
        androidx.fragment.app.FragmentTransaction tx = fm.beginTransaction();
        if (animate) tx.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);

        for (FloatingGlassBottomNav.Tab t : FloatingGlassBottomNav.Tab.values()) {
            Fragment existing = fm.findFragmentByTag("TAB_" + t.name());
            if (existing != null && existing != target) {
                tx.hide(existing);
            }
        }

        if (target == null) {
            target = createTabFragment(tab);
            tx.add(binding.customerFragmentContainer.getId(), target, tag);
        } else {
            tx.show(target);
        }
        tx.commit();
        onEcosystemUpdated();
    }

    @NonNull
    private Fragment createTabFragment(@NonNull FloatingGlassBottomNav.Tab tab) {
        switch (tab) {
            case EXPLORE:
                return new MedicinesFragment();
            case RX:
                return new PrescriptionFragment();
            case ORDERS:
                return new OrdersFragment();
            case PROFILE:
                return new ProfileFragment();
            case HOME:
            default:
                return new HomeFragment();
        }
    }

    private FloatingGlassBottomNav.Tab parseTab(String raw) {
        if (raw == null) return FloatingGlassBottomNav.Tab.HOME;
        try {
            return FloatingGlassBottomNav.Tab.valueOf(raw);
        } catch (IllegalArgumentException e) {
            return FloatingGlassBottomNav.Tab.HOME;
        }
    }
}
