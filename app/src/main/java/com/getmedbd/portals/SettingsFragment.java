package com.getmedbd.portals.superintendent.settings;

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
import com.getmedbd.db.models.Order;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * SuperAdmin Platform Financial Settings, Fee & Commission Controls,
 * Payment Gateways & Global Financial Monitoring.
 */
public class SettingsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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
        final DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        final DemoModels.PlatformSettings ps = repo.getPlatformSettings();

        double gmv = 0;
        for (Order o : repo.getOrders()) {
            if (!"Cancelled".equalsIgnoreCase(o.getStatus())) gmv += o.getTotal();
        }
        double commissionEarned = Math.round(gmv * (ps.commissionPct / 100.0));

        root.addView(PortalUiHelper.eyebrow(requireContext(), "ECONOMICS & GATEWAY RULES"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Platform Fees & Financials", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Commission", "Express Fee", "Cold-Chain", "Net Platform"},
                new String[]{
                        ps.commissionPct + "%",
                        CurrencyUtils.formatBdt(ps.expressDeliveryFee),
                        CurrencyUtils.formatBdt(ps.coldChainSurcharge),
                        CurrencyUtils.formatBdt(commissionEarned)
                }));

        // Financial Rule Confirmation Buttons
        LinearLayout feeCard = PortalUiHelper.glassCard(requireContext(), true);
        feeCard.addView(PortalUiHelper.cardTitle(requireContext(), "Marketplace Fee Configuration"));
        feeCard.addView(PortalUiHelper.body(requireContext(), "Changes take effect immediately in Customer Checkout & Pharmacy Earnings (confirmation required).", true));
        feeCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Commission: 8%", ps.commissionPct == 8, v -> confirmCommission(repo, ps, 8)),
                PortalUiHelper.pillButton(requireContext(), "10%", ps.commissionPct == 10, v -> confirmCommission(repo, ps, 10)),
                PortalUiHelper.pillButton(requireContext(), "12%", ps.commissionPct == 12, v -> confirmCommission(repo, ps, 12))));
        feeCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Express ৳40", ps.expressDeliveryFee == 40, v -> confirmDeliveryFee(repo, ps, 40)),
                PortalUiHelper.pillButton(requireContext(), "Express ৳50", ps.expressDeliveryFee == 50, v -> confirmDeliveryFee(repo, ps, 50)),
                PortalUiHelper.pillButton(requireContext(), "Cold +৳25", ps.coldChainSurcharge == 25, v -> confirmColdFee(repo, ps, 25)),
                PortalUiHelper.pillButton(requireContext(), "Cold +৳35", ps.coldChainSurcharge == 35, v -> confirmColdFee(repo, ps, 35))));
        root.addView(feeCard);

        // Payment Gateways & Financial Export
        LinearLayout gwCard = PortalUiHelper.glassCard(requireContext(), false);
        gwCard.addView(PortalUiHelper.cardTitle(requireContext(), "Payment Gateways & Settlement Export"));
        gwCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "bKash: " + (ps.bkashEnabled ? "ON" : "OFF"), ps.bkashEnabled, v -> {
                    ps.bkashEnabled = !ps.bkashEnabled;
                    repo.savePlatformSettingsChange();
                }),
                PortalUiHelper.pillButton(requireContext(), "Nagad: " + (ps.nagadEnabled ? "ON" : "OFF"), ps.nagadEnabled, v -> {
                    ps.nagadEnabled = !ps.nagadEnabled;
                    repo.savePlatformSettingsChange();
                }),
                PortalUiHelper.pillButton(requireContext(), "COD: " + (ps.codEnabled ? "ON" : "OFF"), ps.codEnabled, v -> {
                    ps.codEnabled = !ps.codEnabled;
                    repo.savePlatformSettingsChange();
                })));
        final double gmvFinal = gmv;
        final double commissionEarnedFinal = commissionEarned;
        gwCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Share Financial Ledger (CSV)", true, v -> shareLedgerCsv(repo, ps, gmvFinal, commissionEarnedFinal))));
        root.addView(gwCard);

        // Gemini AI Prescription OCR Control
        LinearLayout ocrCard = PortalUiHelper.glassCard(requireContext(), true);
        ocrCard.addView(PortalUiHelper.cardTitle(requireContext(), "Gemini AI Prescription OCR"));
        String activeModel = (ps.ocrModel != null && !ps.ocrModel.isEmpty()) ? ps.ocrModel : "gemini-3.5-flash-lite";
        String keyStatus = !com.getmedbd.BuildConfig.GEMINI_API_KEY.isEmpty() ? "Active (secured build key)" : "Not Configured";
        ocrCard.addView(PortalUiHelper.body(requireContext(),
                "Status: " + (ps.aiOcrSimulationEnabled ? "ENABLED" : "DISABLED")
                        + " · Model: " + activeModel + "\nAPI Key: " + keyStatus, true));
        ocrCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "AI OCR: " + (ps.aiOcrSimulationEnabled ? "ON" : "OFF"), ps.aiOcrSimulationEnabled, v -> {
                    ps.aiOcrSimulationEnabled = !ps.aiOcrSimulationEnabled;
                    String actor = currentActor();
                    repo.logAudit("SuperAdmin", actor, "Gemini OCR -> " + ps.aiOcrSimulationEnabled);
                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(requireContext(), "SuperAdmin", actor, "Gemini OCR -> " + ps.aiOcrSimulationEnabled);
                    repo.savePlatformSettingsChange();
                    Toast.makeText(requireContext(), "AI Prescription OCR " + (ps.aiOcrSimulationEnabled ? "Enabled" : "Disabled"), Toast.LENGTH_SHORT).show();
                }),
                PortalUiHelper.pillButton(requireContext(), "gemini-3.5-flash-lite", "gemini-3.5-flash-lite".equals(activeModel), v -> {
                    ps.ocrModel = "gemini-3.5-flash-lite";
                    repo.savePlatformSettingsChange();
                }),
                PortalUiHelper.pillButton(requireContext(), "gemini-3.5-flash", "gemini-3.5-flash".equals(activeModel), v -> {
                    ps.ocrModel = "gemini-3.5-flash";
                    repo.savePlatformSettingsChange();
                })));
        root.addView(ocrCard);
    }

    @NonNull
    private String currentActor() {
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        return (sess != null && !sess.getFullName().isEmpty()) ? sess.getFullName() : "SuperAdmin";
    }

    private void shareLedgerCsv(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.PlatformSettings ps, double gmv, double commissionEarned) {
        StringBuilder csv = new StringBuilder("order_id,pharmacy,status,payment_method,total_bdt\n");
        for (Order o : repo.getOrders()) {
            csv.append(o.getId()).append(",")
                    .append("\"").append(o.getPharmacyName().replace("\"", "'")).append("\",")
                    .append(o.getStatus()).append(",")
                    .append(o.getPaymentMethod()).append(",")
                    .append(Math.round(o.getTotal())).append("\n");
        }
        csv.append("\nSUMMARY,GMV=").append(Math.round(gmv))
                .append(",CommissionPct=").append(ps.commissionPct)
                .append(",PlatformNet=").append(Math.round(commissionEarned));
        android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(android.content.Intent.EXTRA_SUBJECT, "GetMediBD Financial Ledger");
        share.putExtra(android.content.Intent.EXTRA_TEXT, csv.toString());
        startActivity(android.content.Intent.createChooser(share, "Export Financial Ledger"));
    }

    private void confirmCommission(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.PlatformSettings ps, int nextPct) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Change Platform Commission to " + nextPct + "%?")
                .setMessage("This updates settlement projections across all Pharmacy partner consoles.")
                .setPositiveButton("Apply", (d, w) -> {
                    ps.commissionPct = nextPct;
                    String actor = currentActor();
                    repo.logAudit("SuperAdmin", actor, "Changed commission -> " + nextPct + "%");
                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(requireContext(), "SuperAdmin", actor, "Changed commission -> " + nextPct + "%");
                    repo.savePlatformSettingsChange();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmDeliveryFee(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.PlatformSettings ps, double fee) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Set Express Fee to " + CurrencyUtils.formatBdt(fee) + "?")
                .setPositiveButton("Apply", (d, w) -> {
                    ps.expressDeliveryFee = fee;
                    String actor = currentActor();
                    repo.logAudit("SuperAdmin", actor, "Express fee -> ৳" + Math.round(fee));
                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(requireContext(), "SuperAdmin", actor, "Express fee -> ৳" + Math.round(fee));
                    repo.savePlatformSettingsChange();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmColdFee(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.PlatformSettings ps, double fee) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Set Cold-Chain Surcharge to " + CurrencyUtils.formatBdt(fee) + "?")
                .setPositiveButton("Apply", (d, w) -> {
                    ps.coldChainSurcharge = fee;
                    String actor = currentActor();
                    repo.logAudit("SuperAdmin", actor, "Cold-chain surcharge -> ৳" + Math.round(fee));
                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(requireContext(), "SuperAdmin", actor, "Cold-chain surcharge -> ৳" + Math.round(fee));
                    repo.savePlatformSettingsChange();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
