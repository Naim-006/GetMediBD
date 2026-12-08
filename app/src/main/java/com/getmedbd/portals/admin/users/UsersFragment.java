package com.getmedbd.portals.admin.users;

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
import com.getmedbd.databinding.FragmentAdminUsersBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.data.AdminUserRepository;
import com.getmedbd.portals.admin.model.AccountStatus;
import com.getmedbd.portals.admin.model.AdminUserRecord;
import com.getmedbd.portals.admin.model.UserRole;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin module fragment for searching, filtering, and managing platform user accounts.
 */
public class UsersFragment extends BaseAdminFragment<FragmentAdminUsersBinding>
        implements UserActionDialog.OnUserStatusActionListener {

    private enum UserFilter {
        ALL, CUSTOMERS, PHARMACIES, RIDERS, SUSPENDED
    }

    private final AdminUserRepository repository;
    private final List<AdminUserRecord> allUsers = new ArrayList<>();

    private AdminUserAdapter adapter;
    @NonNull
    private UserFilter selectedFilter = UserFilter.ALL;
    @NonNull
    private String currentSearchQuery = "";

    public UsersFragment() {
        this(AdminRepositoryProvider.getInstance().getUserRepository());
    }

    public UsersFragment(@NonNull AdminUserRepository repository) {
        this.repository = repository;
    }

    @NonNull
    @Override
    protected FragmentAdminUsersBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminUsersBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminUsersBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        adapter = new AdminUserAdapter(user ->
                UserActionDialog.newInstance(user, this)
                        .show(getChildFragmentManager(), "UserActionDialog")
        );
        binding.rvUsers.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvUsers.setAdapter(adapter);
        applyBottomListInsets(binding.rvUsers);
        attachGlassPress(binding.btnRefreshUsers);

        setupSearch(binding);
        setupFilterChips(binding);
        binding.btnRefreshUsers.setOnClickListener(v -> loadUsers());

        loadUsers();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.USERS.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminUsersBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressUsers.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.rvUsers.setVisibility(View.GONE);
            binding.emptyStateUsers.setVisibility(View.GONE);
        }
    }

    @Override
    public void onStatusChangeConfirmed(
            @NonNull AdminUserRecord user,
            @NonNull AccountStatus targetStatus
    ) {
        repository.updateUserStatus(
                user.getId(),
                targetStatus,
                new AdminDataCallback<AdminUserRecord>() {
                    @Override
                    public void onSuccess(@NonNull AdminUserRecord updated) {
                        replaceRecordInCache(updated);
                        showMessage(getString(R.string.admin_user_status_updated));
                    }

                    @Override
                    public void onError(@NonNull String errorMessage) {
                        showMessage(errorMessage);
                    }
                }
        );
    }

    private void setupSearch(@NonNull FragmentAdminUsersBinding binding) {
        binding.etUserSearch.addTextChangedListener(new TextWatcher() {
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

    private void setupFilterChips(@NonNull FragmentAdminUsersBinding binding) {
        binding.chipGroupUserFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedFilter = UserFilter.ALL;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipUserCustomers) {
                    selectedFilter = UserFilter.CUSTOMERS;
                } else if (id == R.id.chipUserPharmacies) {
                    selectedFilter = UserFilter.PHARMACIES;
                } else if (id == R.id.chipUserRiders) {
                    selectedFilter = UserFilter.RIDERS;
                } else if (id == R.id.chipUserSuspended) {
                    selectedFilter = UserFilter.SUSPENDED;
                } else {
                    selectedFilter = UserFilter.ALL;
                }
            }
            applyFilters();
        });
    }

    private void loadUsers() {
        setLoadingState(true);
        repository.fetchUsers(new AdminDataCallback<List<AdminUserRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminUserRecord> data) {
                setLoadingState(false);
                allUsers.clear();
                allUsers.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                allUsers.clear();
                applyFilters();
                showMessage(errorMessage);
            }
        });
    }

    private void replaceRecordInCache(@NonNull AdminUserRecord updated) {
        for (int i = 0; i < allUsers.size(); i++) {
            if (allUsers.get(i).getId().equals(updated.getId())) {
                allUsers.set(i, updated);
                break;
            }
        }
        applyFilters();
    }

    private void applyFilters() {
        FragmentAdminUsersBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        List<AdminUserRecord> filtered = new ArrayList<>();
        for (AdminUserRecord record : allUsers) {
            if (matchesSelectedFilter(record) && record.matchesQuery(currentSearchQuery)) {
                filtered.add(record);
            }
        }
        adapter.submitList(filtered);
        boolean isEmpty = filtered.isEmpty();
        binding.rvUsers.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        binding.emptyStateUsers.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private boolean matchesSelectedFilter(@NonNull AdminUserRecord record) {
        switch (selectedFilter) {
            case CUSTOMERS:
                return record.getRole() == UserRole.CUSTOMER;
            case PHARMACIES:
                return record.getRole() == UserRole.PHARMACY;
            case RIDERS:
                return record.getRole() == UserRole.RIDER;
            case SUSPENDED:
                return record.getStatus() == AccountStatus.SUSPENDED;
            case ALL:
            default:
                return true;
        }
    }
}
