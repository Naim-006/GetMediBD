package com.getmedbd.portals.customer.cart;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.SheetCartBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.portals.customer.checkout.CheckoutActivity;
import com.getmedbd.portals.customer.home.MainActivity;
import com.getmedbd.ui.components.FloatingGlassBottomNav;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * Multi-Vendor Cart Bottom Sheet with pharmacy grouping, Saved-for-Later, and Coupon Picker.
 */
public class CartBottomSheetDialogFragment extends BottomSheetDialogFragment {

    private SheetCartBinding binding;
    private CartAdapter adapter;

    @Override
    public int getTheme() { return R.style.ThemeOverlay_GetMediBD_GlassBottomSheet; }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(d -> {
            BottomSheetBehavior<?> behavior = dialog.getBehavior();
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        });
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = SheetCartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        GlassMotionHelper.attachSpringPress(binding.btnCartClose);
        GlassMotionHelper.attachSpringPress(binding.btnApplyPromo);
        GlassMotionHelper.attachSpringPress(binding.btnProceedToCheckout);

        binding.btnCartClose.setOnClickListener(v -> dismiss());

        adapter = new CartAdapter(this::renderAll);
        binding.rvCartItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCartItems.setAdapter(adapter);

        binding.btnApplyPromo.setOnClickListener(v -> {
            String code = binding.etPromoCode.getText() != null ? binding.etPromoCode.getText().toString() : "";
            applyCoupon(code);
        });

        binding.btnProceedToCheckout.setOnClickListener(v -> {
            dismiss();
            startActivity(new Intent(requireContext(), CheckoutActivity.class));
        });

        renderAll();
    }

    private void applyCoupon(String code) {
        if (DemoEcosystemRepository.getInstance().applyCoupon(code)) {
            GlassMotionHelper.popScale(binding.tvCartGrandTotal);
            Toast.makeText(requireContext(), "Coupon applied!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(requireContext(), "Invalid code or minimum order not met (try MEDI10)", Toast.LENGTH_SHORT).show();
        }
        renderAll();
    }

    private void renderAll() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        renderCoupons();
        renderSavedForLater();

        if (repo.getCartItems().isEmpty()) {
            binding.cartContentScroll.setVisibility(View.GONE);
            binding.cartEmptyState.setVisibility(View.VISIBLE);
            binding.cartEmptyState.bind(
                    R.drawable.ic_gm_bag,
                    "Your Cart Is Empty",
                    "Browse verified pharmacies across Dhaka for genuine medicines.",
                    "Browse Medicines",
                    v -> {
                        dismiss();
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).openTab(FloatingGlassBottomNav.Tab.EXPLORE);
                        }
                    }
            );
            return;
        }

        binding.cartEmptyState.setVisibility(View.GONE);
        binding.cartContentScroll.setVisibility(View.VISIBLE);

        double subtotal = repo.getCartSubtotal();
        double delivery = repo.getCartDeliveryFee(false);
        double cold = repo.getCartColdChainFee();
        double discount = repo.getCartDiscount();
        double total = repo.getCartGrandTotal(false);

        binding.tvCartSubtotal.setText(CurrencyUtils.formatBdt(subtotal));
        binding.tvCartDeliveryFee.setText(CurrencyUtils.formatBdt(delivery));

        binding.rowCartColdChain.setVisibility(cold > 0 ? View.VISIBLE : View.GONE);
        binding.tvCartColdFee.setText(CurrencyUtils.formatBdt(cold));

        if (discount > 0) {
            binding.rowCartDiscount.setVisibility(View.VISIBLE);
            binding.tvCartDiscountLabel.setText("Coupon (" + repo.getAppliedCouponCode() + ")");
            binding.tvCartDiscount.setText("-" + CurrencyUtils.formatBdt(discount));
            binding.btnApplyPromo.setText("Applied");
        } else {
            binding.rowCartDiscount.setVisibility(View.GONE);
            binding.btnApplyPromo.setText("Apply");
        }

        binding.tvCartGrandTotal.setText(CurrencyUtils.formatBdt(total));
        binding.btnProceedToCheckout.setText("Proceed to Checkout · " + CurrencyUtils.formatBdt(total));
    }

    private void renderCoupons() {
        binding.cartCouponsChipsRow.removeAllViews();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        float d = getResources().getDisplayMetrics().density;
        for (DemoModels.CouponItem c : repo.getCoupons()) {
            if (!c.active) continue;
            boolean active = c.code.equals(repo.getAppliedCouponCode());
            TextView chip = new TextView(requireContext());
            chip.setText(c.code + " · " + c.title);
            chip.setTextSize(11f);
            chip.setTextColor(ContextCompat.getColor(requireContext(), active ? R.color.gm_pill_primary_text : R.color.gm_text_primary));
            chip.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_glass_subtle);
            chip.setPadding(Math.round(12 * d), Math.round(7 * d), Math.round(12 * d), Math.round(7 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                binding.etPromoCode.setText(c.code);
                applyCoupon(c.code);
            });
            binding.cartCouponsChipsRow.addView(chip);
        }
    }

    private void renderSavedForLater() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        if (repo.getSavedForLater().isEmpty()) {
            binding.cartSavedSection.setVisibility(View.GONE);
            return;
        }
        binding.cartSavedSection.setVisibility(View.VISIBLE);
        binding.cartSavedItemsContainer.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (DemoModels.CartItem s : repo.getSavedForLater()) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);
            row.setBackgroundResource(R.drawable.bg_glass_subtle);
            int p = Math.round(12 * d);
            row.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(6 * d);
            row.setLayoutParams(lp);

            TextView tv = new TextView(requireContext());
            tv.setText(s.medicine.getName() + " (" + CurrencyUtils.formatBdt(s.unitPrice) + ")");
            tv.setTextSize(12f);
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView move = new TextView(requireContext());
            move.setText("Move to Cart");
            move.setTextSize(11f);
            move.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_soft_sage));
            move.setOnClickListener(v -> {
                repo.moveSavedToCart(s);
                adapter.rebuild();
                renderAll();
            });

            row.addView(tv);
            row.addView(move);
            binding.cartSavedItemsContainer.addView(row);
        }
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
