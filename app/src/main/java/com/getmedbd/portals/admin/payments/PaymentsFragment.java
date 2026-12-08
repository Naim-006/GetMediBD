package com.getmedbd.portals.admin.payments;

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
import com.getmedbd.databinding.FragmentAdminPaymentsBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminFilterStrategy;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminPaymentRepository;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminCommissionRule;
import com.getmedbd.portals.admin.model.AdminPaymentRecord;
import com.getmedbd.portals.admin.model.PaymentStatus;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin module fragment for Payment Settlements &amp; Marketplace Commission Rules.
 */
public class PaymentsFragment extends BaseAdminFragment<FragmentAdminPaymentsBinding>
        implements PaymentDetailDialog.OnPaymentActionListener,
        AdminCommissionRuleAdapter.OnRuleActionListener,
        CommissionRuleFormDialog.OnRuleSavedListener {

    private final AdminPaymentRepository repository;
    private final List<AdminPaymentRecord> allPayments = new ArrayList<>();
    private final List<AdminCommissionRule> allRules = new ArrayList<>();

    private AdminPaymentAdapter paymentAdapter;
    private AdminCommissionRuleAdapter ruleAdapter;
    private boolean isCommissionsTab = false;
    @NonNull
    private AdminFilterStrategy<AdminPaymentRecord> activePaymentFilter = record -> true;
    @NonNull
    private String currentSearchQuery = "";

    public PaymentsFragment() {
        this(AdminRepositoryProvider.getInstance().getPaymentRepository());
    }

    public PaymentsFragment(@NonNull AdminPaymentRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    protected FragmentAdminPaymentsBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminPaymentsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminPaymentsBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        paymentAdapter = new AdminPaymentAdapter(payment ->
                PaymentDetailDialog.newInstance(payment, this)
                        .show(getChildFragmentManager(), "PaymentDetailDialog")
        );
        ruleAdapter = new AdminCommissionRuleAdapter(this);

        binding.rvPayments.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPayments.setAdapter(paymentAdapter);
        applyBottomListInsets(binding.rvPayments);
        attachGlassPress(binding.btnRefreshPayments);
        attachGlassPress(binding.fabAddCommissionRule);

        setupTabs(binding);
        setupSearch(binding);
        setupFilterChips(binding);
        setupActions(binding);

        loadAllData();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.PAYMENTS.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminPaymentsBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressPayments.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.rvPayments.setVisibility(View.GONE);
            binding.emptyStatePayments.setVisibility(View.GONE);
        }
    }

    @Override
    public void onMarkSettled(@NonNull AdminPaymentRecord payment, @NonNull String note) {
        repository.markPaymentSettled(payment.getId(), note, new AdminDataCallback<AdminPaymentRecord>() {
            @Override
            public void onSuccess(@NonNull AdminPaymentRecord updated) {
                loadPayments();
                showMessage(getString(R.string.admin_payment_settled_msg));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        });
    }

    @Override
    public void onRefund(@NonNull AdminPaymentRecord payment, @NonNull String note) {
        repository.refundPayment(payment.getId(), note, new AdminDataCallback<AdminPaymentRecord>() {
            @Override
            public void onSuccess(@NonNull AdminPaymentRecord updated) {
                loadPayments();
                showMessage(getString(R.string.admin_payment_refunded_msg));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        });
    }

    @Override
    public void onItemClick(@NonNull AdminCommissionRule item) {
        onEditRule(item);
    }

    @Override
    public void onEditRule(@NonNull AdminCommissionRule rule) {
        CommissionRuleFormDialog.newInstance(rule, this)
                .show(getChildFragmentManager(), "CommissionRuleFormDialog");
    }

    @Override
    public void onDeleteRule(@NonNull AdminCommissionRule rule) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.admin_confirm_delete_title)
                .setMessage(getString(R.string.admin_confirm_delete_rule_msg, rule.getRuleName()))
                .setNegativeButton(R.string.admin_user_cancel, null)
                .setPositiveButton(R.string.admin_delete, (d, w) ->
                        repository.deleteCommissionRule(rule.getId(), new AdminDataCallback<Boolean>() {
                            @Override
                            public void onSuccess(@NonNull Boolean deleted) {
                                loadRules();
                                showMessage(getString(R.string.admin_rule_deleted));
                            }

                            @Override
                            public void onError(@NonNull String errorMessage) {
                                showMessage(errorMessage);
                            }
                        })
                )
                .show();
    }

    @Override
    public void onRuleSaved(@NonNull AdminCommissionRule rule, boolean isEdit) {
        AdminDataCallback<AdminCommissionRule> callback = new AdminDataCallback<AdminCommissionRule>() {
            @Override
            public void onSuccess(@NonNull AdminCommissionRule saved) {
                loadRules();
                showMessage(getString(R.string.admin_rule_saved));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        };
        if (isEdit) {
            repository.updateCommissionRule(rule, callback);
        } else {
            repository.addCommissionRule(rule, callback);
        }
    }

    private void setupTabs(@NonNull FragmentAdminPaymentsBinding binding) {
        binding.tabLayoutPayments.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isCommissionsTab = tab.getPosition() == 1;
                updateTabUiState(binding);
                applyFilters();
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void updateTabUiState(@NonNull FragmentAdminPaymentsBinding binding) {
        binding.hsvPaymentFilters.setVisibility(isCommissionsTab ? View.GONE : View.VISIBLE);
        binding.fabAddCommissionRule.setVisibility(isCommissionsTab ? View.VISIBLE : View.GONE);
        binding.tilPaymentSearch.setHint(getString(
                isCommissionsTab
                        ? R.string.admin_commission_search_hint
                        : R.string.admin_payment_search_hint
        ));
        binding.rvPayments.setAdapter(isCommissionsTab ? ruleAdapter : paymentAdapter);
    }

    private void setupSearch(@NonNull FragmentAdminPaymentsBinding binding) {
        binding.etPaymentSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString() : "";
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilterChips(@NonNull FragmentAdminPaymentsBinding binding) {
        binding.chipGroupPaymentFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                activePaymentFilter = record -> true;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipPaymentPending) {
                    activePaymentFilter = r -> r.getPaymentStatus() == PaymentStatus.PENDING;
                } else if (id == R.id.chipPaymentCompleted) {
                    activePaymentFilter = r -> r.getPaymentStatus() == PaymentStatus.COMPLETED;
                } else if (id == R.id.chipPaymentSettled) {
                    activePaymentFilter = r -> r.getPaymentStatus() == PaymentStatus.SETTLED;
                } else if (id == R.id.chipPaymentRefunded) {
                    activePaymentFilter = r -> r.getPaymentStatus() == PaymentStatus.REFUNDED;
                } else if (id == R.id.chipPaymentFailed) {
                    activePaymentFilter = r -> r.getPaymentStatus() == PaymentStatus.FAILED;
                } else {
                    activePaymentFilter = record -> true;
                }
            }
            applyFilters();
        });
    }

    private void setupActions(@NonNull FragmentAdminPaymentsBinding binding) {
        binding.btnRefreshPayments.setOnClickListener(v -> loadAllData());
        binding.fabAddCommissionRule.setOnClickListener(v ->
                CommissionRuleFormDialog.newInstance(null, this)
                        .show(getChildFragmentManager(), "CommissionRuleFormDialog")
        );
    }

    private void loadAllData() {
        loadPayments();
        loadRules();
    }

    private void loadPayments() {
        setLoadingState(true);
        repository.getAllPayments(new AdminDataCallback<List<AdminPaymentRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminPaymentRecord> data) {
                setLoadingState(false);
                allPayments.clear();
                allPayments.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                showMessage(errorMessage);
            }
        });
    }

    private void loadRules() {
        repository.getAllCommissionRules(new AdminDataCallback<List<AdminCommissionRule>>() {
            @Override
            public void onSuccess(@NonNull List<AdminCommissionRule> data) {
                allRules.clear();
                allRules.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        });
    }

    private void applyFilters() {
        FragmentAdminPaymentsBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        boolean isEmpty;
        if (isCommissionsTab) {
            List<AdminCommissionRule> filtered = new ArrayList<>();
            for (AdminCommissionRule rule : allRules) {
                if (rule.matchesQuery(currentSearchQuery)) {
                    filtered.add(rule);
                }
            }
            ruleAdapter.submitList(filtered);
            isEmpty = filtered.isEmpty();
            binding.tvPaymentsEmptyTitle.setText(R.string.admin_commission_empty_title);
            binding.tvPaymentsEmptySubtitle.setText(R.string.admin_commission_empty_subtitle);
        } else {
            List<AdminPaymentRecord> filtered = new ArrayList<>();
            for (AdminPaymentRecord payment : allPayments) {
                if (activePaymentFilter.matches(payment) && payment.matchesQuery(currentSearchQuery)) {
                    filtered.add(payment);
                }
            }
            paymentAdapter.submitList(filtered);
            isEmpty = filtered.isEmpty();
            binding.tvPaymentsEmptyTitle.setText(R.string.admin_payment_empty_title);
            binding.tvPaymentsEmptySubtitle.setText(R.string.admin_payment_empty_subtitle);
        }

        binding.rvPayments.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        binding.emptyStatePayments.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }
}
