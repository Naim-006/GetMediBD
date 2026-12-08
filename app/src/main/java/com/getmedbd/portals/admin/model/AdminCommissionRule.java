package com.getmedbd.portals.admin.model;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.base.CommissionPolicy;
import com.getmedbd.portals.admin.base.PercentageCommissionPolicy;

import java.util.Objects;

/**
 * Immutable Admin Portal domain model representing a configurable platform commission rule.
 */
public final class AdminCommissionRule extends BaseAdminRecord {

    @NonNull
    private final String ruleName;
    @NonNull
    private final String categoryName;
    private final double ratePercent;
    private final double maxCapAmount;
    private final boolean active;

    public AdminCommissionRule(
            @NonNull String id,
            @NonNull String ruleName,
            @NonNull String categoryName,
            double ratePercent,
            double maxCapAmount,
            boolean active,
            @NonNull String createdAt
    ) {
        super(id, createdAt);
        this.ruleName = ruleName;
        this.categoryName = categoryName;
        this.ratePercent = ratePercent;
        this.maxCapAmount = maxCapAmount;
        this.active = active;
    }

    @NonNull
    public String getRuleName() {
        return ruleName;
    }

    @NonNull
    public String getCategoryName() {
        return categoryName;
    }

    public double getRatePercent() {
        return ratePercent;
    }

    public double getMaxCapAmount() {
        return maxCapAmount;
    }

    public boolean isActive() {
        return active;
    }

    /**
     * Converts this rule into an executable {@link CommissionPolicy}.
     */
    @NonNull
    public CommissionPolicy toPolicy() {
        return new PercentageCommissionPolicy(ratePercent, maxCapAmount);
    }

    @NonNull
    @Override
    public String getSearchableText() {
        return ruleName + " " + categoryName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AdminCommissionRule)) return false;
        AdminCommissionRule that = (AdminCommissionRule) o;
        return Double.compare(that.ratePercent, ratePercent) == 0
                && Double.compare(that.maxCapAmount, maxCapAmount) == 0
                && active == that.active
                && getId().equals(that.getId())
                && ruleName.equals(that.ruleName)
                && categoryName.equals(that.categoryName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), ruleName, categoryName, ratePercent, active);
    }
}
