package com.getmedbd.portals.admin.dashboard;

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
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Operations Admin Overview Dashboard (Rezuan):
 * KPI summary across Customers, Pharmacies, Riders, Orders & Revenue,
 * Pending KYC quick-approvals, System Alerts, and Operations Controls.
 */
public class AdminOverviewFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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

        double gmv = 0;
        int activeOrders = 0;
        for (Order o : repo.getOrders()) {
            if (!"Cancelled".equalsIgnoreCase(o.getStatus()) && !"Rejected".equalsIgnoreCase(o.getStatus())) {
                gmv += o.getTotal();
            }
            if (!"Delivered".equalsIgnoreCase(o.getStatus()) && !"Cancelled".equalsIgnoreCase(o.getStatus())) {
                activeOrders++;
            }
        }
        int pendingRiders = 0;
        for (DemoModels.RiderApplicant r : repo.getRiders()) {
            if ("Pending KYC".equalsIgnoreCase(r.status)) pendingRiders++;
        }

        root.addView(PortalUiHelper.eyebrow(requireContext(), "DHAKA OPERATIONS COMMAND"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Marketplace Operations", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"GMV Total", "Active Orders", "Pharmacies"},
                new String[]{
                        CurrencyUtils.formatBdt(gmv),
                        String.valueOf(activeOrders),
                        repo.getPharmacies().size() + " Live"
                }));

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Customers", "Riders Fleet", "Pending KYC"},
                new String[]{
                        String.valueOf(repo.getCustomers().size()),
                        String.valueOf(repo.getRiders().size()),
                        String.valueOf(repo.getPendingPharmacies().size() + pendingRiders)
                }));

        // Pending Approvals Alert
        LinearLayout kycCard = PortalUiHelper.glassCard(requireContext(), true);
        kycCard.addView(PortalUiHelper.statusBadge(requireContext(),
                repo.getPendingPharmacies().size() + " Pharmacies + " + pendingRiders + " Riders Pending KYC",
                (repo.getPendingPharmacies().size() + pendingRiders) > 0 ? "warn" : "accent"));
        for (Pharmacy p : repo.getPendingPharmacies()) {
            TextView tv = PortalUiHelper.body(requireContext(),
                    "• " + p.getName() + " (" + p.getBranch() + ") · " + p.getDgdaLicense(), false);
            tv.setPadding(0, PortalUiHelper.dp(requireContext(), 5), 0, 0);
            kycCard.addView(tv);
        }
        kycCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "System Alerts (" + repo.getNotifications().size() + ")", true, v -> showNotifs(repo)),
                PortalUiHelper.pillButton(requireContext(), "Toggle Theme", false, v -> ThemeManager.toggleTheme(requireContext())),
                PortalUiHelper.pillButton(requireContext(), "Log Out", false, v -> confirmLogout())));
        root.addView(kycCard);

        // Recent Ecosystem Audit Feed
        LinearLayout feedCard = PortalUiHelper.glassCard(requireContext(), false);
        feedCard.addView(PortalUiHelper.cardTitle(requireContext(), "Recent Operations Activity"));
        int max = Math.min(6, repo.getAuditLogs().size());
        for (int i = 0; i < max; i++) {
            DemoModels.AuditEvent ev = repo.getAuditLogs().get(i);
            TextView tv = PortalUiHelper.body(requireContext(),
                    ev.time + " [" + ev.portal + "] " + ev.actor + " — " + ev.action, true);
            tv.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, 0);
            feedCard.addView(tv);
        }
        root.addView(feedCard);
    }

    private void showNotifs(@NonNull DemoEcosystemRepository repo) {
        StringBuilder sb = new StringBuilder();
        for (DemoModels.NotificationItem n : repo.getNotifications()) {
            sb.append("[").append(n.portal).append("] ").append(n.title).append("\n").append(n.body).append("\n\n");
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Operations Notifications")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Close", null)
                .show();
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log Out of Admin Ops?")
                .setMessage("Your administrative session will be cleared.")
                .setPositiveButton("Log Out", (d, w) -> {
                    com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).signOut(false);
                    com.getmedbd.core.navigation.NavigationCoordinator.routeToWelcome(requireContext());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
