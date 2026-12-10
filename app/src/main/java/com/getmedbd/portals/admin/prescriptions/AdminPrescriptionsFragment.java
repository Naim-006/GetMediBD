package com.getmedbd.portals.admin.prescriptions;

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

/**
 * Admin Prescription Compliance Audit & BMDC Verification Monitor.
 */
public class AdminPrescriptionsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "DGDA PRESCRIPTION AUDIT"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Prescription Monitoring", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        for (DemoModels.DemoPrescription rx : repo.getPrescriptions()) {
            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            String tone = "Rejected".equalsIgnoreCase(rx.status) ? "error"
                    : ("Pending Review".equalsIgnoreCase(rx.status) ? "warn" : "accent");

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), "#" + rx.id + " · " + rx.customerName),
                    PortalUiHelper.statusBadge(requireContext(), rx.status, tone)));

            card.addView(PortalUiHelper.body(requireContext(),
                    rx.doctorName + " (" + rx.bmdcReg + ") · " + rx.hospital
                            + "\nAssigned Pharmacy: " + rx.pharmacyName + " · OCR Confidence: " + rx.ocrConfidence + "%",
                    true));

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Audit Approve", true, v -> {
                        repo.reviewPrescription(rx.id, "Verified", "Verified in Admin Rx Compliance Audit.");
                        Toast.makeText(requireContext(), "Verified #" + rx.id, Toast.LENGTH_SHORT).show();
                    }),
                    PortalUiHelper.pillButton(requireContext(), "Flag / Reject", false, v ->
                            repo.reviewPrescription(rx.id, "Rejected", "Flagged for manual BMDC review by Admin."))));
            root.addView(card);
        }
    }
}
