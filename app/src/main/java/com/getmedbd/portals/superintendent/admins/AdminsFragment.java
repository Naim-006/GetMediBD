package com.getmedbd.portals.superintendent.admins;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.R;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.User;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Arrays;

/**
 * SuperAdmin Admin Directory & All-Users Management:
 * Create Admin, Edit Role/Zone, Activate/Deactivate Admin with confirmation, and View All Users.
 */
public class AdminsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String mode = "Admin Directory";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "IAM & ROLE PROVISIONING"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Admins & Global Users", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("Admin Directory", "All Users Directory"),
                mode, m -> {
                    mode = m;
                    render();
                }));

        if ("Admin Directory".equals(mode)) {
            LinearLayout top = PortalUiHelper.glassCard(requireContext(), true);
            top.addView(PortalUiHelper.cardTitle(requireContext(), "Delegated Operations Administrators"));
            top.addView(PortalUiHelper.body(requireContext(),
                    "Privileged admin accounts are provisioned server-side in Supabase (user_roles + admin_permissions + MFA) and never created from client apps.", true));
            top.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Provisioning Guide", true, v -> showAdminProvisioningDialog())));
            root.addView(top);

            if (repo.getAdmins().isEmpty()) {
                LinearLayout empty = PortalUiHelper.glassCard(requireContext(), false);
                empty.addView(PortalUiHelper.body(requireContext(),
                        "No delegated admin records loaded yet. Invite admins via Supabase Auth and assign role='admin' in public.user_roles.", false));
                root.addView(empty);
            }

            for (DemoModels.AdminAccount a : repo.getAdmins()) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.cardTitle(requireContext(), a.name + " (" + a.id + ")"),
                        PortalUiHelper.statusBadge(requireContext(), a.active ? "ACTIVE" : "DEACTIVATED", a.active ? "accent" : "error")));
                card.addView(PortalUiHelper.body(requireContext(),
                        a.roleTitle + " · " + a.zone + "\n" + a.email, true));
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(), a.active ? "Suspend Admin" : "Reactivate Admin", !a.active,
                                v -> confirmToggleAdmin(repo, a))));
                root.addView(card);
            }
        } else {
            for (User u : repo.getCustomers()) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.cardTitle(requireContext(), u.getName()),
                        PortalUiHelper.statusBadge(requireContext(), u.getRole() != null ? u.getRole() : "Customer", "accent")));
                card.addView(PortalUiHelper.body(requireContext(),
                        u.getEmail() + " · " + u.getPhone() + " · " + u.getDefaultArea(), true));
                root.addView(card);
            }
        }
    }

    private void showAdminProvisioningDialog() {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Server-Side Admin Provisioning")
                .setMessage("To protect marketplace integrity, new Admin or SuperAdmin accounts cannot be created from the mobile APK.\n\nProvision via Supabase Dashboard -> Authentication -> Invite User, then insert an active row into public.user_roles and grant keys in public.admin_permissions.")
                .setPositiveButton("Understood", null)
                .show();
    }

    private void confirmToggleAdmin(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.AdminAccount a) {
        boolean next = !a.active;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle((next ? "Reactivate " : "Suspend ") + a.name + "?")
                .setMessage(next ? "Admin account status will be restored." : "Admin access will be immediately suspended.")
                .setPositiveButton("Confirm", (d, w) -> {
                    String statusValue = next ? "active" : "suspended";
                    com.getmedbd.db.remote.repository.RepositoryProvider.governance(requireContext())
                            .setCustomerAccountStatusLive(a.id, statusValue, res -> {
                                if (!isAdded()) return;
                                if (res.isSuccess()) {
                                    a.active = next;
                                    com.getmedbd.core.session.CurrentSession sess =
                                            com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
                                    String actor = sess != null ? sess.getFullName() : "SuperAdmin";
                                    com.getmedbd.db.remote.supabase.SupabaseLiveSync.insertAuditEvent(
                                            requireContext(), "SuperAdmin", actor, (next ? "Reactivated " : "Suspended ") + a.name);
                                    repo.notifyExternalChange();
                                    Toast.makeText(requireContext(), a.name + (next ? " active" : " suspended"), Toast.LENGTH_SHORT).show();
                                } else if (res.isError()) {
                                    Toast.makeText(requireContext(), res.errorMessage, Toast.LENGTH_LONG).show();
                                }
                            });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
