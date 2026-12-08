package com.getmedbd.portals.admin.reports;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.getmedbd.R;
import com.getmedbd.databinding.FragmentAdminReportsBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminAnalyticsSnapshot;
import com.getmedbd.portals.admin.model.AdminReportDefinition;
import com.getmedbd.portals.admin.model.ReportPeriod;
import com.google.android.material.tabs.TabLayout;

import java.util.Arrays;
import java.util.List;

/**
 * Admin module fragment providing live Marketplace Analytics and exportable Operations Reports.
 */
public class ReportsFragment extends BaseAdminFragment<FragmentAdminReportsBinding> {

    private final AdminAnalyticsAggregator aggregator;
    private AdminReportAdapter reportAdapter;
    @Nullable
    private AdminAnalyticsSnapshot latestSnapshot;
    @NonNull
    private ReportPeriod selectedPeriod = ReportPeriod.ALL_TIME;
    private boolean isReportsTab = false;

    public ReportsFragment() {
        this(new AdminAnalyticsAggregator(AdminRepositoryProvider.getInstance()));
    }

    public ReportsFragment(@NonNull AdminAnalyticsAggregator aggregator) {
        this.aggregator = aggregator;
    }

    @NonNull
    @Override
    protected FragmentAdminReportsBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminReportsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminReportsBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        setupReportsList(binding);
        setupTabs(binding);
        setupPeriodChips(binding);

        applyBottomListInsets(binding.scrollAnalytics);
        applyBottomListInsets(binding.rvReports);
        attachGlassPress(binding.btnRefreshReports);
        binding.btnRefreshReports.setOnClickListener(v -> refreshAnalytics());

        refreshAnalytics();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.REPORTS.getTitleRes());
    }

    private void setupReportsList(@NonNull FragmentAdminReportsBinding binding) {
        List<AdminReportDefinition> definitions = Arrays.asList(
                new AdminReportDefinition(
                        "overview",
                        "Marketplace Overview",
                        R.string.admin_report_overview_title,
                        R.string.admin_report_overview_desc
                ),
                new AdminReportDefinition(
                        "revenue",
                        "Revenue & Commission",
                        R.string.admin_report_revenue_title,
                        R.string.admin_report_revenue_desc
                ),
                new AdminReportDefinition(
                        "kyc",
                        "Pharmacy Verification Audit",
                        R.string.admin_report_kyc_title,
                        R.string.admin_report_kyc_desc
                ),
                new AdminReportDefinition(
                        "orders",
                        "Orders & Prescription OCR",
                        R.string.admin_report_orders_title,
                        R.string.admin_report_orders_desc
                ),
                new AdminReportDefinition(
                        "tickets",
                        "Complaints & Disputes Summary",
                        R.string.admin_report_tickets_title,
                        R.string.admin_report_tickets_desc
                )
        );

        reportAdapter = new AdminReportAdapter(definition -> {
            if (latestSnapshot != null) {
                ReportPreviewDialog.newInstance(definition, latestSnapshot, selectedPeriod)
                        .show(getChildFragmentManager(), "ReportPreviewDialog");
            }
        });
        binding.rvReports.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvReports.setAdapter(reportAdapter);
        reportAdapter.submitList(definitions);
    }

    private void setupTabs(@NonNull FragmentAdminReportsBinding binding) {
        binding.tabLayoutReports.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isReportsTab = tab.getPosition() == 1;
                binding.scrollAnalytics.setVisibility(isReportsTab ? View.GONE : View.VISIBLE);
                binding.rvReports.setVisibility(isReportsTab ? View.VISIBLE : View.GONE);
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupPeriodChips(@NonNull FragmentAdminReportsBinding binding) {
        binding.chipGroupReportPeriod.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedPeriod = ReportPeriod.ALL_TIME;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipPeriodToday) {
                    selectedPeriod = ReportPeriod.TODAY;
                } else if (id == R.id.chipPeriod7Days) {
                    selectedPeriod = ReportPeriod.LAST_7_DAYS;
                } else if (id == R.id.chipPeriod30Days) {
                    selectedPeriod = ReportPeriod.LAST_30_DAYS;
                } else {
                    selectedPeriod = ReportPeriod.ALL_TIME;
                }
            }
            refreshAnalytics();
        });
    }

    private void refreshAnalytics() {
        aggregator.computeSnapshot(new AdminDataCallback<AdminAnalyticsSnapshot>() {
            @Override
            public void onSuccess(@NonNull AdminAnalyticsSnapshot snapshot) {
                latestSnapshot = snapshot;
                bindSnapshot(snapshot);
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        });
    }

    private void bindSnapshot(@NonNull AdminAnalyticsSnapshot s) {
        FragmentAdminReportsBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.tvAnalyticsGrossRevenue.setText(formatCurrency(s.getGrossRevenue()));
        binding.tvAnalyticsCommission.setText(formatCurrency(s.getTotalCommission()));
        binding.tvAnalyticsDelivered.setText(String.valueOf(s.getDeliveredOrders()));
        binding.tvAnalyticsPendingKyc.setText(String.valueOf(s.getPendingKycPharmacies()));
        binding.tvAnalyticsActiveCatalog.setText(String.valueOf(s.getActiveMedicines()));
        binding.tvAnalyticsOpenTickets.setText(
                String.valueOf(s.getOpenComplaints() + s.getOpenDisputes())
        );

        int fulfillmentPct = s.getOrderFulfillmentPercent();
        int kycPct = s.getKycApprovalPercent();
        int ticketPct = s.getTicketResolutionPercent();

        binding.tvRateFulfillmentPct.setText(getString(R.string.admin_percent_format, fulfillmentPct));
        binding.progressRateFulfillment.setProgress(fulfillmentPct);

        binding.tvRateKycPct.setText(getString(R.string.admin_percent_format, kycPct));
        binding.progressRateKyc.setProgress(kycPct);

        binding.tvRateTicketPct.setText(getString(R.string.admin_percent_format, ticketPct));
        binding.progressRateTicket.setProgress(ticketPct);
    }
}
