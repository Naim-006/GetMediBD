package com.getmedbd.portals.admin.prescriptions;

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
import com.getmedbd.databinding.FragmentAdminPrescriptionsBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminFilterStrategy;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminPrescriptionRepository;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminPrescriptionRecord;
import com.getmedbd.portals.admin.model.PrescriptionReviewStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin module fragment for monitoring OCR prescription quality and review states
 * using polymorphic search and {@link AdminFilterStrategy}.
 */
public class AdminPrescriptionsFragment
        extends BaseAdminFragment<FragmentAdminPrescriptionsBinding>
        implements PrescriptionMonitorDialog.OnPrescriptionDecisionListener {

    private final AdminPrescriptionRepository repository;
    private final List<AdminPrescriptionRecord> allPrescriptions = new ArrayList<>();

    private AdminPrescriptionAdapter adapter;
    @NonNull
    private AdminFilterStrategy<AdminPrescriptionRecord> activeFilterStrategy = record -> true;
    @NonNull
    private String currentSearchQuery = "";

    public AdminPrescriptionsFragment() {
        this(AdminRepositoryProvider.getInstance().getPrescriptionRepository());
    }

    public AdminPrescriptionsFragment(@NonNull AdminPrescriptionRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    protected FragmentAdminPrescriptionsBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminPrescriptionsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminPrescriptionsBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        adapter = new AdminPrescriptionAdapter(prescription ->
                PrescriptionMonitorDialog.newInstance(prescription, this)
                        .show(getChildFragmentManager(), "PrescriptionMonitorDialog")
        );
        binding.rvPrescriptions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPrescriptions.setAdapter(adapter);
        applyBottomListInsets(binding.rvPrescriptions);
        attachGlassPress(binding.btnRefreshPrescriptions);

        setupSearch(binding);
        setupFilterChips(binding);
        binding.btnRefreshPrescriptions.setOnClickListener(v -> loadPrescriptions());

        loadPrescriptions();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.PRESCRIPTIONS.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminPrescriptionsBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressPrescriptions.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.rvPrescriptions.setVisibility(View.GONE);
            binding.emptyStatePrescriptions.setVisibility(View.GONE);
        }
    }

    @Override
    public void onVerify(@NonNull AdminPrescriptionRecord prescription) {
        repository.verifyPrescription(
                prescription.getId(),
                new AdminDataCallback<AdminPrescriptionRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminPrescriptionRecord updated) {
                        replaceRecordInCache(updated);
                        showMessage(getString(R.string.admin_rx_verified_msg));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    @Override
    public void onFlag(@NonNull AdminPrescriptionRecord prescription, @NonNull String note) {
        repository.flagPrescription(
                prescription.getId(),
                note,
                new AdminDataCallback<AdminPrescriptionRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminPrescriptionRecord updated) {
                        replaceRecordInCache(updated);
                        showMessage(getString(R.string.admin_rx_flagged_msg));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    @Override
    public void onReject(@NonNull AdminPrescriptionRecord prescription, @NonNull String note) {
        repository.rejectPrescription(
                prescription.getId(),
                note,
                new AdminDataCallback<AdminPrescriptionRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminPrescriptionRecord updated) {
                        replaceRecordInCache(updated);
                        showMessage(getString(R.string.admin_rx_rejected_msg));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    private void setupSearch(@NonNull FragmentAdminPrescriptionsBinding binding) {
        binding.etRxSearch.addTextChangedListener(new TextWatcher() {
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

    private void setupFilterChips(@NonNull FragmentAdminPrescriptionsBinding binding) {
        binding.chipGroupRxFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                activeFilterStrategy = record -> true;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipRxPending) {
                    activeFilterStrategy = r ->
                            r.getReviewStatus() == PrescriptionReviewStatus.PENDING_REVIEW;
                } else if (id == R.id.chipRxLowConfidence) {
                    activeFilterStrategy = AdminPrescriptionRecord::isLowConfidence;
                } else if (id == R.id.chipRxFlagged) {
                    activeFilterStrategy = r ->
                            r.getReviewStatus() == PrescriptionReviewStatus.FLAGGED;
                } else if (id == R.id.chipRxVerified) {
                    activeFilterStrategy = r ->
                            r.getReviewStatus() == PrescriptionReviewStatus.VERIFIED;
                } else if (id == R.id.chipRxRejected) {
                    activeFilterStrategy = r ->
                            r.getReviewStatus() == PrescriptionReviewStatus.REJECTED;
                } else {
                    activeFilterStrategy = record -> true;
                }
            }
            applyFilters();
        });
    }

    private void loadPrescriptions() {
        setLoadingState(true);
        repository.getAllPrescriptions(new AdminDataCallback<List<AdminPrescriptionRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminPrescriptionRecord> data) {
                setLoadingState(false);
                allPrescriptions.clear();
                allPrescriptions.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                allPrescriptions.clear();
                applyFilters();
                showMessage(errorMessage);
            }
        });
    }

    private void replaceRecordInCache(@NonNull AdminPrescriptionRecord updated) {
        for (int i = 0; i < allPrescriptions.size(); i++) {
            if (allPrescriptions.get(i).getId().equals(updated.getId())) {
                allPrescriptions.set(i, updated);
                break;
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        FragmentAdminPrescriptionsBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        List<AdminPrescriptionRecord> filtered = new ArrayList<>();
        for (AdminPrescriptionRecord record : allPrescriptions) {
            if (activeFilterStrategy.matches(record) && record.matchesQuery(currentSearchQuery)) {
                filtered.add(record);
            }
        }
        adapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        binding.rvPrescriptions.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        binding.emptyStatePrescriptions.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }
}
