package com.getmedbd.portals.superintendent.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.adb.auth.LoginActivity;
import com.getmedbd.core.theme.ThemeManager;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Order;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * SuperAdmin Executive Governance Overview (Owner: Asha):
 * Global Analytics, Platform Health, Maintenance Mode indicator, Audit summary & Session actions.
 */
public class SuperOverviewFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        LinearLayout content = new LinearLayout(requireContext());
        root = content;
        return PortalUiHelper.createScrollRoot(requireContext(), content);
    }

    @Override
    public void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        render();
    }

    @Override
    public void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        if (root != null && isAdded()) render();
    }

    private void render() {
        root.removeAllViews();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        DemoModels.PlatformSettings ps = repo.getPlatformSettings();

        double totalSales = 0;
        for (Order o : repo.getOrders()) {
            if (!"Cancelled".equalsIgnoreCase(o.getStatus())) totalSales += o.getTotal();
        }
        int activeAdmins = 0;
        for (DemoModels.AdminAccount a : repo.getAdmins()) {
            if (a.active) activeAdmins++;
        }

        root.addView(PortalUiHelper.eyebrow(requireContext(), "EXECUTIVE PLATFORM GOVERNANCE"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Platform Control Tower", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Ecosystem GMV", "Commission", "Active Admins"},
                new String[]{
                        CurrencyUtils.formatBdt(totalSales),
                        ps.commissionPct + "%",
                        String.valueOf(activeAdmins)
                }));

        LinearLayout health = PortalUiHelper.glassCard(requireContext(), true);
        health.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.cardTitle(requireContext(), "Platform Health & Posture"),
                PortalUiHelper.statusBadge(requireContext(),
                        ps.maintenanceMode ? "MAINTENANCE ON" : "ALL PORTALS LIVE",
                        ps.maintenanceMode ? "error" : "accent")));
        health.addView(PortalUiHelper.body(requireContext(),
                "Customers: " + repo.getCustomers().size()
                        + " · Pharmacies: " + repo.getPharmacies().size()
                        + " · Riders: " + repo.getRiders().size()
                        + "\nExpress Fee: " + CurrencyUtils.formatBdt(ps.expressDeliveryFee)
                        + " · Cold-Chain: " + CurrencyUtils.formatBdt(ps.coldChainSurcharge)
                        + "\nAI OCR Sim: " + (ps.aiOcrSimulationEnabled ? "Enabled" : "Paused"),
                true));
        health.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Toggle Dark/Light", false, v -> ThemeManager.toggleTheme(requireContext())),
                PortalUiHelper.pillButton(requireContext(), "Log Out", false, v -> confirmLogout())));
        root.addView(health);

        LinearLayout feed = PortalUiHelper.glassCard(requireContext(), false);
        feed.addView(PortalUiHelper.cardTitle(requireContext(), "Latest Governance & Security Events"));
        int max = Math.min(5, repo.getAuditLogs().size());
        for (int i = 0; i < max; i++) {
            DemoModels.AuditEvent ev = repo.getAuditLogs().get(i);
            TextView tv = PortalUiHelper.body(requireContext(),
                    ev.time + " [" + ev.portal + "] " + ev.actor + ": " + ev.action, true);
            tv.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, 0);
            feed.addView(tv);
        }
        root.addView(feed);
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Out of SuperAdmin Console?")
                .setMessage("Your governance session will be cleared.")
                .setPositiveButton("Log Out", (d, w) -> {
                    com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).signOut(false);
                    com.getmedbd.core.navigation.NavigationCoordinator.routeToWelcome(requireContext());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
