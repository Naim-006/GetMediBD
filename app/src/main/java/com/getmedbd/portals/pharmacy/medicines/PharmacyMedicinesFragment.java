package com.getmedbd.portals.pharmacy.medicines;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Pharmacy Product Catalog Management: Add new medicine SKU, edit branch price,
 * toggle availability, and sync live with Customer Portal Explore grid.
 */
public class PharmacyMedicinesFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "CATALOG & PRICING"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Pharmacy SKU Catalog", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        LinearLayout headerCard = PortalUiHelper.glassCard(requireContext(), true);
        headerCard.addView(PortalUiHelper.cardTitle(requireContext(), "Manage Storefront SKUs"));
        headerCard.addView(PortalUiHelper.body(requireContext(), "New medicines added here immediately appear in Customer Explore & Medicine Details.", true));
        headerCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "+ Add New Medicine SKU", true, v -> showAddMedicineDialog(repo))));
        root.addView(headerCard);

        for (Medicine m : repo.getMedicines()) {
            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), m.getName() + " · " + CurrencyUtils.formatBdt(m.getBestPrice())),
                    PortalUiHelper.statusBadge(requireContext(), m.isRxRequired() ? "Rx" : "OTC", m.isRxRequired() ? "warn" : "accent")));

            card.addView(PortalUiHelper.body(requireContext(),
                    m.getGenericName() + " · " + m.getStrength() + " · " + m.getBrand() + "\nCategory: " + m.getCategory() + " · Stock: " + m.getStock(),
                    true));

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Edit Price / Strength", false, v -> showEditPriceDialog(repo, m)),
                    PortalUiHelper.pillButton(requireContext(), "+10 Units", true, v -> repo.adjustMedicineStock(m.getId(), 10))));
            root.addView(card);
        }
    }

    private void showAddMedicineDialog(@NonNull DemoEcosystemRepository repo) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = PortalUiHelper.dp(requireContext(), 18);
        box.setPadding(p, p, p, PortalUiHelper.dp(requireContext(), 8));

        EditText etName = new EditText(requireContext());
        etName.setHint("Medicine Name (e.g., Monas 10mg)");
        EditText etGeneric = new EditText(requireContext());
        etGeneric.setHint("Generic (e.g., Montelukast)");
        EditText etStrength = new EditText(requireContext());
        etStrength.setHint("Strength & Pack (e.g., 10mg · 10 Tabs)");
        EditText etPrice = new EditText(requireContext());
        etPrice.setHint("MRP in ৳ (e.g., 165)");
        etPrice.setText("165");
        EditText etStock = new EditText(requireContext());
        etStock.setHint("Initial Stock");
        etStock.setText("45");

        box.addView(etName);
        box.addView(etGeneric);
        box.addView(etStrength);
        box.addView(etPrice);
        box.addView(etStock);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Add Medicine to Catalog")
                .setView(box)
                .setPositiveButton("Publish SKU", (dialog, which) -> {
                    String n = etName.getText().toString().trim();
                    if (n.isEmpty()) {
                        Toast.makeText(requireContext(), "Enter a medicine name", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    double price = 150;
                    int stock = 30;
                    try { price = Double.parseDouble(etPrice.getText().toString().trim()); } catch (Exception ignored) {}
                    try { stock = Integer.parseInt(etStock.getText().toString().trim()); } catch (Exception ignored) {}
                    repo.addDemoMedicineToCatalog(
                            n,
                            etGeneric.getText().toString().trim().isEmpty() ? "Generic Formula" : etGeneric.getText().toString().trim(),
                            etStrength.getText().toString().trim().isEmpty() ? "Standard Pack" : etStrength.getText().toString().trim(),
                            "Daily Relief",
                            price, stock, "GMB-2609");
                    Toast.makeText(requireContext(), "Published " + n, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showEditPriceDialog(@NonNull DemoEcosystemRepository repo, @NonNull Medicine med) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = PortalUiHelper.dp(requireContext(), 18);
        box.setPadding(p, p, p, PortalUiHelper.dp(requireContext(), 8));

        EditText etPrice = new EditText(requireContext());
        etPrice.setHint("Price (৳)");
        etPrice.setText(String.valueOf(Math.round(med.getBestPrice())));
        EditText etStrength = new EditText(requireContext());
        etStrength.setHint("Strength / Pack");
        etStrength.setText(med.getStrength());

        box.addView(etPrice);
        box.addView(etStrength);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Update " + med.getName())
                .setView(box)
                .setPositiveButton("Save", (dialog, which) -> {
                    try {
                        double pVal = Double.parseDouble(etPrice.getText().toString().trim());
                        med.setPrice(pVal);
                        if (!med.getOffers().isEmpty()) med.getOffers().get(0).setPrice(pVal);
                    } catch (Exception ignored) {}
                    String s = etStrength.getText().toString().trim();
                    if (!s.isEmpty()) med.setStrength(s);
                    repo.notifyExternalChange();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
