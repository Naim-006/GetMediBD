package com.getmedbd.portals.admin.medicines;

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
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.Arrays;

/**
 * Admin Master Catalog, Category/Brand/Manufacturer Audit & Promotions Manager.
 */
public class AdminMedicinesFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String filter = "All";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "MASTER CATALOG & PROMOS"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Medicines, Brands & Coupons", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("All", "Rx Required", "Cold-Chain", "Coupons"),
                filter, f -> {
                    filter = f;
                    render();
                }));

        if ("Coupons".equals(filter)) {
            for (DemoModels.CouponItem c : repo.getCoupons()) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.cardTitle(requireContext(), c.code + " · " + c.title),
                        PortalUiHelper.statusBadge(requireContext(), c.active ? "ACTIVE" : "PAUSED", c.active ? "accent" : "warn")));
                card.addView(PortalUiHelper.body(requireContext(), c.description, true));
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(), c.active ? "Pause Coupon" : "Activate", !c.active, v -> {
                            c.active = !c.active;
                            repo.notifyExternalChange();
                        })));
                root.addView(card);
            }
            return;
        }

        // Categories & Brands Overview
        LinearLayout catCard = PortalUiHelper.glassCard(requireContext(), false);
        catCard.addView(PortalUiHelper.cardTitle(requireContext(), "Verified Manufacturers & Categories"));
        catCard.addView(PortalUiHelper.body(requireContext(),
                "Brands: Beximco · Incepta · Square · Healthcare Pharma · Radiant Dermacare\nCategories: "
                        + String.join(" · ", repo.getCategories()),
                true));
        root.addView(catCard);

        for (Medicine m : repo.getMedicines()) {
            if ("Rx Required".equals(filter) && !m.isRxRequired()) continue;
            if ("Cold-Chain".equals(filter) && !m.isColdChain()) continue;

            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), m.getName() + " · " + CurrencyUtils.formatBdt(m.getBestPrice())),
                    PortalUiHelper.statusBadge(requireContext(), m.isRxRequired() ? "Rx" : "OTC", m.isRxRequired() ? "warn" : "accent")));
            card.addView(PortalUiHelper.body(requireContext(),
                    m.getGenericName() + " · " + m.getBrand() + " · Batch " + m.getBatchNo() + " · Stock: " + m.getStock(),
                    true));
            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), m.isFeatured() ? "Featured ★" : "Feature on Home", m.isFeatured(), v -> {
                        m.setFeatured(!m.isFeatured());
                        repo.notifyExternalChange();
                        Toast.makeText(requireContext(), m.getName() + (m.isFeatured() ? " pinned to Hero" : " unpinned"), Toast.LENGTH_SHORT).show();
                    })));
            root.addView(card);
        }
    }
}
