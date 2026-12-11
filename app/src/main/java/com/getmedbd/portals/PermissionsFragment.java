package com.getmedbd.portals.superintendent.permissions;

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
 * SuperAdmin RBAC Role Permissions Matrix & Access Policy Enforcement.
 */
public class PermissionsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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
        DemoModels.RbacPolicy p = repo.getRbacPolicy();

        root.addView(PortalUiHelper.eyebrow(requireContext(), "RBAC GOVERNANCE MATRIX"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Role Permissions", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        addPolicyCard(repo, "Admin · Approve/Reject Pharmacy KYC", "Allow verified Operations Admins to onboard or suspend pharmacies.",
                p.adminApproveKyc, val -> p.adminApproveKyc = val);
        addPolicyCard(repo, "Admin · Issue Dispute Refunds (৳)", "Allow Operations Admins to process customer refunds directly.",
                p.adminIssueRefund, val -> p.adminIssueRefund = val);
        addPolicyCard(repo, "Admin · Override Order Rider Assignment", "Allow manual rider reassignment on delayed deliveries.",
                p.adminReassignOrder, val -> p.adminReassignOrder = val);
        addPolicyCard(repo, "Pharmacy · Verify & Quote Prescriptions", "Allow Grade-A PCB Pharmacists to verify BMDC prescriptions.",
                p.pharmacistApproveRx, val -> p.pharmacistApproveRx = val);
        addPolicyCard(repo, "Pharmacy · Edit Branch Retail Pricing", "Allow partner pharmacies to adjust SKU MRP & promos.",
                p.vendorEditPricing, val -> p.vendorEditPricing = val);
        addPolicyCard(repo, "Rider · Collect COD Cash Settlements", "Allow verified riders to collect Dhaka cash-on-delivery orders.",
                p.riderCollectCod, val -> p.riderCollectCod = val);
    }

    private interface BoolSetter {
        void set(boolean next);
    }

    private void addPolicyCard(@NonNull DemoEcosystemRepository repo, @NonNull String label, @NonNull String desc, boolean enabled, @NonNull BoolSetter setter) {
        LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
        card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.cardTitle(requireContext(), label),
                PortalUiHelper.statusBadge(requireContext(), enabled ? "ALLOWED" : "RESTRICTED", enabled ? "accent" : "error")));
        card.addView(PortalUiHelper.body(requireContext(), desc, true));
        card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                PortalUiHelper.pillButton(requireContext(), enabled ? "Revoke Permission" : "Grant Permission", !enabled, v ->
                        new MaterialAlertDialogBuilder(requireContext())
                                .setTitle("Update RBAC Policy?")
                                .setMessage((enabled ? "Restrict: " : "Enable: ") + label)
                                .setPositiveButton("Confirm", (d, w) -> {
                                    setter.set(!enabled);
                                    com.getmedbd.core.session.CurrentSession sess =
                                            com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
                                    String actor = sess != null ? sess.getFullName() : "SuperAdmin";
                                    repo.logAudit("SuperAdmin", actor, "RBAC " + label + " -> " + (!enabled));
                                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(
                                            requireContext(), "SuperAdmin", actor, "RBAC " + label + " -> " + (!enabled));
                                    repo.savePlatformSettingsChange();
                                    Toast.makeText(requireContext(), "RBAC policy saved", Toast.LENGTH_SHORT).show();
                                })
                                .setNegativeButton("Cancel", null)
                                .show())));
        root.addView(card);
    }
}
