package com.getmedbd.portals.pharmacy.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityPharmacyDashboardBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.portals.pharmacy.onboarding.PharmacyOnboardingActivity;
import com.getmedbd.portals.pharmacy.orders.PharmacyOrderDetailActivity;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Pharmacy Home / Overview Console: Active Dhaka branch switcher, Revenue/Order KPIs,
 * Date range filter, Low Stock alerts, Incoming Order queue, Notifications & Partner Onboarding link.
 */
public class PharmacyOverviewFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String dateRange = "Today";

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
        com.getmedbd.core.session.CurrentSession session =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        String scopedId = session != null && session.getScopedEntityId() != null ? session.getScopedEntityId() : repo.getActivePharmacyPortalId();
        Pharmacy active = repo.getPharmacyById(scopedId);

        root.addView(PortalUiHelper.eyebrow(requireContext(), "AUTHORIZED PARTNER BRANCH"));
        TextView title = PortalUiHelper.serifTitle(requireContext(),
                active != null ? active.getName() + " · " + active.getBranch() : "Verified Partner", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 10));
        root.addView(title);

        // Date Range Filter Pills
        root.addView(PortalUiHelper.filterRow(requireContext(), Arrays.asList("Today", "7 Days", "30 Days"), dateRange, sel -> {
            dateRange = sel;
            render();
        }));

        double mult = "30 Days".equals(dateRange) ? 24.5 : ("7 Days".equals(dateRange) ? 6.2 : 1.0);
        double branchSales = 0;
        int branchOrders = 0;
        for (Order o : repo.getOrders()) {
            if (active == null || active.getId().equals(o.getPharmacyId())) {
                branchSales += o.getTotal();
                branchOrders++;
            }
        }
        int pendingRx = 0;
        for (DemoModels.DemoPrescription rx : repo.getPrescriptions()) {
            if ("Pending Review".equalsIgnoreCase(rx.status)) pendingRx++;
        }

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Revenue (" + dateRange + ")", "Active Orders", "Pending Rx"},
                new String[]{
                        CurrencyUtils.formatBdt(Math.max(1250, branchSales) * mult),
                        String.valueOf(Math.max(branchOrders, 1) * (int) Math.max(1, mult)),
                        String.valueOf(pendingRx)
                }));

        // Quick Actions Card
        LinearLayout actions = PortalUiHelper.glassCard(requireContext(), true);
        actions.addView(PortalUiHelper.cardTitle(requireContext(), "Partner Quick Controls"));
        actions.addView(PortalUiHelper.body(requireContext(),
                active != null
                        ? String.format(Locale.US, "DGDA: %s · PCB: %s · Hours: %s",
                        active.getDgdaLicense(), active.getPharmacistReg(), active.getOperatingHours())
                        : "Verified Partner", true));
        actions.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Open Rx Desk", true, v -> {
                    if (getActivity() instanceof PharmacyDashboardActivity) ((PharmacyDashboardActivity) getActivity()).openRxDesk();
                }),
                PortalUiHelper.pillButton(requireContext(), "Inventory", false, v -> {
                    if (getActivity() instanceof PharmacyDashboardActivity) ((PharmacyDashboardActivity) getActivity()).openTab(2);
                }),
                PortalUiHelper.pillButton(requireContext(), "Alerts (" + repo.getNotifications().size() + ")", false, v -> showNotificationsDialog(repo))));
        root.addView(actions);

        // Low Stock Alert Queue
        List<Medicine> lowStock = new ArrayList<>();
        for (Medicine m : repo.getMedicines()) {
            if (m.getStock() <= 8) lowStock.add(m);
        }
        if (!lowStock.isEmpty()) {
            LinearLayout alert = PortalUiHelper.glassCard(requireContext(), false);
            alert.addView(PortalUiHelper.statusBadge(requireContext(), lowStock.size() + " LOW / OUT OF STOCK ALERTS", "warn"));
            for (Medicine m : lowStock) {
                LinearLayout row = PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.body(requireContext(), m.getName() + " (" + m.getStock() + " left)", false),
                        PortalUiHelper.pillButton(requireContext(), "+10 Restock", true, v -> {
                            repo.adjustMedicineStock(m.getId(), 10);
                            Toast.makeText(requireContext(), "Restocked " + m.getName() + " (+10)", Toast.LENGTH_SHORT).show();
                        }));
                alert.addView(row);
            }
            root.addView(alert);
        }

        // Incoming Orders Preview
        LinearLayout qCard = PortalUiHelper.glassCard(requireContext(), false);
        qCard.addView(PortalUiHelper.cardTitle(requireContext(), "Live Order Queue"));
        for (Order o : repo.getOrders()) {
            if (active != null && !active.getId().equals(o.getPharmacyId())) continue;
            LinearLayout row = PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.body(requireContext(), "#" + o.getId() + " · " + o.getCustomerName() + " · " + CurrencyUtils.formatBdt(o.getTotal()) + " (" + o.getStatus() + ")", false),
                    PortalUiHelper.pillButton(requireContext(), "Inspect", true, v -> {
                        Intent i = new Intent(requireContext(), PharmacyOrderDetailActivity.class);
                        i.putExtra(PharmacyOrderDetailActivity.EXTRA_ORDER_ID, o.getId());
                        startActivity(i);
                    }));
            qCard.addView(row);
        }
        root.addView(qCard);
    }

    private void showNotificationsDialog(@NonNull DemoEcosystemRepository repo) {
        StringBuilder sb = new StringBuilder();
        for (DemoModels.NotificationItem n : repo.getNotifications()) {
            sb.append("[").append(n.portal).append("] ").append(n.title).append("\n")
                    .append(n.body).append(" (").append(n.time).append(")\n\n");
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Pharmacy & Ecosystem Notifications")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Close", null)
                .show();
    }
}
