package com.getmedbd.portals.admin.base;

/**
 * Percentage-based {@link CommissionPolicy} with optional maximum cap per transaction.
 */
public final class PercentageCommissionPolicy implements CommissionPolicy {

    private final double ratePercent;
    private final double maxCapAmount;

    public PercentageCommissionPolicy(double ratePercent, double maxCapAmount) {
        this.ratePercent = Math.max(0.0, Math.min(100.0, ratePercent));
        this.maxCapAmount = Math.max(0.0, maxCapAmount);
    }

    public double getRatePercent() {
        return ratePercent;
    }

    public double getMaxCapAmount() {
        return maxCapAmount;
    }

    @Override
    public double calculateCommission(double grossAmount) {
        if (grossAmount <= 0.0) {
            return 0.0;
        }
        double rawCommission = grossAmount * (ratePercent / 100.0);
        if (maxCapAmount > 0.0) {
            rawCommission = Math.min(rawCommission, maxCapAmount);
        }
        return Math.min(rawCommission, grossAmount);
    }

    @Override
    public double calculateNetPayout(double grossAmount) {
        if (grossAmount <= 0.0) {
            return 0.0;
        }
        return Math.max(0.0, grossAmount - calculateCommission(grossAmount));
    }
}
