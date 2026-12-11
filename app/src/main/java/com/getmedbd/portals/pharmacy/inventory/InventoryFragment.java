package com.getmedbd.portals.pharmacy.inventory;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Arrays;
import java.util.Locale;

/**
 * Unified Pharmacy Inventory & SKU Catalog Management:
 * Filters (All, Low Stock, Out of Stock, Expiring Soon, Cold-Chain),
 * Add New SKU, Edit Branch Price/Strength, Stock +/- Adjustments, and Bulk CSV UI.
 */
public class InventoryFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String filter = "All";
    private String query = "";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "STOCK & CATALOG CONTROL"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Inventory & Catalog", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        int low = 0, out = 0, cold = 0;
        for (Medicine m : repo.getMedicines()) {
            if (m.getStock() == 0) out++;
            else if (m.getStock() <= 8) low++;
            if (m.isColdChain()) cold++;
        }
        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Total SKUs", "Low Stock", "Out of Stock", "Cold-Chain"},
                new String[]{String.valueOf(repo.getMedicines().size()), String.valueOf(low), String.valueOf(out), String.valueOf(cold)}));

        LinearLayout searchCard = PortalUiHelper.glassCard(requireContext(), false);
        EditText et = new EditText(requireContext());
        PortalUiHelper.styleSearchInput(requireContext(), et, "Search SKU, generic or batch no...");
        et.setText(query);
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                String n = s.toString().trim();
                if (!n.equals(query)) {
                    query = n;
                    renderList(repo);
                }
            }
        });
        searchCard.addView(et);
        searchCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "+ Add Medicine", true, v -> showAddMedicineDialog(repo)),
                PortalUiHelper.pillButton(requireContext(), "Import CSV", false, v -> showBulkDialog("Import Inventory CSV", "Ready to validate batch & expiry rows.")),
                PortalUiHelper.pillButton(requireContext(), "Export", false, v -> showBulkDialog("Export Stock Report", "Generated snapshot of " + repo.getMedicines().size() + " SKUs."))));
        root.addView(searchCard);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("All", "Low Stock", "Out of Stock", "Expiring Soon", "Cold-Chain"),
                filter, f -> {
                    filter = f;
                    render();
                }));

        LinearLayout listWrap = new LinearLayout(requireContext());
        listWrap.setOrientation(LinearLayout.VERTICAL);
        listWrap.setTag("invListWrap");
        root.addView(listWrap);
        renderList(repo);
    }

    private void renderList(@NonNull DemoEcosystemRepository repo) {
        LinearLayout wrap = root.findViewWithTag("invListWrap");
        if (wrap == null) return;
        wrap.removeAllViews();

        for (Medicine m : repo.getMedicines()) {
            if ("Low Stock".equals(filter) && (m.getStock() == 0 || m.getStock() > 8)) continue;
            if ("Out of Stock".equals(filter) && m.getStock() != 0) continue;
            if ("Cold-Chain".equals(filter) && !m.isColdChain()) continue;
            if ("Expiring Soon".equals(filter) && (m.getExpiry() == null || !m.getExpiry().startsWith("2027"))) continue;
            if (!query.isEmpty()) {
                String hay = (m.getName() + " " + m.getGenericName() + " " + m.getBatchNo()).toLowerCase(Locale.US);
                if (!hay.contains(query.toLowerCase(Locale.US))) continue;
            }

            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            String stockTone = m.getStock() == 0 ? "error" : (m.getStock() <= 8 ? "warn" : "accent");
            String stockLabel = m.getStock() == 0 ? "OUT OF STOCK" : (m.getStock() <= 8 ? "LOW: " + m.getStock() : "IN STOCK: " + m.getStock());

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), m.getName() + " · " + CurrencyUtils.formatBdt(m.getBestPrice())),
                    PortalUiHelper.statusBadge(requireContext(), stockLabel, stockTone)));

            TextView meta = PortalUiHelper.body(requireContext(),
                    String.format(Locale.US, "%s (%s) · Batch %s · Exp %s%s",
                            m.getGenericName(), m.getStrength(), m.getBatchNo(), m.getExpiry(),
                            m.isColdChain() ? " · Cold-Chain" : ""),
                    true);
            meta.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, 0);
            card.addView(meta);

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "-1", false, v -> applyStockDelta(repo, m, -1)),
                    PortalUiHelper.pillButton(requireContext(), "+10", true, v -> applyStockDelta(repo, m, 10)),
                    PortalUiHelper.pillButton(requireContext(), "Edit Price", false, v -> showEditPriceDialog(repo, m))));
            wrap.addView(card);
        }
    }

    private void applyStockDelta(@NonNull DemoEcosystemRepository repo, @NonNull Medicine m, int delta) {
        if (AppRuntimeConfig.isProductionMode()) {
            RepositoryProvider.catalog(requireContext()).adjustStockAtomic(
                    m.getId(), delta, delta >= 0 ? "restock" : "manual_adjust",
                    res -> {
                        if (res.status == ServiceResult.Status.LOADING) return;
                        if (res.isSuccess() && res.data != null) {
                            m.setStock(res.data);
                            repo.notifyExternalChange();
                            Toast.makeText(requireContext(), m.getName() + " stock: " + res.data, Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(requireContext(),
                                    res.errorMessage != null ? res.errorMessage : "Stock update failed.",
                                    Toast.LENGTH_LONG).show();
                        }
                    });
            return;
        }
        repo.adjustMedicineStock(m.getId(), delta);
        if (delta > 0) Toast.makeText(requireContext(), "Restocked " + m.getName(), Toast.LENGTH_SHORT).show();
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
        etPrice.setHint("MRP in ৳");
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
                .setTitle("Add Medicine SKU")
                .setView(box)
                .setPositiveButton("Publish SKU", (dialog, which) -> {
                    String n = etName.getText().toString().trim();
                    if (n.isEmpty()) return;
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
                    if (AppRuntimeConfig.isProductionMode()) {
                        RepositoryProvider.catalog(requireContext()).saveMedicineSku(med, res -> {
                            if (res.status == ServiceResult.Status.LOADING) return;
                            if (res.isSuccess()) {
                                repo.notifyExternalChange();
                                Toast.makeText(requireContext(), "Saved SKU to Supabase.", Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(requireContext(),
                                        res.errorMessage != null ? res.errorMessage : "Failed to save SKU.",
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    } else {
                        repo.notifyExternalChange();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showBulkDialog(@NonNull String title, @NonNull String message) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
