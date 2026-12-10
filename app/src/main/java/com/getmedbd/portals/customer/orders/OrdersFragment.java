package com.getmedbd.portals.customer.orders;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.FragmentOrdersBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Order;
import com.getmedbd.portals.customer.home.MainActivity;
import com.getmedbd.ui.components.FloatingGlassBottomNav;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Customer Orders Fragment with Active / Completed / Cancelled segmented filter pills
 * synced live with Pharmacy & Rider portals.
 */
public class OrdersFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private FragmentOrdersBinding binding;
    private String selectedTab = "All";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentOrdersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.ordersRoot, 6);
        binding.rvCustomerOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        renderTabs();
        renderOrders();
    }

    @Override
    public void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        renderOrders();
    }

    @Override
    public void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        if (binding != null) renderOrders();
    }

    private void renderTabs() {
        binding.ordersTabsRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (String t : Arrays.asList("All", "Active", "Completed", "Cancelled")) {
            boolean active = t.equals(selectedTab);
            TextView pill = new TextView(requireContext());
            pill.setText(t);
            pill.setTextSize(12f);
            pill.setTextColor(ContextCompat.getColor(requireContext(), active ? R.color.gm_pill_primary_text : R.color.gm_text_secondary));
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(16 * d), Math.round(8 * d), Math.round(16 * d), Math.round(8 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                selectedTab = t;
                renderTabs();
                renderOrders();
            });
            binding.ordersTabsRow.addView(pill);
        }
    }

    private void renderOrders() {
        com.getmedbd.core.session.CurrentSession session =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        if (session == null || session.isGuest()) {
            binding.rvCustomerOrders.setVisibility(View.GONE);
            binding.ordersEmptyState.setVisibility(View.VISIBLE);
            binding.ordersEmptyState.bind(
                    R.drawable.ic_gm_orders,
                    "Sign In to Track Orders",
                    "Personal order history, live courier updates, and invoices require a Customer account.",
                    "Customer Sign In",
                    v -> com.getmedbd.core.navigation.NavigationCoordinator.routeToRoleLogin(
                            requireContext(), com.getmedbd.core.session.PortalRole.CUSTOMER, false)
            );
            return;
        }

        List<Order> filtered = new ArrayList<>();
        for (Order o : DemoEcosystemRepository.getInstance().getOrders()) {
            if (o.getUserId() != null && !o.getUserId().equals(session.getUserId())) {
                continue;
            }
            String st = o.getStatus() != null ? o.getStatus() : "";
            boolean isDone = "Delivered".equalsIgnoreCase(st);
            boolean isCancel = "Cancelled".equalsIgnoreCase(st) || "Rejected".equalsIgnoreCase(st);
            if ("All".equals(selectedTab)
                    || ("Active".equals(selectedTab) && !isDone && !isCancel)
                    || ("Completed".equals(selectedTab) && isDone)
                    || ("Cancelled".equals(selectedTab) && isCancel)) {
                filtered.add(o);
            }
        }

        if (filtered.isEmpty()) {
            binding.rvCustomerOrders.setVisibility(View.GONE);
            binding.ordersEmptyState.setVisibility(View.VISIBLE);
            binding.ordersEmptyState.bind(
                    R.drawable.ic_gm_orders,
                    "No " + selectedTab + " Orders",
                    "Your Dhaka pharmacy orders and live courier tracking appear here.",
                    "Browse Medicines",
                    v -> {
                        if (getActivity() instanceof MainActivity) {
                            ((MainActivity) getActivity()).openTab(FloatingGlassBottomNav.Tab.EXPLORE);
                        }
                    }
            );
            return;
        }

        binding.ordersEmptyState.setVisibility(View.GONE);
        binding.rvCustomerOrders.setVisibility(View.VISIBLE);
        float d = getResources().getDisplayMetrics().density;
        binding.rvCustomerOrders.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout card = new LinearLayout(parent.getContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_glass_card);
                int p = Math.round(16 * d);
                card.setPadding(p, p, p, p);
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Math.round(12 * d);
                card.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
                Order o = filtered.get(pos);
                LinearLayout card = (LinearLayout) holder.itemView;
                card.removeAllViews();

                TextView top = new TextView(requireContext());
                top.setText("#" + o.getId() + " · " + o.getStatus() + " · " + CurrencyUtils.formatBdt(o.getTotal()));
                top.setTextSize(12f);
                top.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.plus_jakarta_sans_bold));
                top.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_soft_sage));

                TextView ph = new TextView(requireContext());
                ph.setText(o.getPharmacyName());
                ph.setTextSize(19f);
                ph.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.cormorant_garamond_bold));
                ph.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));
                ph.setPadding(0, Math.round(4 * d), 0, 0);

                TextView meta = new TextView(requireContext());
                meta.setText(o.getCustomerArea() + " · " + o.getPaymentMethod() + " · Delivery OTP: " + o.getOtp());
                meta.setTextSize(12f);
                meta.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));
                meta.setPadding(0, Math.round(4 * d), 0, 0);

                card.addView(top);
                card.addView(ph);
                card.addView(meta);
                GlassMotionHelper.attachSpringPress(card);
                card.setOnClickListener(v -> {
                    Intent i = new Intent(requireContext(), OrderDetailsActivity.class);
                    i.putExtra(OrderDetailsActivity.EXTRA_ORDER_ID, o.getId());
                    startActivity(i);
                });
            }

            @Override
            public int getItemCount() { return filtered.size(); }
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
