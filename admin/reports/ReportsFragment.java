package com.getmedbd.portals.admin.reports;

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
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.Arrays;

/**
 * Admin Marketplace Reports & Operational Analytics: Revenue, Order, Pharmacy, Rider & Customer Metrics.
 */
public class ReportsFragment extends Fragment {

    private LinearLayout root;
    private String reportType = "Revenue";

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
        render();
    }

    private void render() {
        root.removeAllViews();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();

        root.addView(PortalUiHelper.eyebrow(requireContext(), "OPERATIONAL INTELLIGENCE"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Analytics & Reports", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("Revenue", "Orders", "Pharmacies", "Riders", "Customers"),
                reportType, r -> {
                    reportType = r;
                    render();
                }));

        LinearLayout card = PortalUiHelper.glassCard(requireContext(), true);
        card.addView(PortalUiHelper.cardTitle(requireContext(), reportType + " Report Summary (Dhaka Metro)"));
        if ("Revenue".equals(reportType)) {
            card.addView(PortalUiHelper.body(requireContext(),
                    "Monthly GMV Run-Rate: " + CurrencyUtils.formatBdt(1845000)
                            + "\nNet Commission Earned: " + CurrencyUtils.formatBdt(184500)
                            + "\nCold-Chain Share: 34% (+12% MoM)",
                    true));
        } else if ("Orders".equals(reportType)) {
            card.addView(PortalUiHelper.body(requireContext(),
                    "Live Synced Orders: " + repo.getOrders().size()
                            + "\nAvg Express Dispatch: 29 mins\nPrescription Match Accuracy: 95.4%",
                    true));
        } else if ("Pharmacies".equals(reportType)) {
            card.addView(PortalUiHelper.body(requireContext(),
                    "Verified Partners: " + repo.getPharmacies().size()
                            + "\nPending KYC Queue: " + repo.getPendingPharmacies().size()
                            + "\nTop SLA Branch: Lazz Pharma · Mirpur 10 (99.1% on-time)",
                    true));
        } else if ("Riders".equals(reportType)) {
            card.addView(PortalUiHelper.body(requireContext(),
                    "Registered Riders: " + repo.getRiders().size()
                            + "\nAverage Rider Rating: ★ 4.88\nCold-Chain Thermal Compliance: 99.6%",
                    true));
        } else {
            card.addView(PortalUiHelper.body(requireContext(),
                    "Active Dhaka Customers: " + repo.getCustomers().size() + " demo cohorts"
                            + "\nRepeat Rx Refill Rate: 61%\nTop Zones: Mirpur 10, Dhanmondi 27, Gulshan 2",
                    true));
        }
        card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Export CSV Snapshot (Demo)", true, v ->
                        Toast.makeText(requireContext(), "Exported " + reportType + " CSV report (Demo)", Toast.LENGTH_SHORT).show())));
        root.addView(card);
    }
}
