package com.getmedbd.portals.superintendent.audit;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.ui.components.PortalUiHelper;
import java.util.Arrays;

/**
 * SuperAdmin Immutable Cross-Portal System Audit Log Stream.
 */
public class AuditFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private LinearLayout root;
    private String portalFilter = "All";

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "IMMUTABLE AUDIT STREAM"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Cross-Portal Audit Trail", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("All", "Customer", "Pharmacy", "Rider", "Admin", "SuperAdmin"),
                portalFilter, f -> {
                    portalFilter = f;
                    render();
                }));

        for (DemoModels.AuditEvent ev : repo.getAuditLogs()) {
            if (!"All".equals(portalFilter) && !portalFilter.equalsIgnoreCase(ev.portal)) continue;

            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), ev.id + " · " + ev.actor),
                    PortalUiHelper.statusBadge(requireContext(), ev.portal + " · " + ev.time, "accent")));
            card.addView(PortalUiHelper.body(requireContext(), ev.action, true));
            root.addView(card);
        }
    }
}
