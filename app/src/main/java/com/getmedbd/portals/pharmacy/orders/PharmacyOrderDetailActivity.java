package com.getmedbd.portals.pharmacy.orders;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.OrderContract;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityPharmacyOrderDetailBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.OrderTimelineView;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Pharmacy Order Detail & Fulfillment Progression Activity:
 * Accept -> Preparing -> Ready for Rider (syncs live to Rider Portal) -> Delivered or Reject.
 */
public class PharmacyOrderDetailActivity extends BaseActivity implements DemoEcosystemRepository.EcosystemListener {

    public static final String EXTRA_ORDER_ID = "extra_order_id";

    private ActivityPharmacyOrderDetailBinding binding;
    private String orderId = "";

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.PHARMACY;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityPharmacyOrderDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        com.getmedbd.ui.components.GlassMotionHelper.applyTopStatusInsets(binding.pharmacyOrderDetailRoot, 6);
        com.getmedbd.ui.components.GlassMotionHelper.attachSpringPress(binding.btnPharmacyOrderBack);
        binding.btnPharmacyOrderBack.setOnClickListener(v -> finish());

        orderId = getIntent().getStringExtra(EXTRA_ORDER_ID);
        if (orderId == null) orderId = "";
        render();
    }

    @Override
    protected void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        render();
    }

    @Override
    protected void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        render();
    }

    private void render() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        Order order = null;
        for (Order o : repo.getOrders()) {
            if (o.getId().equals(orderId)) {
                order = o;
                break;
            }
        }
        if (order == null) return;
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(this).getSession();
        String scopedId = sess != null ? sess.getScopedEntityId() : null;
        if (scopedId != null && !scopedId.equals(order.getPharmacyId())) {
            Toast.makeText(this, "Access denied: order belongs to another pharmacy.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        final Order target = order;

        binding.tvPharmacyOrderHeader.setText("Order #" + target.getId());
        LinearLayout root = binding.pharmacyOrderDetailContent;
        root.removeAllViews();

        LinearLayout summary = PortalUiHelper.glassCard(this, true);
        String st = target.getStatus() != null ? target.getStatus() : "New Order";
        summary.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.cardTitle(this, target.getCustomerName() + " · " + target.getCustomerArea()),
                PortalUiHelper.statusBadge(this, st.toUpperCase(), "Cancelled".equalsIgnoreCase(st) ? "error" : "accent")));
        summary.addView(PortalUiHelper.body(this,
                "Phone: " + target.getCustomerPhone()
                        + "\nBranch: " + target.getPharmacyName()
                        + "\nPayment: " + target.getPaymentMethod() + "  ·  Total: " + CurrencyUtils.formatBdt(target.getTotal())
                        + "\nRx Check: " + target.getRxStatus() + "  ·  Delivery OTP: " + target.getOtp(),
                true));
        root.addView(summary);

        // Timeline Card
        LinearLayout tlCard = PortalUiHelper.glassCard(this, false);
        tlCard.addView(PortalUiHelper.cardTitle(this, "Fulfillment Timeline"));
        OrderTimelineView tl = new OrderTimelineView(this);
        tl.setStatus(st);
        tlCard.addView(tl);
        root.addView(tlCard);

        // Line Items
        LinearLayout itemsCard = PortalUiHelper.glassCard(this, false);
        itemsCard.addView(PortalUiHelper.cardTitle(this, "Dispensed Medicine Lines"));
        for (Order.OrderItem it : target.getItems()) {
            TextView tv = PortalUiHelper.body(this,
                    it.getQuantity() + "× " + it.getMedicineName() + " (" + it.getPackLabel() + ")  —  "
                            + CurrencyUtils.formatBdt(it.getUnitPrice() * it.getQuantity()), false);
            tv.setPadding(0, PortalUiHelper.dp(this, 6), 0, 0);
            itemsCard.addView(tv);
        }
        root.addView(itemsCard);

        // Partner Actions
        LinearLayout actCard = PortalUiHelper.glassCard(this, true);
        actCard.addView(PortalUiHelper.cardTitle(this, "Pharmacist Actions"));
        actCard.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "Accept", true, v -> pushStatus(repo, target, "Accepted", null)),
                PortalUiHelper.pillButton(this, "Preparing", false, v -> pushStatus(repo, target, "Preparing", null)),
                PortalUiHelper.pillButton(this, "Ready -> Rider", true, v -> pushStatus(repo, target, "Ready for Rider", "Queued for Rider pickup!"))));
        actCard.addView(PortalUiHelper.horizontalWrapRow(this,
                PortalUiHelper.pillButton(this, "Reject Order", false, v -> confirmReject(repo, target))));
        root.addView(actCard);
    }

    private void pushStatus(@NonNull DemoEcosystemRepository repo, @NonNull Order target, @NonNull String nextStatus, String successToast) {
        if (AppRuntimeConfig.isProductionMode()) {
            RepositoryProvider.orders(this).updateOrderStatus(target.getId(), nextStatus, new OrderContract.Callback<Order>() {
                @Override public void onSuccess(@NonNull Order data) {
                    repo.updateOrderStatus(target.getId(), nextStatus, target.getPharmacyName());
                    if (successToast != null) Toast.makeText(PharmacyOrderDetailActivity.this, successToast, Toast.LENGTH_SHORT).show();
                }
                @Override public void onError(@NonNull String message) {
                    Toast.makeText(PharmacyOrderDetailActivity.this, message, Toast.LENGTH_LONG).show();
                }
            });
            return;
        }
        repo.updateOrderStatus(target.getId(), nextStatus, target.getPharmacyName());
        if (successToast != null) Toast.makeText(this, successToast, Toast.LENGTH_SHORT).show();
    }

    private void confirmReject(@NonNull DemoEcosystemRepository repo, @NonNull Order target) {
        final String[] reasons = {"Out of Stock at Branch", "Invalid / Unclear Prescription", "Customer Unreachable"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Reject Order #" + target.getId())
                .setItems(reasons, (dialog, which) -> {
                    repo.updateOrderStatus(target.getId(), "Rejected", target.getPharmacyName() + " (" + reasons[which] + ")");
                    Toast.makeText(this, "Order rejected: " + reasons[which], Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
