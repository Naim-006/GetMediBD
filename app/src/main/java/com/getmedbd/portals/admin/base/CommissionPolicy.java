package com.getmedbd.portals.admin.base;

/**
 * Policy interface (Strategy Pattern) for calculating marketplace commission and net pharmacy payout.
 */
public interface CommissionPolicy {

    /**
     * Calculates the platform commission fee for the given gross order amount.
     */
    double calculateCommission(double grossAmount);

    /**
     * Calculates the net payout remaining for the pharmacy after commission.
     */
    double calculateNetPayout(double grossAmount);
}
