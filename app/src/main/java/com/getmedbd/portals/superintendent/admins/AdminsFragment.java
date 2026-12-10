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
            top.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "+ Create New Admin", true, v -> showAdminFormDialog(repo, null))));
            root.addView(top);

            for (DemoModels.AdminAccount a : repo.getAdmins()) {
                LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.cardTitle(requireContext(), a.name + " (" + a.id + ")"),
                        PortalUiHelper.statusBadge(requireContext(), a.active ? "ACTIVE" : "DEACTIVATED", a.active ? "accent" : "error")));
                card.addView(PortalUiHelper.body(requireContext(),
                        a.roleTitle + " · " + a.zone + "\n" + a.email, true));
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                        PortalUiHelper.pillButton(requireContext(), "Edit Role", false, v -> showAdminFormDialog(repo, a)),
                        PortalUiHelper.pillButton(requireContext(), a.active ? "Deactivate" : "Reactivate", !a.active,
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

    private void showAdminFormDialog(@NonNull DemoEcosystemRepository repo, @Nullable DemoModels.AdminAccount existing) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = PortalUiHelper.dp(requireContext(), 18);
        box.setPadding(p, p, p, PortalUiHelper.dp(requireContext(), 8));

        EditText etName = new EditText(requireContext());
        etName.setHint("Full Name");
        EditText etEmail = new EditText(requireContext());
        etEmail.setHint("Email (@getmedibd.com)");
        EditText etRole = new EditText(requireContext());
        etRole.setHint("Role Title (e.g., Pharmacy KYC Lead)");
        EditText etZone = new EditText(requireContext());
        etZone.setHint("Coverage Zone");
        if (existing != null) {
            etName.setText(existing.name);
            etEmail.setText(existing.email);
            etRole.setText(existing.roleTitle);
            etZone.setText(existing.zone);
        }

        box.addView(etName);
        box.addView(etEmail);
        box.addView(etRole);
        box.addView(etZone);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(existing == null ? "Create Operations Admin" : "Edit " + existing.name)
                .setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String n = etName.getText().toString().trim();
                    if (n.isEmpty()) return;
                    if (existing == null) {
                        repo.getAdmins().add(new DemoModels.AdminAccount(
                                "ADM-0" + (repo.getAdmins().size() + 1),
                                n,
                                etEmail.getText().toString().trim(),
                                etRole.getText().toString().trim(),
                                etZone.getText().toString().trim(),
                                true));
                        repo.logAudit("SuperAdmin", "Asha (SuperAdmin)", "Created admin " + n);
                    } else {
                        existing.name = n;
                        existing.email = etEmail.getText().toString().trim();
                        existing.roleTitle = etRole.getText().toString().trim();
                        existing.zone = etZone.getText().toString().trim();
                        repo.logAudit("SuperAdmin", "Asha (SuperAdmin)", "Updated admin " + n);
                    }
                    repo.notifyExternalChange();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmToggleAdmin(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.AdminAccount a) {
        boolean next = !a.active;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle((next ? "Reactivate " : "Deactivate ") + a.name + "?")
                .setMessage(next ? "Admin privileges will be restored." : "Admin access will be immediately revoked.")
                .setPositiveButton("Confirm", (d, w) -> {
                    a.active = next;
                    repo.logAudit("SuperAdmin", "Asha (SuperAdmin)", (next ? "Reactivated " : "Deactivated ") + a.name);
                    repo.notifyExternalChange();
                    Toast.makeText(requireContext(), a.name + (next ? " active" : " deactivated"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
