package com.getmedbd.portals.customer.orders;

import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityOrderDetailsBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Order;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.Locale;

/**
 * Order Details, Vertical Timeline, Simulated Live Map/Rider Tracking,
 * Contact Rider, Cancellation, Refund Request, Review, and Invoice Preview Activity.
 */
public class OrderDetailsActivity extends BaseActivity implements DemoEcosystemRepository.EcosystemListener {

    public static final String EXTRA_ORDER_ID = "extra_order_id";

    private ActivityOrderDetailsBinding binding;
    private Order order;
    private String orderId;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityOrderDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        orderId = getIntent().getStringExtra(EXTRA_ORDER_ID);
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(this).getSession();
        if (sess != null && orderId != null) {
            for (Order candidate : DemoEcosystemRepository.getInstance().getOrders()) {
                if (orderId.equals(candidate.getId())
                        && candidate.getUserId() != null
                        && !candidate.getUserId().equals(sess.getUserId())) {
                    Toast.makeText(this, "Access denied: you can only view your own orders.", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
            }
        }
        GlassMotionHelper.applyTopStatusInsets(binding.orderDetailRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnOrderDetailBack);
        GlassMotionHelper.attachSpringPress(binding.btnOrderInvoice);
        GlassMotionHelper.attachSpringPress(binding.btnCallRider);
        GlassMotionHelper.attachSpringPress(binding.btnOrderReview);
        GlassMotionHelper.attachSpringPress(binding.btnOrderRefund);
        GlassMotionHelper.attachSpringPress(binding.btnOrderCancel);

        binding.btnOrderDetailBack.setOnClickListener(v -> finish());
        bindOrder();

        binding.btnCallRider.setOnClickListener(v -> {
            String phone = order != null ? order.getRiderPhone() : "+880 1711-009281";
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
        });

        binding.btnOrderInvoice.setOnClickListener(v -> showInvoiceDialog());
        binding.btnOrderCancel.setOnClickListener(v -> confirmCancel());
        binding.btnOrderRefund.setOnClickListener(v -> showRefundDialog());
        binding.btnOrderReview.setOnClickListener(v -> showReviewDialog());
    }

    @Override
    protected void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        bindOrder();
    }

    @Override
    protected void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() { bindOrder(); }

    private void bindOrder() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        order = null;
        for (Order o : repo.getOrders()) {
            if (o.getId().equals(orderId)) { order = o; break; }
        }
        if (order == null && !repo.getOrders().isEmpty()) order = repo.getOrders().get(0);
        if (order == null) { finish(); return; }

        binding.tvOrderDetailId.setText("Order #" + order.getId());
        binding.tvOrderStatusHeader.setText(order.getStatus() + " · " + order.getPharmacyName());
        binding.tvOrderDetailOtp.setText(order.getOtp());
        binding.tvOrderRiderName.setText("Rider: " + order.getRiderName());
        binding.tvOrderColdTemp.setText(order.isColdChain()
                ? "Cold-Chain Sensor (Demo): " + order.getTempReading() + " · Dhaka Express"
                : "Standard Express Parcel · " + order.getCustomerArea());
        binding.orderTimelineView.setStatus(order.getStatus());

        StringBuilder sb = new StringBuilder();
        sb.append("Pharmacy: ").append(order.getPharmacyName()).append("\n");
        sb.append("Payment: ").append(order.getPaymentMethod()).append(" · Rx: ").append(order.getRxStatus()).append("\n\n");
        for (Order.OrderItem it : order.getItems()) {
            sb.append(String.format(Locale.US, "%d× %s (%s) — %s\n",
                    it.getQuantity(), it.getMedicineName(), it.getPackLabel(), CurrencyUtils.formatBdt(it.getUnitPrice() * it.getQuantity())));
        }
        sb.append(String.format(Locale.US, "\nSubtotal: %s\nDelivery: %s",
                CurrencyUtils.formatBdt(order.getSubtotal()), CurrencyUtils.formatBdt(order.getDeliveryFee())));
        if (order.getColdSurcharge() > 0) sb.append("\nCold-Chain Pack: ").append(CurrencyUtils.formatBdt(order.getColdSurcharge()));
        if (order.getDiscount() > 0) sb.append("\nDiscount: -").append(CurrencyUtils.formatBdt(order.getDiscount()));
        sb.append("\nGrand Total: ").append(CurrencyUtils.formatBdt(order.getTotal()));
        binding.tvOrderReceiptText.setText(sb.toString());
    }

    private void showInvoiceDialog() {
        if (order == null) return;
        new AlertDialog.Builder(this)
                .setTitle("Invoice · #" + order.getId())
                .setMessage(binding.tvOrderReceiptText.getText() + "\n\n[Demo Invoice Preview — DGDA Compliant Marketplace]")
                .setPositiveButton("Close", null)
                .show();
    }

    private void confirmCancel() {
        if (order == null) return;
        if ("Delivered".equalsIgnoreCase(order.getStatus()) || "Cancelled".equalsIgnoreCase(order.getStatus())) {
            Toast.makeText(this, "Order already " + order.getStatus(), Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Cancel Order #" + order.getId() + "?")
                .setMessage("This updates the order status across Customer, Pharmacy, and Admin portals.")
                .setPositiveButton("Confirm Cancel", (d, w) -> {
                    DemoEcosystemRepository.getInstance().updateOrderStatus(order.getId(), "Cancelled", "Customer");
                    Toast.makeText(this, "Order cancelled", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Keep Order", null)
                .show();
    }

    private void showRefundDialog() {
        if (order == null) return;
        final EditText input = new EditText(this);
        input.setHint("Reason for return or refund request...");
        new AlertDialog.Builder(this)
                .setTitle("Return / Refund Request")
                .setView(input)
                .setPositiveButton("Submit Request", (d, w) -> {
                    String reason = input.getText().toString().trim();
                    if (reason.isEmpty()) reason = "Customer requested return/refund review";
                    DemoEcosystemRepository.getInstance().getDisputes().add(0,
                            new com.getmedbd.db.demo.DemoModels.DisputeTicket(
                                    "DSP-" + (410 + DemoEcosystemRepository.getInstance().getDisputes().size()),
                                    order.getId(), order.getCustomerName(), order.getPharmacyName(),
                                    reason, order.getTotal(), "Medium", "Open", "Just now"));
                    DemoEcosystemRepository.getInstance().notifyExternalChange();
                    Toast.makeText(this, "Refund ticket sent to Admin Operations!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showReviewDialog() {
        if (order == null) return;
        final EditText input = new EditText(this);
        input.setHint("Share delivery & packaging feedback...");
        new AlertDialog.Builder(this)
                .setTitle("Rate " + order.getPharmacyName())
                .setView(input)
                .setPositiveButton("Submit ★ 5.0", (d, w) -> {
                    String msg = input.getText().toString().trim();
                    if (msg.isEmpty()) msg = "Fast express delivery and verified packaging.";
                    DemoEcosystemRepository.getInstance().addReview(order.getPharmacyId(), 5.0, msg);
                    Toast.makeText(this, "Review published to Storefront!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
