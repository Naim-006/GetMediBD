package com.getmedbd.portals.pharmacy.earnings;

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
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Order;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Locale;

/**
 * Pharmacy Revenue Summary, Commission Calculation, Best-Selling Analytics & Promotions Manager.
 */
public class EarningsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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
        int commissionPct = repo.getPlatformSettings().commissionPct;

        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        String scopedPharmacyId = sess != null && sess.getScopedEntityId() != null
                ? sess.getScopedEntityId() : repo.getActivePharmacyPortalId();

        double gross = 0;
        for (Order o : repo.getOrders()) {
            if (scopedPharmacyId != null && !scopedPharmacyId.equals(o.getPharmacyId())) continue;
            if (!"Cancelled".equalsIgnoreCase(o.getStatus()) && !"Rejected".equalsIgnoreCase(o.getStatus())) {
                gross += o.getSubtotal();
            }
        }
        double platformCut = Math.round(gross * (commissionPct / 100.0));
        double netPayout = Math.max(0, gross - platformCut);

        root.addView(PortalUiHelper.eyebrow(requireContext(), "SETTLEMENTS & ANALYTICS"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Earnings & Promotions", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Gross Sales", "Platform (" + commissionPct + "%)", "Net Payout"},
                new String[]{
                        CurrencyUtils.formatBdt(gross),
                        CurrencyUtils.formatBdt(platformCut),
                        CurrencyUtils.formatBdt(netPayout)
                }));

        LinearLayout payoutCard = PortalUiHelper.glassCard(requireContext(), true);
        payoutCard.addView(PortalUiHelper.cardTitle(requireContext(), "Settlement Method & Schedule"));
        payoutCard.addView(PortalUiHelper.body(requireContext(),
                "Payout Channel: bKash Merchant + Dutch-Bangla Bank BEFTN\nSettlement Cycle: Every Sunday & Wednesday (Demo)\nCOD Collections Reconciled Automatically.",
                true));
        root.addView(payoutCard);

        LinearLayout analyticsCard = PortalUiHelper.glassCard(requireContext(), false);
        analyticsCard.addView(PortalUiHelper.cardTitle(requireContext(), "Top Moving Categories (Dhaka)"));
        analyticsCard.addView(PortalUiHelper.body(requireContext(),
                "1. Vitamins & Cold-Chain Drops  —  38% revenue\n2. Gastro Care (Seclo / Sergel)  —  27% revenue\n3. Daily Relief & Allergy  —  22% revenue\n4. Derm & Topical Serums  —  13% revenue",
                true));
        root.addView(analyticsCard);

        LinearLayout promoCard = PortalUiHelper.glassCard(requireContext(), false);
        promoCard.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.cardTitle(requireContext(), "Active Store Coupons"),
                PortalUiHelper.pillButton(requireContext(), "+ Create Promo", true, v -> showCreatePromoDialog(repo))));
        for (DemoModels.CouponItem c : repo.getCoupons()) {
            TextView tv = PortalUiHelper.body(requireContext(),
                    String.format(Locale.US, "• %s — %s (Min ৳%.0f) · %s",
                            c.code, c.title, c.minOrder, c.active ? "ACTIVE" : "PAUSED"),
                    true);
            tv.setPadding(0, PortalUiHelper.dp(requireContext(), 5), 0, 0);
            promoCard.addView(tv);
        }
        root.addView(promoCard);
    }

    private void showCreatePromoDialog(@NonNull DemoEcosystemRepository repo) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = PortalUiHelper.dp(requireContext(), 18);
        box.setPadding(p, p, p, PortalUiHelper.dp(requireContext(), 8));

        EditText etCode = new EditText(requireContext());
        etCode.setHint("Promo Code (e.g., LAZZ15)");
        EditText etTitle = new EditText(requireContext());
        etTitle.setHint("Offer Title");
        EditText etPct = new EditText(requireContext());
        etPct.setHint("Discount % (e.g., 15)");
        etPct.setText("15");

        box.addView(etCode);
        box.addView(etTitle);
        box.addView(etPct);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Create Branch Promotion")
                .setView(box)
                .setPositiveButton("Launch Promo", (dialog, which) -> {
                    String code = etCode.getText().toString().trim().toUpperCase(Locale.US);
                    if (code.isEmpty()) code = "PHARMA15";
                    int pct = 15;
                    try { pct = Integer.parseInt(etPct.getText().toString().trim()); } catch (Exception ignored) {}
                    repo.getCoupons().add(0, new DemoModels.CouponItem(
                            code,
                            etTitle.getText().toString().trim().isEmpty() ? pct + "% Branch Discount" : etTitle.getText().toString().trim(),
                            pct + "% off orders above ৳250",
                            pct, 0, 250, true));
                    repo.notifyExternalChange();
                    Toast.makeText(requireContext(), "Promo " + code + " live in Customer Cart!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
