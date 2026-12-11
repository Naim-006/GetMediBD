package com.getmedbd.portals.admin.users;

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
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.User;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Arrays;
import java.util.Locale;

/**
 * Admin Customer & Rider Fleet Governance Console:
 * Customer directory, account restriction, Rider KYC review (Approve / Reject / Suspend).
 */
public class UsersFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String mode = "Customers";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "USER & FLEET VERIFICATION"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Customers & Riders", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("Customers", "Riders Fleet"),
                mode, m -> {
                    mode = m;
                    render();
                }));

        if ("Customers".equals(mode)) {
            for (User u : repo.getCustomers()) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
                boolean restricted = "Restricted".equalsIgnoreCase(u.getRole());
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.cardTitle(requireContext(), u.getName()),
                        PortalUiHelper.statusBadge(requireContext(), restricted ? "RESTRICTED" : "ACTIVE", restricted ? "error" : "accent")));
                card.addView(PortalUiHelper.body(requireContext(),
                        u.getPhone() + " · " + u.getEmail() + "\nZone: " + u.getDefaultArea(), true));
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(),
                                restricted ? "Restore Account" : "Restrict Account",
                                restricted, v -> confirmCustomerAction(repo, u, !restricted))));
                root.addView(card);
            }
        } else {
            for (DemoModels.RiderApplicant r : repo.getRiders()) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), "Pending KYC".equalsIgnoreCase(r.status));
                String tone = "Verified".equalsIgnoreCase(r.status) ? "accent"
                        : ("Suspended".equalsIgnoreCase(r.status) ? "error" : "warn");
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.cardTitle(requireContext(), r.name + " (" + r.id + ")"),
                        PortalUiHelper.statusBadge(requireContext(), r.status.toUpperCase(Locale.US), tone)));
                card.addView(PortalUiHelper.body(requireContext(),
                        r.vehicle + " (" + r.plateNo + ") · Zone: " + r.zone
                                + "\n" + r.phone + " · ★ " + r.rating + " · " + r.trips + " trips",
                        true));
                if ("Pending KYC".equalsIgnoreCase(r.status)) {
                    card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                            PortalUiHelper.pillButton(requireContext(), "Approve Rider", true, v -> reviewRider(repo, r, true)),
                            PortalUiHelper.pillButton(requireContext(), "Reject", false, v -> reviewRider(repo, r, false))));
                } else {
                    boolean susp = "Suspended".equalsIgnoreCase(r.status);
                    card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                            PortalUiHelper.pillButton(requireContext(), susp ? "Reinstate" : "Suspend", susp,
                                    v -> repo.updateRiderStatus(r, susp ? "Verified" : "Suspended"))));
                }
                root.addView(card);
            }
        }
    }

    private void reviewRider(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.RiderApplicant r, boolean approve) {
        if (AppRuntimeConfig.isProductionMode()) {
            RepositoryProvider.governance(requireContext()).reviewPartnerKycAtomic(
                    "rider", r.id, approve,
                    approve ? "Rider NID & License approved" : "Rider KYC rejected",
                    res -> {
                        if (res.status == ServiceResult.Status.LOADING) return;
                        if (res.isSuccess()) {
                            Toast.makeText(requireContext(), (approve ? "Approved " : "Rejected ") + r.name, Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(requireContext(), res.errorMessage != null ? res.errorMessage : "Rider KYC failed", Toast.LENGTH_LONG).show();
                        }
                    });
            return;
        }
        repo.updateRiderStatus(r, approve ? "Verified" : "Suspended");
    }

    private void confirmCustomerAction(@NonNull DemoEcosystemRepository repo, @NonNull User u, boolean restrict) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle((restrict ? "Restrict " : "Restore ") + u.getName() + "?")
                .setPositiveButton("Confirm", (d, w) -> {
                    if (AppRuntimeConfig.isProductionMode()) {
                        RepositoryProvider.governance(requireContext()).setCustomerAccountStatusLive(
                                u.getId(), restrict ? "restricted" : "active",
                                res -> {
                                    if (res.status == ServiceResult.Status.LOADING) return;
                                    if (res.isSuccess()) {
                                        u.setRole(restrict ? "Restricted" : "Customer");
                                        repo.notifyExternalChange();
                                        Toast.makeText(requireContext(), u.getName() + (restrict ? " restricted" : " restored"), Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(requireContext(), res.errorMessage != null ? res.errorMessage : "Status update failed", Toast.LENGTH_LONG).show();
                                    }
                                });
                        return;
                    }
                    u.setRole(restrict ? "Restricted" : "Customer");
                    repo.logAudit("Admin", "Admin", (restrict ? "Restricted " : "Restored ") + u.getName());
                    repo.notifyExternalChange();
                    Toast.makeText(requireContext(), "Account updated", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }
}
