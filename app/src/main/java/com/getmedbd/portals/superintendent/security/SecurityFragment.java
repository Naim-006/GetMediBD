package com.getmedbd.portals.superintendent.security;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * SuperAdmin Security Events, Feature Flags & Maintenance Mode Control (with confirmation).
 */
public class SecurityFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        LinearLayout content = new LinearLayout(requireContext());
        root = content;
        return PortalUiHelper.createScrollRoot(requireContext(), content);
    }

    @Override
    public void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        render();
    }

    @Override
    public void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        if (root != null && isAdded()) render();
    }

    private void render() {
        root.removeAllViews();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        DemoModels.PlatformSettings ps = repo.getPlatformSettings();

        root.addView(PortalUiHelper.eyebrow(requireContext(), "PLATFORM SECURITY & FEATURE FLAGS"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Security & Maintenance", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        // Maintenance Mode Critical Toggle
        LinearLayout maint = PortalUiHelper.glassCard(requireContext(), true);
        maint.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.cardTitle(requireContext(), "Global Maintenance Mode"),
                PortalUiHelper.statusBadge(requireContext(), ps.maintenanceMode ? "ACTIVE BANNER" : "NORMAL OPS", ps.maintenanceMode ? "error" : "accent")));
        maint.addView(PortalUiHelper.body(requireContext(),
                "Enabling Maintenance Mode broadcasts an immediate maintenance banner across Customer Portal MainActivity.", true));
        maint.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(),
                        ps.maintenanceMode ? "Disable Maintenance Mode" : "Enable Maintenance Mode",
                        !ps.maintenanceMode, v -> confirmMaintenance(repo, ps))));
        root.addView(maint);

        // Feature Flags
        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        String actor = (sess != null && !sess.getFullName().isEmpty()) ? sess.getFullName() : "SuperAdmin";

        LinearLayout flags = PortalUiHelper.glassCard(requireContext(), false);
        flags.addView(PortalUiHelper.cardTitle(requireContext(), "Runtime Feature Flags"));
        flags.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), "Gemini AI OCR: " + (ps.aiOcrSimulationEnabled ? "ON" : "OFF"),
                        ps.aiOcrSimulationEnabled, v -> {
                            ps.aiOcrSimulationEnabled = !ps.aiOcrSimulationEnabled;
                            repo.logAudit("SuperAdmin", actor, "Gemini AI OCR Flag -> " + ps.aiOcrSimulationEnabled);
                            com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(requireContext(), "SuperAdmin", actor, "Gemini AI OCR Flag -> " + ps.aiOcrSimulationEnabled);
                            repo.savePlatformSettingsChange();
                        }),
                PortalUiHelper.pillButton(requireContext(), "Cold-Chain Routing: " + (ps.coldChainRouting ? "ON" : "OFF"),
                        ps.coldChainRouting, v -> {
                            ps.coldChainRouting = !ps.coldChainRouting;
                            repo.logAudit("SuperAdmin", actor, "Cold-Chain Flag -> " + ps.coldChainRouting);
                            com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(requireContext(), "SuperAdmin", actor, "Cold-Chain Flag -> " + ps.coldChainRouting);
                            repo.savePlatformSettingsChange();
                        })));
        root.addView(flags);

        // Security Monitor
        LinearLayout sec = PortalUiHelper.glassCard(requireContext(), false);
        sec.addView(PortalUiHelper.cardTitle(requireContext(), "Security Posture & Legal Governance"));
        sec.addView(PortalUiHelper.body(requireContext(),
                "• Auth Mode: Live Supabase Auth + Keystore AES-GCM\n"
                        + "• Active SuperAdmin: " + actor + "\n"
                        + "• DGDA Prescription Audit Retention: 7 Years Policy Active\n"
                        + "• RLS Isolation: Enforced on all portal tables",
                true));
        root.addView(sec);
    }

    private void confirmMaintenance(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.PlatformSettings ps) {
        boolean next = !ps.maintenanceMode;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(next ? "Activate Global Maintenance Mode?" : "Restore Normal Operations?")
                .setMessage(next ? "All Customer screens will display the maintenance notice."
                        : "Maintenance banner will be dismissed across all portals.")
                .setPositiveButton("Confirm", (d, w) -> {
                    ps.maintenanceMode = next;
                    com.getmedbd.core.session.CurrentSession sess =
                            com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
                    String actor = (sess != null && !sess.getFullName().isEmpty()) ? sess.getFullName() : "SuperAdmin";
                    repo.logAudit("SuperAdmin", actor, "Maintenance Mode -> " + next);
                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(requireContext(), "SuperAdmin", actor, "Maintenance Mode -> " + next);
                    repo.savePlatformSettingsChange();
                    Toast.makeText(requireContext(), "Maintenance Mode " + (next ? "ON" : "OFF"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
