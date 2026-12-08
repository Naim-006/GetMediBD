package com.getmedbd.portals.admin.payments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.DialogAdminCommissionRuleFormBinding;
import com.getmedbd.portals.admin.base.AdminInputValidator;
import com.getmedbd.portals.admin.base.CommissionPolicy;
import com.getmedbd.portals.admin.base.PercentageCommissionPolicy;
import com.getmedbd.portals.admin.base.ValidationResult;
import com.getmedbd.portals.admin.model.AdminCommissionRule;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.Locale;

/**
 * GlassBottomSheet form for adding or editing an {@link AdminCommissionRule},
 * with live {@link PercentageCommissionPolicy} preview on a ৳1,000.00 sample order.
 */
public class CommissionRuleFormDialog extends BottomSheetDialogFragment {

    public interface OnRuleSavedListener {
        void onRuleSaved(@NonNull AdminCommissionRule rule, boolean isEdit);
    }

    private static final double SAMPLE_GROSS_ORDER = 1000.0;

    @Nullable
    private DialogAdminCommissionRuleFormBinding binding;
    @Nullable
    private AdminCommissionRule existingRule;
    @Nullable
    private OnRuleSavedListener savedListener;

    @NonNull
    public static CommissionRuleFormDialog newInstance(
            @Nullable AdminCommissionRule existingRule,
            @NonNull OnRuleSavedListener listener
    ) {
        CommissionRuleFormDialog dialog = new CommissionRuleFormDialog();
        dialog.existingRule = existingRule;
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
        binding = DialogAdminCommissionRuleFormBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null) {
            return;
        }
        populateExisting(binding);
        setupLivePreview(binding);
        updateLivePreview(binding);

        GlassMotionHelper.attachSpringPress(binding.btnRuleCancel);
        GlassMotionHelper.attachSpringPress(binding.btnRuleSave);
        binding.btnRuleCancel.setOnClickListener(v -> dismiss());
        binding.btnRuleSave.setOnClickListener(v -> attemptSave(binding));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void populateExisting(@NonNull DialogAdminCommissionRuleFormBinding binding) {
        if (existingRule == null) {
            binding.tvRuleFormTitle.setText(R.string.admin_add_commission_rule);
            return;
        }
        binding.tvRuleFormTitle.setText(R.string.admin_edit_commission_rule);
        binding.etRuleName.setText(existingRule.getRuleName());
        binding.etRuleCategory.setText(existingRule.getCategoryName());
        binding.etRuleRate.setText(String.format(Locale.US, "%.1f", existingRule.getRatePercent()));
        if (existingRule.getMaxCapAmount() > 0.0) {
            binding.etRuleCap.setText(
                    String.format(Locale.US, "%.2f", existingRule.getMaxCapAmount())
            );
        }
        binding.switchRuleActive.setChecked(existingRule.isActive());
    }

    private void setupLivePreview(@NonNull DialogAdminCommissionRuleFormBinding binding) {
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateLivePreview(binding);
            }
            @Override public void afterTextChanged(Editable s) {}
        };
        binding.etRuleRate.addTextChangedListener(watcher);
        binding.etRuleCap.addTextChangedListener(watcher);
    }

    private void updateLivePreview(@NonNull DialogAdminCommissionRuleFormBinding binding) {
        double rate = parseDoubleOrZero(textOf(binding.etRuleRate.getText()));
        double cap = parseDoubleOrZero(textOf(binding.etRuleCap.getText()));
        CommissionPolicy policy = new PercentageCommissionPolicy(rate, cap);
        double fee = policy.calculateCommission(SAMPLE_GROSS_ORDER);
        double net = policy.calculateNetPayout(SAMPLE_GROSS_ORDER);
        binding.tvRuleLivePreview.setText(getString(
                R.string.admin_rule_preview_format,
                CurrencyUtils.formatBdtExact(fee),
                CurrencyUtils.formatBdtExact(net)
        ));
    }

    private void attemptSave(@NonNull DialogAdminCommissionRuleFormBinding binding) {
        String name = textOf(binding.etRuleName.getText());
        String category = textOf(binding.etRuleCategory.getText());
        String rateText = textOf(binding.etRuleRate.getText());
        String capText = textOf(binding.etRuleCap.getText());

        ValidationResult nameRes = AdminInputValidator.validateRuleName(requireContext(), name);
        binding.tilRuleName.setError(nameRes.isValid() ? null : nameRes.getErrorMessage());

        ValidationResult rateRes =
                AdminInputValidator.validateCommissionRate(requireContext(), rateText);
        binding.tilRuleRate.setError(rateRes.isValid() ? null : rateRes.getErrorMessage());

        ValidationResult capRes =
                AdminInputValidator.validateOptionalCapAmount(requireContext(), capText);
        binding.tilRuleCap.setError(capRes.isValid() ? null : capRes.getErrorMessage());

        if (!nameRes.isValid() || !rateRes.isValid() || !capRes.isValid()) {
            return;
        }

        double rate = Double.parseDouble(rateText.trim());
        double cap = capText.trim().isEmpty() ? 0.0 : Double.parseDouble(capText.trim());
        String resolvedCategory = category.trim().isEmpty()
                ? getString(R.string.admin_filter_all)
                : category.trim();

        boolean isEdit = existingRule != null;
        AdminCommissionRule record = new AdminCommissionRule(
                isEdit ? existingRule.getId() : "",
                name.trim(),
                resolvedCategory,
                rate,
                cap,
                binding.switchRuleActive.isChecked(),
                isEdit ? existingRule.getCreatedAt() : ""
        );

        if (savedListener != null) {
            savedListener.onRuleSaved(record, isEdit);
        }
        dismiss();
    }

    private double parseDoubleOrZero(@NonNull String raw) {
        try {
            return raw.trim().isEmpty() ? 0.0 : Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            return 0.0;
        }
    }

    @NonNull
    private String textOf(@Nullable CharSequence cs) {
        return cs != null ? cs.toString() : "";
    }
}
