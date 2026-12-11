package com.getmedbd.portals.admin.orders;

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
import com.getmedbd.core.contracts.OrderContract;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Admin Order Monitoring, Manual Rider Assignment, Cancel & Refund Override Console.
 */
public class AdminOrdersFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String filter = "All";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "ALL DHAKA ORDERS"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Live Order Monitor", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("All", "New Order", "Pending Rx", "Ready for Rider", "Picked Up", "Delivered", "Cancelled"),
                filter, f -> {
                    filter = f;
                    render();
                }));

        for (Order o : repo.getOrders()) {
            String st = o.getStatus() != null ? o.getStatus() : "";
            if (!"All".equals(filter) && !filter.equalsIgnoreCase(st)) continue;

            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            String tone = ("Cancelled".equalsIgnoreCase(st) || "Rejected".equalsIgnoreCase(st)) ? "error"
                    : ("New Order".equalsIgnoreCase(st) || "Pending Rx".equalsIgnoreCase(st) ? "warn" : "accent");

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), "#" + o.getId() + " · " + CurrencyUtils.formatBdt(o.getTotal())),
                    PortalUiHelper.statusBadge(requireContext(), st.toUpperCase(Locale.US), tone)));

            card.addView(PortalUiHelper.body(requireContext(),
                    o.getCustomerName() + " (" + o.getCustomerArea() + ") -> " + o.getPharmacyName()
                            + "\nRider: " + o.getRiderName() + " · Pay: " + o.getPaymentMethod(),
                    true));

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Assign Rider", true, v -> showAssignRiderDialog(repo, o)),
                    PortalUiHelper.pillButton(requireContext(), "Cancel / Refund", false, v -> confirmCancel(repo, o))));
            root.addView(card);
        }
    }

    private void showAssignRiderDialog(@NonNull DemoEcosystemRepository repo, @NonNull Order o) {
        if (!com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext())
                .hasPermission(com.getmedbd.core.permissions.PermissionManager.PERM_REASSIGN_ORDERS)) {
            Toast.makeText(requireContext(), "Permission denied: order reassignment required.", Toast.LENGTH_LONG).show();
            return;
        }
        List<String> names = new ArrayList<>();
        for (DemoModels.RiderApplicant r : repo.getRiders()) {
            names.add(r.name + " (" + r.zone + ")");
        }
        String[] arr = names.toArray(new String[0]);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Assign Rider to #" + o.getId())
                .setItems(arr, (dialog, which) -> {
                    String chosen = repo.getRiders().get(which).name;
                    o.setRiderName(chosen);
                    if (AppRuntimeConfig.isProductionMode()) {
                        RepositoryProvider.orders(requireContext()).updateOrderStatus(o.getId(), "Ready for Rider", new OrderContract.Callback<Order>() {
                            @Override public void onSuccess(@NonNull Order data) {
                                Toast.makeText(requireContext(), "Assigned " + chosen, Toast.LENGTH_SHORT).show();
                            }
                            @Override public void onError(@NonNull String message) {
                                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                            }
                        });
                    } else {
                        repo.updateOrderStatus(o.getId(), "Ready for Rider", "Admin Assigned " + chosen);
                        Toast.makeText(requireContext(), "Assigned " + chosen, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void confirmCancel(@NonNull DemoEcosystemRepository repo, @NonNull Order o) {
        if (!com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext())
                .hasPermission(com.getmedbd.core.permissions.PermissionManager.PERM_RESOLVE_DISPUTES)) {
            Toast.makeText(requireContext(), "Permission denied: refund authority required.", Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cancel & Refund #" + o.getId() + "?")
                .setMessage("Cancel order and record refund review for " + CurrencyUtils.formatBdt(o.getTotal()) + " (" + o.getPaymentMethod() + ")?")
                .setPositiveButton("Confirm Cancel", (d, w) -> {
                    if (AppRuntimeConfig.isProductionMode()) {
                        RepositoryProvider.orders(requireContext()).updateOrderStatus(o.getId(), "Cancelled", new OrderContract.Callback<Order>() {
                            @Override public void onSuccess(@NonNull Order data) {
                                Toast.makeText(requireContext(), "Order #" + o.getId() + " cancelled in Supabase", Toast.LENGTH_SHORT).show();
                            }
                            @Override public void onError(@NonNull String message) {
                                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                            }
                        });
                    } else {
                        repo.updateOrderStatus(o.getId(), "Cancelled", "Admin Refund Override");
                        Toast.makeText(requireContext(), "Order #" + o.getId() + " cancelled & refunded", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Keep Order", null)
                .show();
    }
}
