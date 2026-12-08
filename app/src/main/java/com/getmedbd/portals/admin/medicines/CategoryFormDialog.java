package com.getmedbd.portals.admin.medicines;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.getmedbd.R;
import com.getmedbd.databinding.DialogAdminCategoryFormBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminCategoryRecord;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * Material 3 BottomSheet form for adding or editing an {@link AdminCategoryRecord}.
 */
public class CategoryFormDialog extends BottomSheetDialogFragment {

    /**
     * Callback invoked when a validated category form is submitted.
     */
    public interface OnCategorySavedListener {
        void onCategorySaved(@NonNull AdminCategoryRecord category, boolean isEdit);
    }

    @Nullable
    private DialogAdminCategoryFormBinding binding;
    @Nullable
    private AdminCategoryRecord existingCategory;
    @Nullable
    private OnCategorySavedListener savedListener;

    @NonNull
    public static CategoryFormDialog newInstance(
            @Nullable AdminCategoryRecord existingCategory,
            @NonNull OnCategorySavedListener listener
    ) {
        CategoryFormDialog dialog = new CategoryFormDialog();
        dialog.existingCategory = existingCategory;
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
        binding = DialogAdminCategoryFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null) {
            return;
        }
        if (existingCategory != null) {
            binding.tvCategoryFormTitle.setText(R.string.admin_edit_category);
            binding.etCategoryName.setText(existingCategory.getName());
            binding.etCategoryDescription.setText(existingCategory.getDescription());
            binding.switchCategoryActive.setChecked(existingCategory.isActive());
        } else {
            binding.tvCategoryFormTitle.setText(R.string.admin_add_category);
        }

        GlassMotionHelper.attachSpringPress(binding.btnCategoryCancel);
        GlassMotionHelper.attachSpringPress(binding.btnCategorySave);
        binding.btnCategoryCancel.setOnClickListener(v -> dismiss());
        binding.btnCategorySave.setOnClickListener(v -> attemptSave(binding));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void attemptSave(@NonNull DialogAdminCategoryFormBinding binding) {
        String name = binding.etCategoryName.getText() != null
                ? binding.etCategoryName.getText().toString()
                : "";
        String description = binding.etCategoryDescription.getText() != null
                ? binding.etCategoryDescription.getText().toString()
                : "";

        ValidationResult nameResult =
                AdminInputValidator.validateCategoryName(requireContext(), name);
        if (!nameResult.isValid()) {
            binding.tilCategoryName.setError(nameResult.getErrorMessage());
            return;
        }
        binding.tilCategoryName.setError(null);

        boolean isEdit = existingCategory != null;
        String id = isEdit ? existingCategory.getId() : "";
        String createdAt = isEdit ? existingCategory.getCreatedAt() : "";
        int count = isEdit ? existingCategory.getMedicineCount() : 0;

        AdminCategoryRecord record = new AdminCategoryRecord(
                id,
                name.trim(),
                description.trim(),
                binding.switchCategoryActive.isChecked(),
                count,
                createdAt
        );

        if (savedListener != null) {
            savedListener.onCategorySaved(record, isEdit);
        }
        dismiss();
    }
}
