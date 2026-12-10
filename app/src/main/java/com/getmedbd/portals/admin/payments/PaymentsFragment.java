package com.getmedbd.portals.admin.payments;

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
import com.getmedbd.db.models.Order;
import com.getmedbd.ui.components.PortalUiHelper;

/**
 * Admin Payment & COD Settlement Ledger across bKash, Nagad, Card & Cash-on-Delivery.
 */
public class PaymentsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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

        double online = 0, cod = 0;
        for (Order o : repo.getOrders()) {
            if ("Cancelled".equalsIgnoreCase(o.getStatus())) continue;
            if ("COD".equalsIgnoreCase(o.getPaymentMethod())) cod += o.getTotal();
            else online += o.getTotal();
        }
        int pct = repo.getPlatformSettings().commissionPct;
        double platformFee = Math.round((online + cod) * (pct / 100.0));

        root.addView(PortalUiHelper.eyebrow(requireContext(), "SETTLEMENT LEDGER"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Payments & COD Reconciliation", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Digital (bKash/Nagad)", "COD Collected", "Platform Fee (" + pct + "%)"},
                new String[]{
                        CurrencyUtils.formatBdt(online),
                        CurrencyUtils.formatBdt(cod),
                        CurrencyUtils.formatBdt(platformFee)
                }));

        for (Order o : repo.getOrders()) {
            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), "#" + o.getId() + " · " + CurrencyUtils.formatBdt(o.getTotal())),
                    PortalUiHelper.statusBadge(requireContext(), o.getPaymentMethod(), "COD".equalsIgnoreCase(o.getPaymentMethod()) ? "warn" : "accent")));
            card.addView(PortalUiHelper.body(requireContext(),
                    o.getPharmacyName() + " · Order State: " + o.getStatus(), true));
            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Verify Settlement", true, v ->
                            Toast.makeText(requireContext(), "Marked #" + o.getId() + " reconciled (Demo)", Toast.LENGTH_SHORT).show())));
            root.addView(card);
        }
    }
}
