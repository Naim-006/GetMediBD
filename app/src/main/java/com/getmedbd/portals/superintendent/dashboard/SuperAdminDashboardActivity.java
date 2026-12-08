package com.getmedbd.portals.superintendent.dashboard;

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
import com.getmedbd.databinding.ActivitySuperadminDashboardBinding;
import com.getmedbd.portals.superintendent.admins.AdminsFragment;
import com.getmedbd.portals.superintendent.audit.AuditFragment;
import com.getmedbd.portals.superintendent.permissions.PermissionsFragment;
import com.getmedbd.portals.superintendent.security.SecurityFragment;
import com.getmedbd.portals.superintendent.settings.SettingsFragment;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.Arrays;
import java.util.List;

/**
 * SuperAdmin Governance Dashboard Foundation (Owner: Asha).
 */
public class SuperAdminDashboardActivity extends BaseActivity {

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

    private ActivitySuperadminDashboardBinding binding;
    private int selectedIdx = 0;

    private final List<TabItem> tabs = Arrays.asList(
            new TabItem("Admins", AdminsFragment::new),
            new TabItem("RBAC Permissions", PermissionsFragment::new),
            new TabItem("Security", SecurityFragment::new),
            new TabItem("Audit Logs", AuditFragment::new),
            new TabItem("Platform Settings", SettingsFragment::new)
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySuperadminDashboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.superAdminHeaderContainer, 4);
        if (BuildConfig.DEBUG) {
            binding.btnSuperAdminDevSwitch.setVisibility(View.VISIBLE);
            GlassMotionHelper.attachSpringPress(binding.btnSuperAdminDevSwitch);
            binding.btnSuperAdminDevSwitch.setOnClickListener(v ->
                    PortalRouter.openDevPortalSelectorIfDebug(this)
            );
        }

        renderTabPills();
        if (savedInstanceState == null) {
            switchToTab(0);
        }
    }

    private void renderTabPills() {
        binding.superAdminTabsRow.removeAllViews();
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
            binding.superAdminTabsRow.addView(pill);
        }
    }

    private void switchToTab(int idx) {
        selectedIdx = idx;
        renderTabPills();
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
                .replace(binding.superAdminFragmentContainer.getId(), tabs.get(idx).factory.create())
                .commit();
    }
}
