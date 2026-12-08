package com.getmedbd.portals.admin.medicines;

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
import com.getmedbd.databinding.FragmentAdminMedicinesBinding;
import com.getmedbd.portals.admin.base.AdminDataCallback;
import com.getmedbd.portals.admin.base.AdminSection;
import com.getmedbd.portals.admin.base.BaseAdminFragment;
import com.getmedbd.portals.admin.data.AdminCategoryRepository;
import com.getmedbd.portals.admin.data.AdminMedicineRepository;
import com.getmedbd.portals.admin.data.AdminRepositoryProvider;
import com.getmedbd.portals.admin.model.AdminCategoryRecord;
import com.getmedbd.portals.admin.model.AdminMedicineRecord;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin module fragment managing both the Medicine Catalog and Medicine Categories
 * using Material 3 tabs, polymorphic search, filter chips, and CRUD BottomSheet forms.
 */
public class AdminMedicinesFragment extends BaseAdminFragment<FragmentAdminMedicinesBinding>
        implements AdminMedicineAdapter.OnMedicineActionListener,
        AdminCategoryAdapter.OnCategoryActionListener,
        MedicineFormDialog.OnMedicineSavedListener,
        CategoryFormDialog.OnCategorySavedListener {

    private enum MedicineFilter {
        ALL, RX_REQUIRED, OTC, INACTIVE
    }

    private final AdminMedicineRepository medicineRepository;
    private final AdminCategoryRepository categoryRepository;
    private final List<AdminMedicineRecord> allMedicines = new ArrayList<>();
    private final List<AdminCategoryRecord> allCategories = new ArrayList<>();

    private AdminMedicineAdapter medicineAdapter;
    private AdminCategoryAdapter categoryAdapter;
    private boolean isCategoriesTab = false;
    @NonNull
    private MedicineFilter selectedMedicineFilter = MedicineFilter.ALL;
    @NonNull
    private String currentSearchQuery = "";

    public AdminMedicinesFragment() {
        this(
                AdminRepositoryProvider.getInstance().getMedicineRepository(),
                AdminRepositoryProvider.getInstance().getCategoryRepository()
        );
    }

    public AdminMedicinesFragment(
            @NonNull AdminMedicineRepository medicineRepository,
            @NonNull AdminCategoryRepository categoryRepository
    ) {
        this.medicineRepository = medicineRepository;
        this.categoryRepository = categoryRepository;
    }

    @NonNull
    @Override
    protected FragmentAdminMedicinesBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container
    ) {
        return FragmentAdminMedicinesBinding.inflate(inflater, container, false);
    }

    @Override
    protected void onBindingReady(
            @NonNull FragmentAdminMedicinesBinding binding,
            @Nullable Bundle savedInstanceState
    ) {
        medicineAdapter = new AdminMedicineAdapter(this);
        categoryAdapter = new AdminCategoryAdapter(this);

        binding.rvCatalog.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvCatalog.setAdapter(medicineAdapter);
        applyBottomListInsets(binding.rvCatalog);
        attachGlassPress(binding.btnRefreshCatalog);
        attachGlassPress(binding.fabCatalogAdd);

        setupTabs(binding);
        setupSearch(binding);
        setupFilterChips(binding);
        setupActions(binding);

        loadCatalogData();
    }

    @NonNull
    @Override
    protected String getSectionTitle() {
        return getString(AdminSection.MEDICINES.getTitleRes());
    }

    @Override
    protected void setLoadingState(boolean isLoading) {
        FragmentAdminMedicinesBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        binding.progressCatalog.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        if (isLoading) {
            binding.rvCatalog.setVisibility(View.GONE);
            binding.emptyStateCatalog.setVisibility(View.GONE);
        }
    }

    @Override
    public void onItemClick(@NonNull AdminMedicineRecord item) {
        onEditMedicine(item);
    }

    @Override
    public void onEditMedicine(@NonNull AdminMedicineRecord medicine) {
        MedicineFormDialog.newInstance(medicine, allCategories, this)
                .show(getChildFragmentManager(), "MedicineFormDialog");
    }

    @Override
    public void onDeleteMedicine(@NonNull AdminMedicineRecord medicine) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.admin_confirm_delete_title)
                .setMessage(getString(R.string.admin_confirm_delete_medicine_msg, medicine.getBrandName()))
                .setNegativeButton(R.string.admin_user_cancel, null)
                .setPositiveButton(R.string.admin_delete, (d, w) ->
                        medicineRepository.deleteMedicine(medicine.getId(), new AdminDataCallback<Boolean>() {
                            @Override
                            public void onSuccess(@NonNull Boolean deleted) {
                                loadMedicines();
                                showMessage(getString(R.string.admin_medicine_deleted));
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
    public void onMedicineSaved(@NonNull AdminMedicineRecord medicine, boolean isEdit) {
        AdminDataCallback<AdminMedicineRecord> callback = new AdminDataCallback<AdminMedicineRecord>() {
            @Override
            public void onSuccess(@NonNull AdminMedicineRecord saved) {
                loadMedicines();
                showMessage(getString(R.string.admin_medicine_saved));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        };

        if (isEdit) {
            medicineRepository.updateMedicine(medicine, callback);
        } else {
            medicineRepository.addMedicine(medicine, callback);
        }
    }

    @Override
    public void onItemClick(@NonNull AdminCategoryRecord item) {
        onEditCategory(item);
    }

    @Override
    public void onEditCategory(@NonNull AdminCategoryRecord category) {
        CategoryFormDialog.newInstance(category, this)
                .show(getChildFragmentManager(), "CategoryFormDialog");
    }

    @Override
    public void onDeleteCategory(@NonNull AdminCategoryRecord category) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.admin_confirm_delete_title)
                .setMessage(getString(R.string.admin_confirm_delete_category_msg, category.getName()))
                .setNegativeButton(R.string.admin_user_cancel, null)
                .setPositiveButton(R.string.admin_delete, (d, w) ->
                        categoryRepository.deleteCategory(category.getId(), new AdminDataCallback<Boolean>() {
                            @Override
                            public void onSuccess(@NonNull Boolean deleted) {
                                loadCategories();
                                showMessage(getString(R.string.admin_category_deleted));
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
    public void onCategorySaved(@NonNull AdminCategoryRecord category, boolean isEdit) {
        AdminDataCallback<AdminCategoryRecord> callback = new AdminDataCallback<AdminCategoryRecord>() {
            @Override
            public void onSuccess(@NonNull AdminCategoryRecord saved) {
                loadCategories();
                showMessage(getString(R.string.admin_category_saved));
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        };

        if (isEdit) {
            categoryRepository.updateCategory(category, callback);
        } else {
            categoryRepository.addCategory(category, callback);
        }
    }

    private void setupTabs(@NonNull FragmentAdminMedicinesBinding binding) {
        binding.tabLayoutCatalog.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isCategoriesTab = tab.getPosition() == 1;
                updateTabUiState(binding);
                applyFilters();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void updateTabUiState(@NonNull FragmentAdminMedicinesBinding binding) {
        binding.hsvMedicineFilters.setVisibility(isCategoriesTab ? View.GONE : View.VISIBLE);
        binding.tilCatalogSearch.setHint(getString(
                isCategoriesTab
                        ? R.string.admin_category_search_hint
                        : R.string.admin_medicine_search_hint
        ));
        binding.fabCatalogAdd.setText(
                isCategoriesTab ? R.string.admin_add_category : R.string.admin_add_medicine
        );
        binding.rvCatalog.setAdapter(isCategoriesTab ? categoryAdapter : medicineAdapter);
    }

    private void setupSearch(@NonNull FragmentAdminMedicinesBinding binding) {
        binding.etCatalogSearch.addTextChangedListener(new TextWatcher() {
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

    private void setupFilterChips(@NonNull FragmentAdminMedicinesBinding binding) {
        binding.chipGroupMedicineFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                selectedMedicineFilter = MedicineFilter.ALL;
            } else {
                int id = checkedIds.get(0);
                if (id == R.id.chipMedicineRx) {
                    selectedMedicineFilter = MedicineFilter.RX_REQUIRED;
                } else if (id == R.id.chipMedicineOtc) {
                    selectedMedicineFilter = MedicineFilter.OTC;
                } else if (id == R.id.chipMedicineInactive) {
                    selectedMedicineFilter = MedicineFilter.INACTIVE;
                } else {
                    selectedMedicineFilter = MedicineFilter.ALL;
                }
            }
            applyFilters();
        });
    }

    private void setupActions(@NonNull FragmentAdminMedicinesBinding binding) {
        binding.btnRefreshCatalog.setOnClickListener(v -> loadCatalogData());
        binding.fabCatalogAdd.setOnClickListener(v -> {
            if (isCategoriesTab) {
                CategoryFormDialog.newInstance(null, this)
                        .show(getChildFragmentManager(), "CategoryFormDialog");
            } else {
                MedicineFormDialog.newInstance(null, allCategories, this)
                        .show(getChildFragmentManager(), "MedicineFormDialog");
            }
        });
    }

    private void loadCatalogData() {
        loadCategories();
        loadMedicines();
    }

    private void loadMedicines() {
        setLoadingState(true);
        medicineRepository.getAllMedicines(new AdminDataCallback<List<AdminMedicineRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminMedicineRecord> data) {
                setLoadingState(false);
                allMedicines.clear();
                allMedicines.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                setLoadingState(false);
                showMessage(errorMessage);
            }
        });
    }

    private void loadCategories() {
        categoryRepository.getAllCategories(new AdminDataCallback<List<AdminCategoryRecord>>() {
            @Override
            public void onSuccess(@NonNull List<AdminCategoryRecord> data) {
                allCategories.clear();
                allCategories.addAll(data);
                applyFilters();
            }

            @Override
            public void onError(@NonNull String errorMessage) {
                showMessage(errorMessage);
            }
        });
    }

    private void applyFilters() {
        FragmentAdminMedicinesBinding binding = getBinding();
        if (binding == null) {
            return;
        }
        boolean isEmpty;
        if (isCategoriesTab) {
            List<AdminCategoryRecord> filtered = new ArrayList<>();
            for (AdminCategoryRecord category : allCategories) {
                if (category.matchesQuery(currentSearchQuery)) {
                    filtered.add(category);
                }
            }
            categoryAdapter.submitList(filtered);
            isEmpty = filtered.isEmpty();
            binding.tvCatalogEmptyTitle.setText(R.string.admin_category_empty_title);
            binding.tvCatalogEmptySubtitle.setText(R.string.admin_category_empty_subtitle);
        } else {
            List<AdminMedicineRecord> filtered = new ArrayList<>();
            for (AdminMedicineRecord medicine : allMedicines) {
                if (matchesMedicineFilter(medicine) && medicine.matchesQuery(currentSearchQuery)) {
                    filtered.add(medicine);
                }
            }
            medicineAdapter.submitList(filtered);
            isEmpty = filtered.isEmpty();
            binding.tvCatalogEmptyTitle.setText(R.string.admin_medicine_empty_title);
            binding.tvCatalogEmptySubtitle.setText(R.string.admin_medicine_empty_subtitle);
        }

        binding.rvCatalog.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
        binding.emptyStateCatalog.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
    }

    private boolean matchesMedicineFilter(@NonNull AdminMedicineRecord medicine) {
        switch (selectedMedicineFilter) {
            case RX_REQUIRED:
                return medicine.isPrescriptionRequired();
            case OTC:
                return !medicine.isPrescriptionRequired();
            case INACTIVE:
                return !medicine.isActive();
            case ALL:
            default:
                return true;
        }
    }
}
