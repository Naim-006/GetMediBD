package com.getmedbd.portals.admin.pharmacies;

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
import com.getmedbd.databinding.FragmentAdminPharmaciesBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminPharmacyRepository;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminPharmacyRecord;
import com.getmedbd.portals.admin.model.VerificationStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin module fragment for reviewing, filtering, approving, rejecting, and suspending pharmacies.
 */
public class AdminPharmaciesFragment extends BaseAdminFragment<FragmentAdminPharmaciesBinding>
        implements AdminPharmacyAdapter.OnPharmacyActionListener,
        PharmacyVerificationDialog.OnVerificationDecisionListener {

    private final AdminPharmacyRepository repository;
    private final List<AdminPharmacyRecord> allPharmacies = new ArrayList<>();

    private AdminPharmacyAdapter adapter;
    @Nullable
    private VerificationStatus selectedStatusFilter = null;
    @NonNull
    private String currentSearchQuery = "";

    public AdminPharmaciesFragment() {
        this(AdminRepositoryProvider.getInstance().getPharmacyRepository());
    }

    public AdminPharmaciesFragment(@NonNull AdminPharmacyRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    protected FragmentAdminPharmaciesBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminPharmaciesBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminPharmaciesBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        adapter = new AdminPharmacyAdapter(this);
        binding.rvPharmacies.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPharmacies.setAdapter(adapter);
        applyBottomListInsets(binding.rvPharmacies);
        attachGlassPress(binding.btnRefreshPharmacies);

        setupSearch(binding);
        setupFilterChips(binding);
        binding.btnRefreshPharmacies.setOnClickListener(v -> loadPharmacies());

        loadPharmacies();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.PHARMACIES.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminPharmaciesBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressPharmacies.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.rvPharmacies.setVisibility(View.GONE);
            binding.emptyStatePharmacies.setVisibility(View.GONE);
        }
    }

    @Override
    public void onItemClick(@NonNull AdminPharmacyRecord item) {
        PharmacyVerificationDialog.newInstance(item, this)
                .show(getChildFragmentManager(), "PharmacyVerificationDialog");
    }

    @Override
    public void onQuickApproveClick(@NonNull AdminPharmacyRecord pharmacy) {
        onApprove(pharmacy);
    }

    @Override
    public void onApprove(@NonNull AdminPharmacyRecord pharmacy) {
        repository.approvePharmacy(pharmacy.getId(), new AdminDataCallback<AdminPharmacyRecord>() {
            @Override
            public void onSuccess(@NonNull AdminPharmacyRecord updated) {
                replaceRecordInCache(updated);
                showMessage(getString(R.string.admin_pharmacy_approved_msg));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        });
    }

    @Override
    public void onReject(@NonNull AdminPharmacyRecord pharmacy, @NonNull String reason) {
        repository.rejectPharmacy(
                pharmacy.getId(),
                reason,
                new AdminDataCallback<AdminPharmacyRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminPharmacyRecord updated) {
                        replaceRecordInCache(updated);
                        showMessage(getString(R.string.admin_pharmacy_rejected_msg));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    @Override
    public void onSuspend(@NonNull AdminPharmacyRecord pharmacy) {
        repository.suspendPharmacy(pharmacy.getId(), new AdminDataCallback<AdminPharmacyRecord>() {
            @Override
            public void onSuccess(@NonNull AdminPharmacyRecord updated) {
                replaceRecordInCache(updated);
                showMessage(getString(R.string.admin_pharmacy_suspended_msg));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        });
    }

    private void setupSearch(@NonNull FragmentAdminPharmaciesBinding binding) {
        binding.etPharmacySearch.addTextChangedListener(new TextWatcher() {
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

    private void setupFilterChips(@NonNull FragmentAdminPharmaciesBinding binding) {
        binding.chipGroupPharmacyFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedStatusFilter = null;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipPharmacyPending) {
                    selectedStatusFilter = VerificationStatus.PENDING;
                } else if (id == R.id.chipPharmacyVerified) {
                    selectedStatusFilter = VerificationStatus.VERIFIED;
                } else if (id == R.id.chipPharmacyRejected) {
                    selectedStatusFilter = VerificationStatus.REJECTED;
                } else {
                    selectedStatusFilter = null;
                }
            }
            applyFilters();
        });
    }

    private void loadPharmacies() {
        setLoadingState(true);
        repository.fetchPharmacies(new AdminDataCallback<List<AdminPharmacyRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminPharmacyRecord> data) {
                setLoadingState(false);
                allPharmacies.clear();
                allPharmacies.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                allPharmacies.clear();
                applyFilters();
                showMessage(errorMessage);
            }
        });
    }

    private void replaceRecordInCache(@NonNull AdminPharmacyRecord updated) {
        for (int i = 0; i < allPharmacies.size(); i++) {
            if (allPharmacies.get(i).getId().equals(updated.getId())) {
                allPharmacies.set(i, updated);
                break;
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        FragmentAdminPharmaciesBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        List<AdminPharmacyRecord> filtered = new ArrayList<>();
        for (AdminPharmacyRecord record : allPharmacies) {
            boolean matchesStatus = selectedStatusFilter == null
                    || record.getStatus() == selectedStatusFilter;
            if (matchesStatus && record.matchesQuery(currentSearchQuery)) {
                filtered.add(record);
            }
        }
        adapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        binding.rvPharmacies.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        binding.emptyStatePharmacies.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }
}
