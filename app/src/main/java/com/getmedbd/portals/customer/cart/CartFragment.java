package com.getmedbd.portals.customer.cart;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.FragmentCartBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.portals.customer.checkout.CheckoutActivity;
import com.getmedbd.portals.customer.home.MainActivity;
import com.getmedbd.ui.components.FloatingGlassBottomNav;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Full-screen Shopping Cart Fragment backed by DemoEcosystemRepository.
 */
public class CartFragment extends Fragment {

    private FragmentCartBinding binding;
    private CartAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCartBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.cartFragmentContent.getRoot(), 6);
        binding.cartFragmentContent.btnCartClose.setVisibility(View.GONE);

        adapter = new CartAdapter(this::renderSummary);
        binding.cartFragmentContent.rvCartItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.cartFragmentContent.rvCartItems.setAdapter(adapter);

        binding.cartFragmentContent.btnApplyPromo.setOnClickListener(v -> {
            String code = binding.cartFragmentContent.etPromoCode.getText() != null
                    ? binding.cartFragmentContent.etPromoCode.getText().toString() : "";
            if (DemoEcosystemRepository.getInstance().applyCoupon(code)) {
                Toast.makeText(requireContext(), "Coupon applied", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Try MEDI10 or WELCOME50", Toast.LENGTH_SHORT).show();
            }
            renderSummary();
        });

        binding.cartFragmentContent.btnProceedToCheckout.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), CheckoutActivity.class))
        );

        renderSummary();
    }

    private void renderSummary() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        if (repo.getCartItems().isEmpty()) {
            binding.cartFragmentContent.cartContentScroll.setVisibility(View.GONE);
            binding.cartFragmentContent.cartEmptyState.setVisibility(View.VISIBLE);
            binding.cartFragmentContent.cartEmptyState.bind(
                    R.drawable.ic_gm_bag,
                    "Your Cart Is Empty",
                    "Browse verified pharmacies across Dhaka for genuine medicines.",
                    "Explore Medicines",
                    v -> {
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).openTab(FloatingGlassBottomNav.Tab.EXPLORE);
                        }
                    }
            );
            return;
        }
        binding.cartFragmentContent.cartEmptyState.setVisibility(View.GONE);
        binding.cartFragmentContent.cartContentScroll.setVisibility(View.VISIBLE);
        binding.cartFragmentContent.tvCartSubtotal.setText(CurrencyUtils.formatBdt(repo.getCartSubtotal()));
        binding.cartFragmentContent.tvCartDeliveryFee.setText(CurrencyUtils.formatBdt(repo.getCartDeliveryFee(false)));
        double cold = repo.getCartColdChainFee();
        binding.cartFragmentContent.rowCartColdChain.setVisibility(cold > 0 ? View.VISIBLE : View.GONE);
        binding.cartFragmentContent.tvCartColdFee.setText(CurrencyUtils.formatBdt(cold));
        double disc = repo.getCartDiscount();
        binding.cartFragmentContent.rowCartDiscount.setVisibility(disc > 0 ? View.VISIBLE : View.GONE);
        binding.cartFragmentContent.tvCartDiscount.setText("-" + CurrencyUtils.formatBdt(disc));
        double total = repo.getCartGrandTotal(false);
        binding.cartFragmentContent.tvCartGrandTotal.setText(CurrencyUtils.formatBdt(total));
        binding.cartFragmentContent.btnProceedToCheckout.setText("Checkout · " + CurrencyUtils.formatBdt(total));
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
