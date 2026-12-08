package com.getmedbd.portals.admin.medicines;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.getmedbd.R;
import com.getmedbd.databinding.DialogAdminMedicineFormBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminCategoryRecord;
import com.getmedbd.portals.admin.model.AdminMedicineRecord;
import com.getmedbd.portals.admin.model.DosageForm;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Material 3 BottomSheet form for adding or editing an {@link AdminMedicineRecord}.
 * Validates all required fields via {@link AdminInputValidator} before invoking {@link OnMedicineSavedListener}.
 */
public class MedicineFormDialog extends BottomSheetDialogFragment {

    /**
     * Callback invoked when a validated medicine form is submitted.
     */
    public interface OnMedicineSavedListener {
        void onMedicineSaved(@NonNull AdminMedicineRecord medicine, boolean isEdit);
    }

    @Nullable
    private DialogAdminMedicineFormBinding binding;
    @Nullable
    private AdminMedicineRecord existingMedicine;
    @NonNull
    private List<AdminCategoryRecord> availableCategories = new ArrayList<>();
    @Nullable
    private OnMedicineSavedListener savedListener;

    private DosageForm selectedDosageForm = DosageForm.TABLET;
    private int selectedCategoryIndex = 0;

    @NonNull
    public static MedicineFormDialog newInstance(
            @Nullable AdminMedicineRecord existingMedicine,
            @NonNull List<AdminCategoryRecord> categories,
            @NonNull OnMedicineSavedListener listener
    ) {
        MedicineFormDialog dialog = new MedicineFormDialog();
        dialog.existingMedicine = existingMedicine;
        dialog.availableCategories = new ArrayList<>(categories);
        dialog.savedListener = listener;
        return dialog;
    }

    @Override
    public int getTheme() {
        return R.style.ThemeOverlay_GetMediBD_GlassBottomSheet;
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        binding = DialogAdminMedicineFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null) {
            return;
        }
        setupDosageDropdown(binding);
        setupCategoryDropdown(binding);
        populateExistingData(binding);
        setupButtons(binding);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void setupDosageDropdown(@NonNull DialogAdminMedicineFormBinding binding) {
        DosageForm[] forms = DosageForm.values();
        String[] labels = new String[forms.length];
        for (int i = 0; i < forms.length; i++) {
            labels[i] = getString(forms[i].getLabelRes());
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                labels
        );
        binding.actvDosageForm.setAdapter(adapter);
        binding.actvDosageForm.setOnItemClickListener((parent, v, pos, id) ->
                selectedDosageForm = forms[pos]
        );
    }

    private void setupCategoryDropdown(@NonNull DialogAdminMedicineFormBinding binding) {
        List<String> categoryLabels = new ArrayList<>();
        if (availableCategories.isEmpty()) {
            categoryLabels.add(getString(R.string.admin_field_category_uncategorized));
        } else {
            for (AdminCategoryRecord category : availableCategories) {
                categoryLabels.add(category.getName());
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                categoryLabels
        );
        binding.actvCategory.setAdapter(adapter);
        binding.actvCategory.setText(categoryLabels.get(0), false);
        binding.actvCategory.setOnItemClickListener((parent, v, pos, id) ->
                selectedCategoryIndex = pos
        );
    }

    private void populateExistingData(@NonNull DialogAdminMedicineFormBinding binding) {
        if (existingMedicine == null) {
            binding.tvMedicineFormTitle.setText(R.string.admin_add_medicine);
            binding.actvDosageForm.setText(getString(selectedDosageForm.getLabelRes()), false);
            return;
        }

        binding.tvMedicineFormTitle.setText(R.string.admin_edit_medicine);
        binding.etBrandName.setText(existingMedicine.getBrandName());
        binding.etGenericName.setText(existingMedicine.getGenericName());
        binding.etStrength.setText(existingMedicine.getStrength());
        binding.etManufacturer.setText(existingMedicine.getManufacturer());
        binding.etUnitPrice.setText(
                String.format(Locale.US, "%.2f", existingMedicine.getUnitPrice())
        );
        binding.switchRxRequired.setChecked(existingMedicine.isPrescriptionRequired());
        binding.switchMedicineActive.setChecked(existingMedicine.isActive());

        selectedDosageForm = existingMedicine.getDosageForm();
        binding.actvDosageForm.setText(getString(selectedDosageForm.getLabelRes()), false);

        for (int i = 0; i < availableCategories.size(); i++) {
            if (availableCategories.get(i).getId().equals(existingMedicine.getCategoryId())) {
                selectedCategoryIndex = i;
                binding.actvCategory.setText(availableCategories.get(i).getName(), false);
                break;
            }
        }
    }

    private void setupButtons(@NonNull DialogAdminMedicineFormBinding binding) {
        GlassMotionHelper.attachSpringPress(binding.btnMedicineCancel);
        GlassMotionHelper.attachSpringPress(binding.btnMedicineSave);
        binding.btnMedicineCancel.setOnClickListener(v -> dismiss());
        binding.btnMedicineSave.setOnClickListener(v -> attemptSave(binding));
    }

    private void attemptSave(@NonNull DialogAdminMedicineFormBinding binding) {
        String brand = textOf(binding.etBrandName.getText());
        String generic = textOf(binding.etGenericName.getText());
        String strength = textOf(binding.etStrength.getText());
        String manufacturer = textOf(binding.etManufacturer.getText());
        String priceText = textOf(binding.etUnitPrice.getText());

        ValidationResult brandRes =
                AdminInputValidator.validateMedicineName(requireContext(), brand, true);
        binding.tilBrandName.setError(brandRes.isValid() ? null : brandRes.getErrorMessage());

        ValidationResult genericRes =
                AdminInputValidator.validateMedicineName(requireContext(), generic, false);
        binding.tilGenericName.setError(genericRes.isValid() ? null : genericRes.getErrorMessage());

        ValidationResult strengthRes =
                AdminInputValidator.validateStrength(requireContext(), strength);
        binding.tilStrength.setError(strengthRes.isValid() ? null : strengthRes.getErrorMessage());

        ValidationResult priceRes =
                AdminInputValidator.validateUnitPrice(requireContext(), priceText);
        binding.tilUnitPrice.setError(priceRes.isValid() ? null : priceRes.getErrorMessage());

        if (!brandRes.isValid() || !genericRes.isValid()
                || !strengthRes.isValid() || !priceRes.isValid()) {
            return;
        }

        double price = Double.parseDouble(priceText.trim());
        String categoryId = "";
        String categoryName = getString(R.string.admin_field_category_uncategorized);
        if (!availableCategories.isEmpty() && selectedCategoryIndex < availableCategories.size()) {
            AdminCategoryRecord selectedCat = availableCategories.get(selectedCategoryIndex);
            categoryId = selectedCat.getId();
            categoryName = selectedCat.getName();
        }

        boolean isEdit = existingMedicine != null;
        String id = isEdit ? existingMedicine.getId() : "";
        String createdAt = isEdit ? existingMedicine.getCreatedAt() : "";

        AdminMedicineRecord record = new AdminMedicineRecord(
                id,
                brand.trim(),
                generic.trim(),
                strength.trim(),
                selectedDosageForm,
                manufacturer.trim(),
                categoryId,
                categoryName,
                price,
                binding.switchRxRequired.isChecked(),
                binding.switchMedicineActive.isChecked(),
                createdAt
        );

        if (savedListener != null) {
            savedListener.onMedicineSaved(record, isEdit);
        }
        dismiss();
    }

    @NonNull
    private String textOf(@Nullable CharSequence cs) {
        return cs != null ? cs.toString() : "";
    }
}
