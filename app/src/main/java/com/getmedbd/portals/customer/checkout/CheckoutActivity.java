package com.getmedbd.portals.customer.checkout;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.OrderContract;
import com.getmedbd.core.contracts.PaymentContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityCheckoutBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.portals.customer.addresses.AddressActivity;
import com.getmedbd.portals.customer.home.MainActivity;
import com.getmedbd.portals.customer.orders.OrderDetailsActivity;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Multi-Vendor Checkout Flow with Dhaka Address Picker, Delivery Time Slot,
 * bKash / Nagad / Card / COD server payment session initiation & order verification.
 */
public class CheckoutActivity extends BaseActivity {

    private ActivityCheckoutBinding binding;
    private boolean urgent = false;
    private String selectedSlot = "ASAP (25–35m)";
    private String selectedPayment = "bKash";
    private Order lastPlacedOrder;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityCheckoutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.checkoutRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnCheckoutBack);
        GlassMotionHelper.attachSpringPress(binding.btnCheckoutConfirmOrder);

        binding.btnCheckoutBack.setOnClickListener(v -> finish());
        binding.btnCheckoutChangeAddress.setOnClickListener(v ->
                startActivity(new Intent(this, AddressActivity.class))
        );

        binding.switchUrgentDelivery.setOnCheckedChangeListener((buttonView, isChecked) -> {
            urgent = isChecked;
            renderSummary();
        });

        renderTimeSlots();
        renderPaymentMethods();
        renderSummary();

        binding.btnCheckoutConfirmOrder.setOnClickListener(v -> completeOrder("SUCCESS"));
        if (AppRuntimeConfig.isProductionMode()) {
            binding.btnSimulatePending.setVisibility(View.GONE);
            binding.btnSimulateFailure.setVisibility(View.GONE);
        } else {
            binding.btnSimulatePending.setOnClickListener(v -> completeOrder("PENDING"));
            binding.btnSimulateFailure.setOnClickListener(v -> completeOrder("FAILURE"));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindAddress();
    }

    private void bindAddress() {
        DemoModels.DeliveryAddress addr = DemoEcosystemRepository.getInstance().getSelectedAddress();
        if (addr != null) {
            binding.tvCheckoutAddressTitle.setText(addr.label + " · " + addr.area);
            binding.tvCheckoutAddressFull.setText(addr.fullAddress + " · " + addr.phone);
        }
    }

    private void renderTimeSlots() {
        binding.checkoutSlotsRow.removeAllViews();
        List<String> slots = Arrays.asList("ASAP (25–35m)", "Evening 6–9 PM", "Tomorrow 9 AM");
        float d = getResources().getDisplayMetrics().density;
        for (String slot : slots) {
            boolean active = slot.equals(selectedSlot);
            TextView pill = new TextView(this);
            pill.setText(slot);
            pill.setTextSize(11f);
            pill.setTextColor(ContextCompat.getColor(this, active ? R.color.gm_pill_primary_text : R.color.gm_text_secondary));
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(12 * d), Math.round(7 * d), Math.round(12 * d), Math.round(7 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                selectedSlot = slot;
                renderTimeSlots();
            });
            binding.checkoutSlotsRow.addView(pill);
        }
    }

    private void renderPaymentMethods() {
        binding.checkoutPaymentPills.removeAllViews();
        List<String> methods = Arrays.asList("bKash", "Nagad", "Card", "COD");
        float d = getResources().getDisplayMetrics().density;
        for (String pm : methods) {
            boolean active = pm.equals(selectedPayment);
            TextView pill = new TextView(this);
            pill.setText(pm);
            pill.setTextSize(12f);
            pill.setGravity(android.view.Gravity.CENTER);
            pill.setTextColor(ContextCompat.getColor(this, active ? R.color.gm_pill_primary_text : R.color.gm_text_primary));
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_glass_subtle);
            pill.setPadding(0, Math.round(10 * d), 0, Math.round(10 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.setMarginEnd(Math.round(6 * d));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                selectedPayment = pm;
                renderPaymentMethods();
            });
            binding.checkoutPaymentPills.addView(pill);
        }

        if ("bKash".equals(selectedPayment) || "Nagad".equals(selectedPayment)) {
            binding.tvPaymentFormTitle.setText(selectedPayment + " Wallet Number (Gateway Session Verification)");
            binding.etPaymentAccount.setVisibility(View.VISIBLE);
            binding.etPaymentAccount.setHint("+880 1712-449820");
        } else if ("Card".equals(selectedPayment)) {
            binding.tvPaymentFormTitle.setText("Visa / Mastercard (SSLCommerz Gateway Session)");
            binding.etPaymentAccount.setVisibility(View.VISIBLE);
            binding.etPaymentAccount.setHint("Billing reference / phone");
        } else {
            binding.tvPaymentFormTitle.setText("Cash on Delivery — Pay rider in BDT (৳) upon OTP verification");
            binding.etPaymentAccount.setVisibility(View.GONE);
        }
    }

    private void renderSummary() {
        bindAddress();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        double sub = repo.getCartSubtotal();
        double del = repo.getCartDeliveryFee(urgent);
        double cold = repo.getCartColdChainFee();
        double disc = repo.getCartDiscount();
        double total = repo.getCartGrandTotal(urgent);

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.US, "Items (%d): %s\n", repo.getCartTotalCount(), CurrencyUtils.formatBdt(sub)));
        sb.append(String.format(Locale.US, "Delivery (%s): %s\n", selectedSlot, CurrencyUtils.formatBdt(del)));
        if (cold > 0) sb.append(String.format(Locale.US, "Cold-Chain Thermal Pack: %s\n", CurrencyUtils.formatBdt(cold)));
        if (disc > 0) sb.append(String.format(Locale.US, "Coupon (%s): -%s\n", repo.getAppliedCouponCode(), CurrencyUtils.formatBdt(disc)));
        sb.append("Payment: ").append(selectedPayment);
        binding.tvCheckoutSummaryLines.setText(sb.toString());

        binding.tvCheckoutGrandTotal.setText(CurrencyUtils.formatBdt(total));
        binding.btnCheckoutConfirmOrder.setText((AppRuntimeConfig.isProductionMode() ? "Place Order · " : "Confirm Demo Order · ")
                + CurrencyUtils.formatBdt(total));
    }

    private void completeOrder(String outcome) {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        if (repo.getCartItems().isEmpty()) {
            finish();
            return;
        }
        if (AppRuntimeConfig.isProductionMode()) {
            placeRealSupabaseOrder();
            return;
        }
        binding.checkoutFormContainer.setVisibility(View.GONE);
        binding.checkoutResultContainer.setVisibility(View.VISIBLE);

        if ("FAILURE".equals(outcome)) {
            binding.lottieCheckoutResult.setVisibility(View.GONE);
            binding.tvCheckoutResultTitle.setText("Payment Declined (Demo)");
            binding.tvCheckoutResultBody.setText("Simulated gateway failure for " + selectedPayment + ". Your cart items remain safe.");
            binding.btnCheckoutResultPrimary.setText("Retry Payment");
            binding.btnCheckoutResultPrimary.setOnClickListener(v -> {
                binding.checkoutResultContainer.setVisibility(View.GONE);
                binding.checkoutFormContainer.setVisibility(View.VISIBLE);
            });
            binding.btnCheckoutResultSecondary.setOnClickListener(v -> finish());
            return;
        }

        String statusOverride = "PENDING".equals(outcome) ? "Pending Payment" : "";
        lastPlacedOrder = repo.placeDemoOrder(selectedPayment, urgent, selectedSlot, statusOverride);
        binding.lottieCheckoutResult.setVisibility(View.VISIBLE);
        binding.lottieCheckoutResult.playAnimation();

        if ("PENDING".equals(outcome)) {
            binding.tvCheckoutResultTitle.setText("Payment Pending");
            binding.tvCheckoutResultBody.setText("Order #" + lastPlacedOrder.getId() + " saved as Pending Payment (" + selectedPayment + ").\nDelivery OTP: " + lastPlacedOrder.getOtp());
        } else {
            binding.tvCheckoutResultTitle.setText("Order Confirmed");
            binding.tvCheckoutResultBody.setText("Order #" + lastPlacedOrder.getId() + " is now live in Pharmacy Portal!\nTotal: "
                    + CurrencyUtils.formatBdt(lastPlacedOrder.getTotal()) + " · Delivery OTP: " + lastPlacedOrder.getOtp());
        }

        binding.btnCheckoutResultPrimary.setText("Track Order & Invoice →");
        binding.btnCheckoutResultPrimary.setOnClickListener(v -> {
            Intent i = new Intent(this, OrderDetailsActivity.class);
            i.putExtra(OrderDetailsActivity.EXTRA_ORDER_ID, lastPlacedOrder.getId());
            startActivity(i);
            finish();
        });
        binding.btnCheckoutResultSecondary.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        });
    }

    private void placeRealSupabaseOrder() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        CurrentSession sess = AuthSessionManager.getInstance(this).getSession();
        if (sess == null || sess.isGuest()) {
            NavigationCoordinator.routeToRoleLogin(this, PortalRole.CUSTOMER, false);
            return;
        }
        DemoModels.DeliveryAddress addr = repo.getSelectedAddress();
        String customerName = sess.getFullName().isEmpty() ? repo.getCurrentCustomer().getName() : sess.getFullName();
        String customerArea = addr != null ? (addr.area + " · " + addr.fullAddress) : repo.getSelectedArea();
        String customerPhone = (addr != null && !addr.phone.isEmpty()) ? addr.phone : sess.getPhone();
        double grandTotal = repo.getCartGrandTotal(urgent);

        binding.btnCheckoutConfirmOrder.setEnabled(false);
        binding.btnCheckoutConfirmOrder.setText("Submitting to Supabase...");

        RepositoryProvider.orders(this).checkoutCartMultiVendor(
                customerName, customerArea, customerPhone, selectedPayment, urgent, selectedSlot,
                repo.getCartItems(),
                res -> {
                    if (res.status == ServiceResult.Status.LOADING) return;
                    binding.btnCheckoutConfirmOrder.setEnabled(true);
                    binding.btnCheckoutConfirmOrder.setText("Place Order · " + CurrencyUtils.formatBdt(grandTotal));

                    if (res.status == ServiceResult.Status.AUTH_EXPIRED) {
                        android.widget.Toast.makeText(this, res.errorMessage, android.widget.Toast.LENGTH_LONG).show();
                        NavigationCoordinator.routeToRoleLogin(this, PortalRole.CUSTOMER, true);
                        return;
                    }
                    if (!res.isSuccess() || res.data == null || res.data.orderIds.isEmpty()) {
                        showRealFailure(res.errorMessage != null ? res.errorMessage : "Unable to place order.");
                        return;
                    }

                    OrderContract.MultiVendorCheckoutResult checkoutRes = res.data;
                    String primaryOrderId = checkoutRes.orderIds.get(0);
                    PaymentContract.Provider provider = PaymentContract.Provider.fromUiLabel(selectedPayment);

                    if (provider == PaymentContract.Provider.COD) {
                        repo.clearPrivateSessionState(false);
                        showRealSuccess(primaryOrderId, checkoutRes.orderIds.size(), false, null);
                    } else {
                        String idemp = UUID.randomUUID().toString();
                        RepositoryProvider.payments(this).initiatePaymentSession(
                                checkoutRes.checkoutGroupId, checkoutRes.orderIds, provider, grandTotal, idemp,
                                payRes -> {
                                    if (payRes.status == ServiceResult.Status.LOADING) return;
                                    if (!payRes.isSuccess() || payRes.data == null) {
                                        showRealFailure("Order #" + primaryOrderId + " created, payment initiation failed: "
                                                + (payRes.errorMessage != null ? payRes.errorMessage : "Retry payment from Orders."));
                                        return;
                                    }
                                    repo.clearPrivateSessionState(false);
                                    showRealSuccess(primaryOrderId, checkoutRes.orderIds.size(), true, payRes.data.paymentId);
                                }
                        );
                    }
                }
        );
    }

    private void showRealSuccess(String primaryOrderId, int orderCount, boolean awaitingGatewayVerification, String paymentId) {
        binding.checkoutFormContainer.setVisibility(View.GONE);
        binding.checkoutResultContainer.setVisibility(View.VISIBLE);
        binding.lottieCheckoutResult.setVisibility(View.VISIBLE);
        binding.lottieCheckoutResult.playAnimation();
        if (awaitingGatewayVerification) {
            binding.tvCheckoutResultTitle.setText("Payment Verification Pending");
            binding.tvCheckoutResultBody.setText(orderCount + " pharmacy order(s) created (Primary #" + primaryOrderId
                    + ").\nPayment session ID: " + paymentId
                    + "\nYour order stays in Pending Payment until the server verifies the " + selectedPayment + " gateway webhook.");
        } else {
            binding.tvCheckoutResultTitle.setText("Order Confirmed");
            binding.tvCheckoutResultBody.setText(orderCount + " pharmacy order(s) saved in PostgreSQL (Primary #" + primaryOrderId
                    + ").\nVerify your delivery OTP from Order Details when the rider arrives.");
        }
        binding.btnCheckoutResultPrimary.setText("View Order Details →");
        binding.btnCheckoutResultPrimary.setOnClickListener(v -> {
            Intent i = new Intent(this, OrderDetailsActivity.class);
            i.putExtra(OrderDetailsActivity.EXTRA_ORDER_ID, primaryOrderId);
            startActivity(i);
            finish();
        });
        binding.btnCheckoutResultSecondary.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            finish();
        });
    }

    private void showRealFailure(String message) {
        binding.checkoutFormContainer.setVisibility(View.GONE);
        binding.checkoutResultContainer.setVisibility(View.VISIBLE);
        binding.lottieCheckoutResult.setVisibility(View.GONE);
        binding.tvCheckoutResultTitle.setText("Checkout Failed");
        binding.tvCheckoutResultBody.setText(message + "\nYour cart items remain untouched.");
        binding.btnCheckoutResultPrimary.setText("Retry Checkout");
        binding.btnCheckoutResultPrimary.setOnClickListener(v -> {
            binding.checkoutResultContainer.setVisibility(View.GONE);
            binding.checkoutFormContainer.setVisibility(View.VISIBLE);
        });
        binding.btnCheckoutResultSecondary.setOnClickListener(v -> finish());
    }
}
