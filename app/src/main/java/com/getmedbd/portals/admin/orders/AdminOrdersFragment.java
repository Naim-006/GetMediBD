package com.getmedbd.portals.admin.orders;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.getmedbd.R;
import com.getmedbd.databinding.FragmentAdminOrdersBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminFilterStrategy;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminOrderRepository;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminOrderRecord;
import com.getmedbd.portals.admin.model.OrderStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin module fragment for monitoring platform orders using polymorphic search
 * and {@link AdminFilterStrategy} status filtering.
 */
public class AdminOrdersFragment extends BaseAdminFragment<FragmentAdminOrdersBinding>
        implements OrderDetailDialog.OnOrderActionListener {

    private final AdminOrderRepository repository;
    private final List<AdminOrderRecord> allOrders = new ArrayList<>();

    private AdminOrderAdapter adapter;
    @NonNull
    private AdminFilterStrategy<AdminOrderRecord> activeFilterStrategy = record -> true;
    @NonNull
    private String currentSearchQuery = "";

    public AdminOrdersFragment() {
        this(AdminRepositoryProvider.getInstance().getOrderRepository());
    }

    public AdminOrdersFragment(@NonNull AdminOrderRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    protected FragmentAdminOrdersBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminOrdersBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminOrdersBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        adapter = new AdminOrderAdapter(order ->
                OrderDetailDialog.newInstance(order, this)
                        .show(getChildFragmentManager(), "OrderDetailDialog")
        );
        binding.rvOrders.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvOrders.setAdapter(adapter);
        applyBottomListInsets(binding.rvOrders);
        attachGlassPress(binding.btnRefreshOrders);

        setupSearch(binding);
        setupFilterChips(binding);
        binding.btnRefreshOrders.setOnClickListener(v -> loadOrders());

        loadOrders();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.ORDERS.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminOrdersBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressOrders.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.rvOrders.setVisibility(View.GONE);
            binding.emptyStateOrders.setVisibility(View.GONE);
        }
    }

    @Override
    public void onUpdateOrderStatus(
            @NonNull AdminOrderRecord order,
            @NonNull OrderStatus newStatus
    ) {
        repository.updateOrderStatus(
                order.getId(),
                newStatus,
                new AdminDataCallback<AdminOrderRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminOrderRecord updated) {
                        replaceOrderInCache(updated);
                        showMessage(getString(R.string.admin_order_status_updated));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    @Override
    public void onCancelOrder(@NonNull AdminOrderRecord order, @NonNull String reason) {
        repository.cancelOrderWithReason(
                order.getId(),
                reason,
                new AdminDataCallback<AdminOrderRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminOrderRecord updated) {
                        replaceOrderInCache(updated);
                        showMessage(getString(R.string.admin_order_cancelled_msg));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    private void setupSearch(@NonNull FragmentAdminOrdersBinding binding) {
        binding.etOrderSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString() : "";
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilterChips(@NonNull FragmentAdminOrdersBinding binding) {
        binding.chipGroupOrderFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                activeFilterStrategy = record -> true;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipOrderPending) {
                    activeFilterStrategy = r -> r.getOrderStatus() == OrderStatus.PENDING;
                } else if (id == R.id.chipOrderInTransit) {
                    activeFilterStrategy = r -> r.getOrderStatus() == OrderStatus.IN_TRANSIT;
                } else if (id == R.id.chipOrderDelivered) {
                    activeFilterStrategy = r -> r.getOrderStatus() == OrderStatus.DELIVERED;
                } else if (id == R.id.chipOrderCancelled) {
                    activeFilterStrategy = r -> r.getOrderStatus() == OrderStatus.CANCELLED;
                } else {
                    activeFilterStrategy = record -> true;
                }
            }
            applyFilters();
        });
    }

    private void loadOrders() {
        setLoadingState(true);
        repository.getAllOrders(new AdminDataCallback<List<AdminOrderRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminOrderRecord> data) {
                setLoadingState(false);
                allOrders.clear();
                allOrders.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                allOrders.clear();
                applyFilters();
                showMessage(errorMessage);
            }
        });
    }

    private void replaceOrderInCache(@NonNull AdminOrderRecord updated) {
        for (int i = 0; i < allOrders.size(); i++) {
            if (allOrders.get(i).getId().equals(updated.getId())) {
                allOrders.set(i, updated);
                break;
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        FragmentAdminOrdersBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        List<AdminOrderRecord> filtered = new ArrayList<>();
        for (AdminOrderRecord record : allOrders) {
            if (activeFilterStrategy.matches(record) && record.matchesQuery(currentSearchQuery)) {
                filtered.add(record);
            }
        }
        adapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        binding.rvOrders.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        binding.emptyStateOrders.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }
}
