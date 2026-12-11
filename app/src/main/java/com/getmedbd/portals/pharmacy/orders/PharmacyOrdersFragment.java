package com.getmedbd.portals.pharmacy.orders;

import android.content.Intent;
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
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Pharmacy Incoming & Active Order Queue with status filters, branch scope toggle,
 * search bar, and one-tap progression to Ready for Rider.
 */
public class PharmacyOrdersFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String selectedFilter = "All";
    private boolean allBranches = true;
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
        com.getmedbd.core.session.CurrentSession session =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        String scopedId = session != null && session.getScopedEntityId() != null ? session.getScopedEntityId() : repo.getActivePharmacyPortalId();
        Pharmacy active = repo.getPharmacyById(scopedId);

        root.addView(PortalUiHelper.eyebrow(requireContext(), "AUTHORIZED BRANCH QUEUE"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Incoming & Active Orders", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        // Scope + Search
        LinearLayout searchCard = PortalUiHelper.glassCard(requireContext(), false);
        EditText et = new EditText(requireContext());
        PortalUiHelper.styleSearchInput(requireContext(), et, "Search Order ID or customer name...");
        et.setText(query);
        et.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                String next = s.toString().trim();
                if (!next.equals(query)) {
                    query = next;
                    renderOrdersList(repo, active);
                }
            }
        });
        searchCard.addView(et);
        root.addView(searchCard);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("All", "New Order", "Pending Rx", "Accepted", "Preparing", "Ready for Rider", "Delivered", "Cancelled"),
                selectedFilter, f -> {
                    selectedFilter = f;
                    render();
                }));

        LinearLayout listContainer = new LinearLayout(requireContext());
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setTag("ordersListContainer");
        root.addView(listContainer);
        renderOrdersList(repo, active);
    }

    private void renderOrdersList(@NonNull DemoEcosystemRepository repo, @Nullable Pharmacy active) {
        LinearLayout container = root.findViewWithTag("ordersListContainer");
        if (container == null) return;
        container.removeAllViews();

        List<Order> list = new ArrayList<>();
        for (Order o : repo.getOrders()) {
            if (active != null && !active.getId().equals(o.getPharmacyId())) continue;
            String st = o.getStatus() != null ? o.getStatus() : "";
            if (!"All".equals(selectedFilter) && !selectedFilter.equalsIgnoreCase(st)) continue;
            if (!query.isEmpty()) {
                String hay = (o.getId() + " " + o.getCustomerName() + " " + o.getCustomerArea()).toLowerCase(Locale.US);
                if (!hay.contains(query.toLowerCase(Locale.US))) continue;
            }
            list.add(o);
        }

        if (list.isEmpty()) {
            LinearLayout empty = PortalUiHelper.glassCard(requireContext(), false);
            empty.addView(PortalUiHelper.cardTitle(requireContext(), "No Orders Match Filter"));
            empty.addView(PortalUiHelper.body(requireContext(), "Switch filter to All or place a customer order in Customer Portal to test live sync.", true));
            container.addView(empty);
            return;
        }

        for (Order o : list) {
            LinearLayout card = PortalUiHelper.glassCard(requireContext(), true);
            String st = o.getStatus() != null ? o.getStatus() : "New Order";
            String tone = ("Cancelled".equalsIgnoreCase(st) || "Rejected".equalsIgnoreCase(st)) ? "error"
                    : ("Pending Rx".equalsIgnoreCase(st) || "New Order".equalsIgnoreCase(st) ? "warn" : "accent");

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), "#" + o.getId() + "  ·  " + CurrencyUtils.formatBdt(o.getTotal())),
                    PortalUiHelper.statusBadge(requireContext(), st.toUpperCase(Locale.US), tone)));

            TextView meta = PortalUiHelper.body(requireContext(),
                    o.getCustomerName() + " (" + o.getCustomerArea() + ") · " + o.getPharmacyName() + "\n"
                            + o.getItems().size() + " items · Pay: " + o.getPaymentMethod() + (o.isColdChain() ? " · Cold-Chain " + o.getTempReading() : ""),
                    true);
            meta.setPadding(0, PortalUiHelper.dp(requireContext(), 6), 0, 0);
            card.addView(meta);

            TextView nextBtn = null;
            if ("New Order".equalsIgnoreCase(st) || "Pending Rx".equalsIgnoreCase(st)) {
                nextBtn = PortalUiHelper.pillButton(requireContext(), "Accept Order", true, v -> {
                    repo.updateOrderStatus(o.getId(), "Accepted", o.getPharmacyName());
                    Toast.makeText(requireContext(), "Accepted #" + o.getId(), Toast.LENGTH_SHORT).show();
                });
            } else if ("Accepted".equalsIgnoreCase(st)) {
                nextBtn = PortalUiHelper.pillButton(requireContext(), "Mark Preparing", true, v ->
                        repo.updateOrderStatus(o.getId(), "Preparing", o.getPharmacyName()));
            } else if ("Preparing".equalsIgnoreCase(st)) {
                nextBtn = PortalUiHelper.pillButton(requireContext(), "Dispatch Ready -> Rider", true, v -> {
                    repo.updateOrderStatus(o.getId(), "Ready for Rider", o.getPharmacyName());
                    Toast.makeText(requireContext(), "Order #" + o.getId() + " sent to Rider Queue!", Toast.LENGTH_SHORT).show();
                });
            }

            TextView openBtn = PortalUiHelper.pillButton(requireContext(), "Details", false, v -> {
                Intent i = new Intent(requireContext(), PharmacyOrderDetailActivity.class);
                i.putExtra(PharmacyOrderDetailActivity.EXTRA_ORDER_ID, o.getId());
                startActivity(i);
            });

            if (nextBtn != null) {
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(), nextBtn, openBtn));
            } else {
                card.addView(PortalUiHelper.horizontalWrapRow(requireContext(), openBtn));
            }
            container.addView(card);
        }
    }
}
