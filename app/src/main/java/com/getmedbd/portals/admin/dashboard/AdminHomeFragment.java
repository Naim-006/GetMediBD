package com.getmedbd.portals.admin.dashboard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.GridLayoutManager;

import com.getmedbd.R;
import com.getmedbd.databinding.FragmentAdminHomeBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminHostNavigator;
import com.getmedbd.portals.admin.base.AdminModule;
import com.getmedbd.portals.admin.base.AdminRepository;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.base.DashboardMetrics;
import com.getmedbd.portals.admin.base.EmptyAdminRepository;

import java.util.Arrays;
import java.util.List;

/**
 * Admin Dashboard Home Fragment displaying KPI summary cards and a 2-column grid
 * of all 8 Admin Portal modules.
 */
public class AdminHomeFragment extends BaseAdminFragment<FragmentAdminHomeBinding> {

    private final AdminRepository repository;

    public AdminHomeFragment() {
        this(new EmptyAdminRepository());
    }

    public AdminHomeFragment(@NonNull AdminRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    protected FragmentAdminHomeBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminHomeBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminHomeBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        setupModulesGrid(binding);
        loadDashboardMetrics();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.DASHBOARD.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminHomeBinding binding = getBinding();
        if (binding != null) {
            binding.progressHomeMetrics.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        }
    }

    private void setupModulesGrid(@NonNull FragmentAdminHomeBinding binding) {
        List<AdminModule> modules = Arrays.asList(
                new AdminModule(AdminSection.USERS),
                new AdminModule(AdminSection.PHARMACIES),
                new AdminModule(AdminSection.MEDICINES),
                new AdminModule(AdminSection.ORDERS),
                new AdminModule(AdminSection.PRESCRIPTIONS),
                new AdminModule(AdminSection.PAYMENTS),
                new AdminModule(AdminSection.COMPLAINTS),
                new AdminModule(AdminSection.REPORTS)
        );

        AdminModuleAdapter adapter = new AdminModuleAdapter(modules, module -> {
            AdminHostNavigator navigator = getNavigator();
            if (navigator != null) {
                navigator.navigateToSection(module.getSection());
            }
        });

        binding.rvAdminModules.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.rvAdminModules.setAdapter(adapter);
    }

    private void loadDashboardMetrics() {
        setLoadingState(true);
        repository.fetchDashboardMetrics(new AdminDataCallback<DashboardMetrics>() {
            @Override
            public void onSuccess(@NonNull DashboardMetrics data) {
                setLoadingState(false);
                bindMetrics(data);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                bindMetrics(DashboardMetrics.emptySynced());
                showMessage(errorMessage);
            }
        });
    }

    private void bindMetrics(@NonNull DashboardMetrics metrics) {
        FragmentAdminHomeBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.tvKpiTotalUsers.setText(metrics.getTotalUsersDisplay());
        binding.tvKpiPendingPharmacies.setText(metrics.getPendingPharmaciesDisplay());
        binding.tvKpiActiveOrders.setText(metrics.getActiveOrdersDisplay());
        binding.tvKpiOpenComplaints.setText(metrics.getOpenComplaintsDisplay());
    }
}
