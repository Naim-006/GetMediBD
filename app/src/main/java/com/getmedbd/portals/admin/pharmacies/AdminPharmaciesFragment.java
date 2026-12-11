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
        if (!AppRuntimeConfig.isProductionMode()) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("KYC Documents · " + p.getName())
                    .setMessage("DGDA License: " + p.getDgdaLicense() + "\nPCB Reg: " + p.getPharmacistReg()
                            + "\nCold-Chain: " + (p.isColdChainCapable() ? "Equipped" : "Standard")
                            + "\nAddress: " + p.getAddress())
                    .setPositiveButton("Close", null)
                    .show();
            return;
        }
        Toast.makeText(requireContext(), "Fetching uploaded KYC documents...", Toast.LENGTH_SHORT).show();
        RepositoryProvider.governance(requireContext()).fetchVerificationDocuments(p.getId(), res -> {
            if (!isAdded()) return;
            if (res.status == ServiceResult.Status.LOADING) return;
            if (!res.isSuccess() || res.data == null) {
                Toast.makeText(requireContext(), res.errorMessage != null ? res.errorMessage : "Unable to load docs.", Toast.LENGTH_LONG).show();
                return;
            }
            if (res.data.isEmpty()) {
                new MaterialAlertDialogBuilder(requireContext())
                        .setTitle("KYC Details · " + p.getName())
                        .setMessage("DGDA License: " + p.getDgdaLicense()
                                + "\nPCB Reg: " + p.getPharmacistReg()
                                + "\nAddress: " + p.getAddress()
                                + "\n\nNo private storage files attached yet.")
                        .setPositiveButton("Close", null)
                        .show();
                return;
            }
            String[] labels = new String[res.data.size()];
            for (int i = 0; i < res.data.size(); i++) {
                com.getmedbd.db.remote.supabase.SupabaseDataModels.VerificationDocDto d = res.data.get(i);
                labels[i] = d.docType + " (" + d.mimeType + ") · Tap to open";
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Uploaded KYC Files · " + p.getName())
                    .setItems(labels, (dialog, which) -> {
                        com.getmedbd.db.remote.supabase.SupabaseDataModels.VerificationDocDto chosen = res.data.get(which);
                        RepositoryProvider.storage(requireContext()).createSignedDownloadUrl(
                                chosen.bucketId, chosen.storagePath, 300,
                                urlRes -> {
                                    if (!isAdded() || urlRes.status == ServiceResult.Status.LOADING) return;
                                    if (urlRes.isSuccess() && urlRes.data != null) {
                                        startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(urlRes.data)));
                                    } else {
                                        Toast.makeText(requireContext(), urlRes.errorMessage != null ? urlRes.errorMessage : "Signed URL failed.", Toast.LENGTH_LONG).show();
                                    }
                                });
                    })
                    .setNegativeButton("Close", null)
                    .show();
        });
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
                .setPositiveButton("Confirm", (d, w) -> {
                    if (AppRuntimeConfig.isProductionMode()) {
                        RepositoryProvider.governance(requireContext()).setPharmacySuspendedLive(
                                p.getId(), suspend, res -> {
                                    if (res.status == ServiceResult.Status.LOADING) return;
                                    if (res.isSuccess()) {
                                        Toast.makeText(requireContext(), (suspend ? "Suspended " : "Reinstated ") + p.getName(), Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(requireContext(), res.errorMessage != null ? res.errorMessage : "Update failed.", Toast.LENGTH_LONG).show();
                                    }
                                });
                    } else {
                        repo.setPharmacySuspended(p, suspend);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
