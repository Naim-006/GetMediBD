package com.getmedbd.portals.admin.complaints;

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
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Arrays;

/**
 * Admin Customer Support Tickets, Dispute Refunds & Community Reviews Moderation.
 */
public class ComplaintsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String mode = "Disputes";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "SUPPORT & MODERATION"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Disputes, Refunds & Reviews", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("Disputes", "Reviews Moderation"),
                mode, m -> {
                    mode = m;
                    render();
                }));

        if ("Disputes".equals(mode)) {
            for (DemoModels.DisputeTicket t : repo.getDisputes()) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), "Open".equalsIgnoreCase(t.status));
                String tone = "Open".equalsIgnoreCase(t.status) ? "warn"
                        : ("Escalated".equalsIgnoreCase(t.status) ? "error" : "accent");

                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.cardTitle(requireContext(), t.id + " · #" + t.orderId + " (" + CurrencyUtils.formatBdt(t.amount) + ")"),
                        PortalUiHelper.statusBadge(requireContext(), t.status, tone)));
                card.addView(PortalUiHelper.body(requireContext(),
                        t.customerName + " vs " + t.pharmacyName + " · Severity: " + t.severity + "\n" + t.issue,
                        true));
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(), "Issue Refund", true, v -> confirmResolve(repo, t, "Refunded")),
                        PortalUiHelper.pillButton(requireContext(), "Escalate", false, v -> confirmResolve(repo, t, "Escalated")),
                        PortalUiHelper.pillButton(requireContext(), "Resolve", false, v -> confirmResolve(repo, t, "Resolved"))));
                root.addView(card);
            }
        } else {
            for (DemoModels.ReviewItem r : new java.util.ArrayList<>(repo.getReviews())) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
                card.addView(PortalUiHelper.cardTitle(requireContext(), r.author + " · ★ " + r.rating));
                card.addView(PortalUiHelper.body(requireContext(), r.comment, true));
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(), "Remove Violating Review", false, v -> {
                            if (AppRuntimeConfig.isProductionMode()) {
                                RepositoryProvider.governance(requireContext()).deleteReviewLive(r.id, res -> {
                                    if (res.status == ServiceResult.Status.LOADING) return;
                                    if (res.isSuccess()) {
                                        repo.getReviews().remove(r);
                                        repo.notifyExternalChange();
                                        Toast.makeText(requireContext(), "Review removed from Supabase", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(requireContext(), res.errorMessage != null ? res.errorMessage : "Delete failed", Toast.LENGTH_LONG).show();
                                    }
                                });
                                return;
                            }
                            repo.getReviews().remove(r);
                            repo.logAudit("Admin", "Admin", "Moderated review " + r.id);
                            repo.notifyExternalChange();
                            Toast.makeText(requireContext(), "Review removed", Toast.LENGTH_SHORT).show();
                        })));
                root.addView(card);
            }
        }
    }

    private void confirmResolve(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.DisputeTicket t, @NonNull String res) {
        if (!com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext())
                .hasPermission(com.getmedbd.core.permissions.PermissionManager.PERM_RESOLVE_DISPUTES)) {
            Toast.makeText(requireContext(), "Permission denied: dispute resolution authority required.", Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Mark " + t.id + " as " + res + "?")
                .setMessage("Amount affected: " + CurrencyUtils.formatBdt(t.amount))
                .setPositiveButton("Confirm", (d, w) -> {
                    if (AppRuntimeConfig.isProductionMode()) {
                        RepositoryProvider.governance(requireContext()).resolveSupportTicketLive(t.id, res, out -> {
                            if (out.status == ServiceResult.Status.LOADING) return;
                            if (out.isSuccess()) {
                                t.status = res;
                                repo.notifyExternalChange();
                                Toast.makeText(requireContext(), t.id + " -> " + res, Toast.LENGTH_SHORT).show();
                            } else {
                                Toast.makeText(requireContext(), out.errorMessage != null ? out.errorMessage : "Ticket update failed", Toast.LENGTH_LONG).show();
                            }
                        });
                        return;
                    }
                    repo.resolveDispute(t, res);
                    Toast.makeText(requireContext(), t.id + " -> " + res, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
