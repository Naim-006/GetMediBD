package com.getmedbd.portals.admin.payments;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ItemAdminCommissionRuleBinding;
import com.getmedbd.portals.admin.base.BaseAdminAdapter;
import com.getmedbd.portals.admin.model.AdminCommissionRule;

/**
 * RecyclerView adapter for {@link AdminCommissionRule} items in the Commissions tab.
 */
public class AdminCommissionRuleAdapter
        extends BaseAdminAdapter<AdminCommissionRule, ItemAdminCommissionRuleBinding> {

    public interface OnRuleActionListener extends OnAdminItemClickListener<AdminCommissionRule> {
        void onEditRule(@NonNull AdminCommissionRule rule);
        void onDeleteRule(@NonNull AdminCommissionRule rule);
    }

    @NonNull
    private final OnRuleActionListener actionListener;

    public AdminCommissionRuleAdapter(@NonNull OnRuleActionListener actionListener) {
        super(actionListener);
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    protected ItemAdminCommissionRuleBinding inflateBinding(
            @NonNull LayoutInflater inflater,
            @NonNull ViewGroup parent
    ) {
        return ItemAdminCommissionRuleBinding.inflate(inflater, parent, false);
    }

    @Override
    protected void bindItem(
            @NonNull ItemAdminCommissionRuleBinding binding,
            @NonNull AdminCommissionRule item
    ) {
        Context context = binding.getRoot().getContext();

        binding.tvRuleName.setText(item.getRuleName());
        binding.tvRuleCategoryRate.setText(
                item.getCategoryName() + " • " + context.getString(
                        R.string.admin_rule_rate_format,
                        item.getRatePercent()
                )
        );
        binding.tvRuleCap.setText(item.getMaxCapAmount() > 0.0
                ? context.getString(
                        R.string.admin_rule_cap_format,
                        CurrencyUtils.formatBdtExact(item.getMaxCapAmount())
                )
                : context.getString(R.string.admin_rule_no_cap));

        boolean active = item.isActive();
        binding.tvRuleStatusPill.setText(
                active ? R.string.admin_status_active : R.string.admin_status_inactive
        );
        ViewCompat.setBackgroundTintList(
                binding.tvRuleStatusPill,
                ColorStateList.valueOf(ContextCompat.getColor(
                        context,
                        active ? R.color.success : R.color.text_secondary
                ))
        );

        binding.btnEditRule.setOnClickListener(v -> actionListener.onEditRule(item));
        binding.btnDeleteRule.setOnClickListener(v -> actionListener.onDeleteRule(item));
    }
}
