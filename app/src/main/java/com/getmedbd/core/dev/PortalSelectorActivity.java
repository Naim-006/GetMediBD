package com.getmedbd.core.dev;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.getmedbd.BuildConfig;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.PortalRouter;
import com.getmedbd.core.theme.ThemeManager;
import com.getmedbd.databinding.ActivityPortalSelectorBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Development-only Portal Selector allowing all 5 team developers to launch directly
 * into their assigned portal foundation during debug builds.
 */
public class PortalSelectorActivity extends BaseActivity {

    private ActivityPortalSelectorBinding binding;

    private static class PortalEntry {
        final String title;
        final String owner;
        final String pkg;
        final String summary;
        final Runnable launcher;

        PortalEntry(String title, String owner, String pkg, String summary, Runnable launcher) {
            this.title = title;
            this.owner = owner;
            this.pkg = pkg;
            this.summary = summary;
            this.launcher = launcher;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!BuildConfig.DEBUG) {
            finish();
            return;
        }
        binding = ActivityPortalSelectorBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.devSelectorRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnDevBack);
        GlassMotionHelper.attachSpringPress(binding.btnDevThemeToggle);
        GlassMotionHelper.attachSpringPress(binding.btnDevPreview3D);

        binding.btnDevBack.setOnClickListener(v -> finish());
        binding.btnDevPreview3D.setOnClickListener(v -> PortalRouter.open3DShowcasePreview(this));

        boolean dark = ThemeManager.isDarkBotanical(this);
        binding.tvDevThemeLabel.setText(dark ? "Dark Botanical" : "Editorial Sage");
        binding.btnDevThemeToggle.setOnClickListener(v -> ThemeManager.toggleTheme(this));

        PortalEntry[] portals = new PortalEntry[]{
                new PortalEntry(
                        "Customer Portal",
                        "Owner: Ajmine",
                        "com.getmedbd.portals.customer.*",
                        "Home Dashboard · Explore Medicines · Pharmacies · Rx Scan · Cart · Orders · Profile",
                        () -> PortalRouter.openCustomerPortal(this)
                ),
                new PortalEntry(
                        "Pharmacy Portal",
                        "Owner: Naim",
                        "com.getmedbd.portals.pharmacy.*",
                        "Partner Dashboard · Orders · Inventory · Medicines · Prescriptions · Earnings · Reviews",
                        () -> PortalRouter.openPharmacyPortal(this)
                ),
                new PortalEntry(
                        "Rider Portal (Existing)",
                        "Owner: Jhuma",
                        "com.getmedbd.portals.rider.*",
                        "Active Deliveries · Requests · Earnings · History · Proof of Delivery · GPS Service",
                        () -> PortalRouter.openRiderPortal(this)
                ),
                new PortalEntry(
                        "Admin Portal",
                        "Owner: Rezuan",
                        "com.getmedbd.portals.admin.*",
                        "Ops Dashboard · Users · Pharmacies KYC · Orders · Rx Monitoring · Payments · Complaints",
                        () -> PortalRouter.openAdminPortal(this)
                ),
                new PortalEntry(
                        "SuperAdmin Portal",
                        "Owner: Asha",
                        "com.getmedbd.portals.superintendent.*",
                        "Governance Dashboard · Admins · RBAC Permissions · Security · Audit Trail · Settings",
                        () -> PortalRouter.openSuperAdminPortal(this)
                )
        };

        float d = getResources().getDisplayMetrics().density;
        for (PortalEntry entry : portals) {
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackgroundResource(R.drawable.bg_glass_elevated);
            int pad = Math.round(18 * d);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = Math.round(12 * d);
            card.setLayoutParams(lp);

            TextView badge = new TextView(this);
            badge.setText(entry.owner.toUpperCase());
            badge.setTextSize(10f);
            badge.setTextColor(ContextCompat.getColor(this, R.color.gm_accent_badge_text));
            badge.setBackgroundResource(R.drawable.bg_badge_accent);
            badge.setPadding(Math.round(10 * d), Math.round(4 * d), Math.round(10 * d), Math.round(4 * d));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            badge.setLayoutParams(blp);

            TextView title = new TextView(this);
            title.setText(entry.title);
            title.setTextSize(22f);
            title.setTypeface(androidx.core.content.res.ResourcesCompat.getFont(this, R.font.cormorant_garamond_bold));
            title.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));
            title.setPadding(0, Math.round(8 * d), 0, 0);

            TextView pkg = new TextView(this);
            pkg.setText(entry.pkg);
            pkg.setTextSize(11f);
            pkg.setTextColor(ContextCompat.getColor(this, R.color.gm_soft_sage));
            pkg.setPadding(0, Math.round(2 * d), 0, 0);

            TextView sum = new TextView(this);
            sum.setText(entry.summary);
            sum.setTextSize(12f);
            sum.setTextColor(ContextCompat.getColor(this, R.color.gm_text_secondary));
            sum.setPadding(0, Math.round(6 * d), 0, 0);

            card.addView(badge);
            card.addView(title);
            card.addView(pkg);
            card.addView(sum);

            GlassMotionHelper.attachSpringPress(card);
            card.setOnClickListener(v -> entry.launcher.run());
            binding.portalCardsContainer.addView(card);
        }
    }
}
