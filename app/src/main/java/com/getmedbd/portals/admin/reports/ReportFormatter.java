package com.getmedbd.portals.admin.reports;

import androidx.annotation.NonNull;

import com.getmedbd.portals.admin.model.AdminAnalyticsSnapshot;
import com.getmedbd.portals.admin.model.ReportPeriod;

/**
 * Strategy interface for formatting an {@link AdminAnalyticsSnapshot} into exportable text.
 */
public interface ReportFormatter {

    @NonNull
    String format(@NonNull AdminAnalyticsSnapshot snapshot, @NonNull ReportPeriod period);
}
