package com.getmedbd.portals.admin.dashboard;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.getmedbd.BuildConfig;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.PortalRouter;
import com.getmedbd.databinding.ActivityAdminDashboardBinding;
import com.getmedbd.portals.admin.complaints.ComplaintsFragment;
import com.getmedbd.portals.admin.medicines.AdminMedicinesFragment;
import com.getmedbd.portals.admin.orders.AdminOrdersFragment;
import com.getmedbd.portals.admin.payments.PaymentsFragment;
import com.getmedbd.portals.admin.pharmacies.AdminPharmaciesFragment;
import com.getmedbd.portals.admin.prescriptions.AdminPrescriptionsFragment;
import com.getmedbd.portals.admin.reports.ReportsFragment;
import com.getmedbd.portals.admin.users.UsersFragment;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.Arrays;
import java.util.List;

/**
 * Operations Admin Dashboard Foundation (Owner: Rezuan).
 */
public class AdminDashboardActivity extends BaseActivity {

    private interface FragmentFactory {
        Fragment create();
    }

    private static class TabItem {
        final String label;
        final FragmentFactory factory;

        TabItem(String label, FragmentFactory factory) {
            this.label = label;
            this.factory = factory;
        }
    }

    private ActivityAdminDashboardBinding binding;
    private int selectedIdx = 0;

    private final List<TabItem> tabs = Arrays.asList(
            new TabItem("Orders", AdminOrdersFragment::new),
            new TabItem("Pharmacies KYC", AdminPharmaciesFragment::new),
            new TabItem("Rx Monitor", AdminPrescriptionsFragment::new),
            new TabItem("Users", UsersFragment::new),
            new TabItem("Medicines", AdminMedicinesFragment::new),
            new TabItem("Payments", PaymentsFragment::new),
            new TabItem("Complaints", ComplaintsFragment::new),
            new TabItem("Reports", ReportsFragment::new)
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAdminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.adminHeaderContainer, 4);
        if (BuildConfig.DEBUG) {
            binding.btnAdminDevSwitch.setVisibility(View.VISIBLE);
            GlassMotionHelper.attachSpringPress(binding.btnAdminDevSwitch);
            binding.btnAdminDevSwitch.setOnClickListener(v ->
                    PortalRouter.openDevPortalSelectorIfDebug(this)
            );
        }

        renderTabPills();
        if (savedInstanceState == null) {
            switchToTab(0);
        }
    }

    private void renderTabPills() {
        binding.adminTabsRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int activeText = ContextCompat.getColor(this, R.color.gm_pill_primary_text);
        int inactiveText = ContextCompat.getColor(this, R.color.gm_text_secondary);

        for (int i = 0; i < tabs.size(); i++) {
            final int idx = i;
            boolean active = i == selectedIdx;
            TextView pill = new TextView(this);
            pill.setText(tabs.get(i).label);
            pill.setTextSize(12f);
            pill.setTextColor(active ? activeText : inactiveText);
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(15 * d), Math.round(8 * d), Math.round(15 * d), Math.round(8 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            GlassMotionHelper.attachSpringPress(pill);
            pill.setOnClickListener(v -> switchToTab(idx));
            binding.adminTabsRow.addView(pill);
        }
    }

    private void switchToTab(int idx) {
        selectedIdx = idx;
        renderTabPills();
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(binding.adminFragmentContainer.getId(), tabs.get(idx).factory.create())
                .commit();
    }
}
