package com.getmedbd.portals.admin.pharmacies;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.getmedbd.R;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Admin Pharmacy KYC Approval, License Inspection, Suspension & Reinstatement Console.
 */
public class AdminPharmaciesFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String filter = "All";
    private String query = "";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "DGDA & PCB PARTNER COMPLIANCE"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Pharmacy KYC & Governance", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        LinearLayout search = PortalUiHelper.glassCard(requireContext(), false);
        EditText et = new EditText(requireContext());
        PortalUiHelper.styleSearchInput(requireContext(), et, "Search pharmacy name, branch or DGDA license...");
        et.setText(query);
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                String n = s.toString().trim();
                if (!n.equals(query)) {
                    query = n;
                    renderList(repo);
                }
            }
        });
        search.addView(et);
        root.addView(search);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("All", "Pending KYC", "Active", "Suspended"),
                filter, f -> {
                    filter = f;
                    render();
                }));

        LinearLayout wrap = new LinearLayout(requireContext());
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setTag("adminPhWrap");
        root.addView(wrap);
        renderList(repo);
    }

    private void renderList(@NonNull DemoEcosystemRepository repo) {
        LinearLayout wrap = root.findViewWithTag("adminPhWrap");
        if (wrap == null) return;
        wrap.removeAllViews();

        List<Pharmacy> all = new ArrayList<>();
        all.addAll(repo.getPendingPharmacies());
        all.addAll(repo.getPharmacies());

        for (Pharmacy p : all) {
            boolean isPending = repo.getPendingPharmacies().contains(p);
            boolean isSuspended = !isPending && !p.isOpen();
            if ("Pending KYC".equals(filter) && !isPending) continue;
            if ("Active".equals(filter) && (isPending || isSuspended)) continue;
            if ("Suspended".equals(filter) && !isSuspended) continue;
            if (!query.isEmpty()) {
                String hay = (p.getName() + " " + p.getBranch() + " " + p.getDgdaLicense()).toLowerCase(Locale.US);
                if (!hay.contains(query.toLowerCase(Locale.US))) continue;
            }

            LinearLayout card = PortalUiHelper.glassCard(requireContext(), isPending);
            String tone = isPending ? "warn" : (isSuspended ? "error" : "accent");
            String state = isPending ? "PENDING KYC" : (isSuspended ? "SUSPENDED" : "VERIFIED ACTIVE");

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), p.getName() + " · " + p.getBranch()),
                    PortalUiHelper.statusBadge(requireContext(), state, tone)));

            card.addView(PortalUiHelper.body(requireContext(),
                    "DGDA: " + p.getDgdaLicense() + "  ·  PCB: " + p.getPharmacistReg()
                            + "\n" + p.getAddress() + " · Hours: " + p.getOperatingHours(),
                    true));

            if (isPending) {
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(), "Review Docs", false, v -> showDocsDialog(p)),
                        PortalUiHelper.pillButton(requireContext(), "Approve KYC", true, v -> confirmApproval(repo, p, true)),
                        PortalUiHelper.pillButton(requireContext(), "Reject", false, v -> confirmApproval(repo, p, false))));
            } else {
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(), "Inspect KYC", false, v -> showDocsDialog(p)),
                        PortalUiHelper.pillButton(requireContext(),
                                isSuspended ? "Reinstate" : "Suspend",
                                isSuspended, v -> confirmSuspend(repo, p, !isSuspended))));
            }
            wrap.addView(card);
        }
    }

    private void showDocsDialog(@NonNull Pharmacy p) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("KYC Documents · " + p.getName())
                .setMessage("1. DGDA Retail Drug License: " + p.getDgdaLicense() + " [VERIFIED SCAN]\n"
                        + "2. Responsible Pharmacist PCB: " + p.getPharmacistReg() + " [GRADE-A MATCH]\n"
                        + "3. Cold-Chain Unit (2°C–8°C): " + (p.isColdChainCapable() ? "Equipped & Audited" : "Not Equipped") + "\n"
                        + "4. Branch Address: " + p.getAddress())
                .setPositiveButton("Close", null)
                .show();
    }

    private void confirmApproval(@NonNull DemoEcosystemRepository repo, @NonNull Pharmacy p, boolean approve) {
        if (!com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext())
                .hasPermission(com.getmedbd.core.permissions.PermissionManager.PERM_MANAGE_KYC)) {
            Toast.makeText(requireContext(), "Permission denied: KYC management required.", Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle((approve ? "Approve " : "Reject ") + p.getName() + "?")
                .setMessage(approve ? "This pharmacy will immediately appear in Customer Explore & Checkout."
                        : "Application will be marked rejected and removed from live queue.")
                .setPositiveButton(approve ? "Approve" : "Reject", (d, w) -> {
                    if (AppRuntimeConfig.isProductionMode()) {
                        RepositoryProvider.governance(requireContext()).reviewPartnerKycAtomic(
                                "pharmacy", p.getId(), approve,
                                approve ? "DGDA & PCB verified" : "Rejected during Admin KYC review",
                                res -> {
                                    if (res.status == ServiceResult.Status.LOADING) return;
                                    if (res.isSuccess()) {
                                        Toast.makeText(requireContext(), (approve ? "Approved " : "Rejected ") + p.getName(), Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(requireContext(), res.errorMessage != null ? res.errorMessage : "KYC update failed", Toast.LENGTH_LONG).show();
                                    }
                                });
                    } else {
                        repo.approveOrRejectPharmacy(p, approve);
                        Toast.makeText(requireContext(), (approve ? "Approved " : "Rejected ") + p.getName(), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmSuspend(@NonNull DemoEcosystemRepository repo, @NonNull Pharmacy p, boolean suspend) {
        if (!com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext())
                .hasPermission(com.getmedbd.core.permissions.PermissionManager.PERM_MANAGE_KYC)) {
            Toast.makeText(requireContext(), "Permission denied: KYC management required.", Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle((suspend ? "Suspend " : "Reinstate ") + p.getName() + "?")
                .setMessage(suspend ? "Customers will see this branch as temporarily closed." : "Restore active verified status.")
                .setPositiveButton("Confirm", (d, w) -> repo.setPharmacySuspended(p, suspend))
                .setNegativeButton("Cancel", null)
                .show();
    }
}
