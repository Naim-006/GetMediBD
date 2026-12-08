package com.getmedbd.portals.admin.complaints;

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
import com.getmedbd.databinding.FragmentAdminComplaintsBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminFilterStrategy;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminComplaintRepository;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminComplaintRecord;
import com.getmedbd.portals.admin.model.TicketPriority;
import com.getmedbd.portals.admin.model.TicketStatus;
import com.getmedbd.portals.admin.model.TicketType;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin module fragment for managing customer/partner Complaints and financial Disputes.
 */
public class ComplaintsFragment extends BaseAdminFragment<FragmentAdminComplaintsBinding>
        implements ComplaintResolutionDialog.OnTicketTransitionListener {

    private final AdminComplaintRepository repository;
    private final List<AdminComplaintRecord> allTickets = new ArrayList<>();

    private AdminComplaintAdapter adapter;
    @NonNull
    private TicketType selectedType = TicketType.COMPLAINT;
    @NonNull
    private AdminFilterStrategy<AdminComplaintRecord> activeFilterStrategy = record -> true;
    @NonNull
    private String currentSearchQuery = "";

    public ComplaintsFragment() {
        this(AdminRepositoryProvider.getInstance().getComplaintRepository());
    }

    public ComplaintsFragment(@NonNull AdminComplaintRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    protected FragmentAdminComplaintsBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminComplaintsBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminComplaintsBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        adapter = new AdminComplaintAdapter(ticket ->
                ComplaintResolutionDialog.newInstance(ticket, this)
                        .show(getChildFragmentManager(), "ComplaintResolutionDialog")
        );
        binding.rvTickets.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTickets.setAdapter(adapter);
        applyBottomListInsets(binding.rvTickets);
        attachGlassPress(binding.btnRefreshTickets);

        setupTabs(binding);
        setupSearch(binding);
        setupFilterChips(binding);
        binding.btnRefreshTickets.setOnClickListener(v -> loadTickets());

        loadTickets();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.COMPLAINTS.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminComplaintsBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressTickets.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.rvTickets.setVisibility(View.GONE);
            binding.emptyStateTickets.setVisibility(View.GONE);
        }
    }

    @Override
    public void onTransitionRequested(
            @NonNull AdminComplaintRecord ticket,
            @NonNull TicketStatus targetStatus,
            @NonNull String note
    ) {
        repository.transitionTicket(
                ticket.getId(),
                targetStatus,
                note,
                new AdminDataCallback<AdminComplaintRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminComplaintRecord updated) {
                        replaceTicketInCache(updated);
                        showMessage(getString(R.string.admin_ticket_updated_msg));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    private void setupTabs(@NonNull FragmentAdminComplaintsBinding binding) {
        binding.tabLayoutTickets.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                selectedType = tab.getPosition() == 1
                        ? TicketType.DISPUTE
                        : TicketType.COMPLAINT;
                applyFilters();
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void setupSearch(@NonNull FragmentAdminComplaintsBinding binding) {
        binding.etTicketSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentSearchQuery = s != null ? s.toString() : "";
                applyFilters();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupFilterChips(@NonNull FragmentAdminComplaintsBinding binding) {
        binding.chipGroupTicketFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                activeFilterStrategy = record -> true;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipTicketOpen) {
                    activeFilterStrategy = r -> r.getStatus() == TicketStatus.OPEN;
                } else if (id == R.id.chipTicketInReview) {
                    activeFilterStrategy = r -> r.getStatus() == TicketStatus.IN_REVIEW;
                } else if (id == R.id.chipTicketEscalated) {
                    activeFilterStrategy = r -> r.getStatus() == TicketStatus.ESCALATED;
                } else if (id == R.id.chipTicketResolved) {
                    activeFilterStrategy = r -> r.getStatus() == TicketStatus.RESOLVED;
                } else if (id == R.id.chipTicketHighPriority) {
                    activeFilterStrategy = r ->
                            r.getPriority() == TicketPriority.HIGH
                                    || r.getPriority() == TicketPriority.CRITICAL;
                } else {
                    activeFilterStrategy = record -> true;
                }
            }
            applyFilters();
        });
    }

    private void loadTickets() {
        setLoadingState(true);
        repository.getAllTickets(new AdminDataCallback<List<AdminComplaintRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminComplaintRecord> data) {
                setLoadingState(false);
                allTickets.clear();
                allTickets.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                allTickets.clear();
                applyFilters();
                showMessage(errorMessage);
            }
        });
    }

    private void replaceTicketInCache(@NonNull AdminComplaintRecord updated) {
        for (int i = 0; i < allTickets.size(); i++) {
            if (allTickets.get(i).getId().equals(updated.getId())) {
                allTickets.set(i, updated);
                break;
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        FragmentAdminComplaintsBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        List<AdminComplaintRecord> filtered = new ArrayList<>();
        for (AdminComplaintRecord record : allTickets) {
            if (record.getTicketType() == selectedType
                    && activeFilterStrategy.matches(record)
                    && record.matchesQuery(currentSearchQuery)) {
                filtered.add(record);
            }
        }
        adapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        binding.rvTickets.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        binding.emptyStateTickets.setVisibility(isEmpty ? View.VISIBLE : View.GONE);

        if (selectedType == TicketType.DISPUTE) {
            binding.tvTicketsEmptyTitle.setText(R.string.admin_dispute_empty_title);
            binding.tvTicketsEmptySubtitle.setText(R.string.admin_dispute_empty_subtitle);
        } else {
            binding.tvTicketsEmptyTitle.setText(R.string.admin_complaint_empty_title);
            binding.tvTicketsEmptySubtitle.setText(R.string.admin_complaint_empty_subtitle);
        }
    }
}
