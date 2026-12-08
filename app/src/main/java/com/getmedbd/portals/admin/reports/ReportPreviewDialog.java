package com.getmedbd.portals.admin.reports;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.getmedbd.R;
import com.getmedbd.databinding.DialogAdminReportPreviewBinding;
import com.getmedbd.portals.admin.model.AdminAnalyticsSnapshot;
import com.getmedbd.portals.admin.model.AdminReportDefinition;
import com.getmedbd.portals.admin.model.ReportPeriod;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * GlassBottomSheet dialog displaying a formatted report with Executive Summary / CSV toggle
 * powered by {@link ReportFormatter} polymorphism and clipboard export.
 */
public class ReportPreviewDialog extends BottomSheetDialogFragment {

    @Nullable
    private DialogAdminReportPreviewBinding binding;
    @Nullable
    private AdminReportDefinition definition;
    @Nullable
    private AdminAnalyticsSnapshot snapshot;
    @NonNull
    private ReportPeriod period = ReportPeriod.ALL_TIME;

    private final ReportFormatter executiveFormatter = new ExecutiveSummaryReportFormatter();
    private final ReportFormatter csvFormatter = new CsvReportFormatter();
    @NonNull
    private ReportFormatter activeFormatter = executiveFormatter;

    @NonNull
    public static ReportPreviewDialog newInstance(
            @NonNull AdminReportDefinition definition,
            @NonNull AdminAnalyticsSnapshot snapshot,
            @NonNull ReportPeriod period
    ) {
        ReportPreviewDialog dialog = new ReportPreviewDialog();
        dialog.definition = definition;
        dialog.snapshot = snapshot;
        dialog.period = period;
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
        binding = DialogAdminReportPreviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (binding == null || definition == null || snapshot == null) {
            dismissAllowingStateLoss();
            return;
        }
        binding.tvReportPreviewTitle.setText(definition.getTitleRes());
        renderPreview(binding);

        binding.chipGroupReportFormat.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty() && checkedIds.get(0) == R.id.chipFormatCsv) {
                activeFormatter = csvFormatter;
            } else {
                activeFormatter = executiveFormatter;
            }
            renderPreview(binding);
        });

        GlassMotionHelper.attachSpringPress(binding.btnReportClose);
        GlassMotionHelper.attachSpringPress(binding.btnReportCopy);
        binding.btnReportClose.setOnClickListener(v -> dismiss());
        binding.btnReportCopy.setOnClickListener(v -> copyToClipboard(binding));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void renderPreview(@NonNull DialogAdminReportPreviewBinding binding) {
        if (snapshot == null) {
            return;
        }
        binding.tvReportPreviewBody.setText(activeFormatter.format(snapshot, period));
    }

    private void copyToClipboard(@NonNull DialogAdminReportPreviewBinding binding) {
        ClipboardManager cm = (ClipboardManager) requireContext()
                .getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            CharSequence text = binding.tvReportPreviewBody.getText();
            cm.setPrimaryClip(ClipData.newPlainText("GetMediBD Report", text));
            Toast.makeText(
                    requireContext(),
                    R.string.admin_report_copied_msg,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
