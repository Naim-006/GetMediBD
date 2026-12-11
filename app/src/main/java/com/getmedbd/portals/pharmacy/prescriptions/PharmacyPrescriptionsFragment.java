package com.getmedbd.portals.pharmacy.prescriptions;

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
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.core.contracts.PrescriptionContract;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Arrays;
import java.util.Locale;

/**
 * Pharmacist Prescription Verification & Quotation Desk:
 * View customer Rx, inspect extracted lines & OCR confidence, adjust qty/price,
 * suggest alternative, send quotation, verify, or reject with reason.
 */
public class PharmacyPrescriptionsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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

        root.addView(PortalUiHelper.eyebrow(requireContext(), "PCB PHARMACIST DESK"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Prescription Requests", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.filterRow(requireContext(),
                Arrays.asList("All", "Pending Review", "Quoted", "Verified", "Rejected"),
                filter, f -> {
                    filter = f;
                    render();
                }));

        com.getmedbd.core.session.CurrentSession sess =
                com.getmedbd.core.auth.AuthSessionManager.getInstance(requireContext()).getSession();
        String scopedPharmacyId = sess != null && sess.getScopedEntityId() != null
                ? sess.getScopedEntityId() : repo.getActivePharmacyPortalId();

        for (DemoModels.DemoPrescription rx : repo.getPrescriptions()) {
            if (scopedPharmacyId != null && rx.pharmacyId != null && !scopedPharmacyId.equals(rx.pharmacyId)) continue;
            if (!"All".equals(filter) && !filter.equalsIgnoreCase(rx.status)) continue;

            LinearLayout card = PortalUiHelper.glassCard(requireContext(), true);
            String tone = "Rejected".equalsIgnoreCase(rx.status) ? "error"
                    : ("Pending Review".equalsIgnoreCase(rx.status) ? "warn" : "accent");

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), "#" + rx.id + " · " + rx.customerName),
                    PortalUiHelper.statusBadge(requireContext(), rx.status.toUpperCase(Locale.US), tone)));

            double totalQuote = 0;
            StringBuilder itemsTxt = new StringBuilder();
            for (DemoModels.DetectedLine ln : rx.lines) {
                totalQuote += ln.quotedPrice * ln.quantity;
                itemsTxt.append("• ").append(ln.quantity).append("× ").append(ln.name)
                        .append(" (").append(ln.dosage).append(") — ")
                        .append(CurrencyUtils.formatBdt(ln.quotedPrice)).append("\n");
            }

            TextView meta = PortalUiHelper.body(requireContext(),
                    rx.doctorName + " (" + rx.bmdcReg + ") · " + rx.hospital
                            + "\nArea: " + rx.area + " · OCR Confidence: " + rx.ocrConfidence + "% · Quote: " + CurrencyUtils.formatBdt(totalQuote)
                            + "\n\n" + itemsTxt.toString().trim(),
                    true);
            meta.setPadding(0, PortalUiHelper.dp(requireContext(), 6), 0, 0);
            card.addView(meta);

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(), "Review & Quote", true, v -> showReviewDialog(repo, rx)),
                    PortalUiHelper.pillButton(requireContext(), "Verify Rx", false, v ->
                            pushRxDecision(repo, rx.id, "Verified", "BMDC reg & dosage verified by PCB Pharmacist."))));
            root.addView(card);
        }
    }

    private void showReviewDialog(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.DemoPrescription rx) {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = PortalUiHelper.dp(requireContext(), 18);
        box.setPadding(p, p, p, PortalUiHelper.dp(requireContext(), 8));

        TextView preview = new TextView(requireContext());
        preview.setText("Prescription Sheet:\n" + rx.doctorName + " (" + rx.bmdcReg + ")\n"
                + rx.hospital + " · Urgency: " + rx.urgency + "\nCustomer Area: " + rx.area);
        box.addView(preview);

        EditText etNotes = new EditText(requireContext());
        etNotes.setHint("Pharmacist note or generic alternative suggestion...");
        etNotes.setText(rx.clinicalNotes != null && !rx.clinicalNotes.isEmpty()
                ? rx.clinicalNotes
                : "All items verified in branch stock. Ready for dispatch.");
        box.addView(etNotes);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Pharmacist Rx Quotation #" + rx.id)
                .setView(box)
                .setPositiveButton("Send Quote to Customer", (dialog, which) ->
                        pushRxDecision(repo, rx.id, "Quoted", etNotes.getText().toString().trim()))
                .setNeutralButton("Approve & Verify", (dialog, which) ->
                        pushRxDecision(repo, rx.id, "Verified", etNotes.getText().toString().trim()))
                .setNegativeButton("Reject Rx", (dialog, which) ->
                        pushRxDecision(repo, rx.id, "Rejected", "Unclear prescription / missing BMDC seal. Please re-upload."))
                .show();
    }

    private void pushRxDecision(@NonNull DemoEcosystemRepository repo, @NonNull String rxId, @NonNull String decision, @NonNull String notes) {
        if (AppRuntimeConfig.isProductionMode()) {
            RepositoryProvider.prescriptions(requireContext()).updatePrescriptionReview(rxId, decision, notes,
                    new PrescriptionContract.Callback<Boolean>() {
                        @Override public void onSuccess(@NonNull Boolean data) {
                            Toast.makeText(requireContext(), decision + " #" + rxId, Toast.LENGTH_SHORT).show();
                        }
                        @Override public void onError(@NonNull String message) {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                        }
                    });
            return;
        }
        repo.reviewPrescription(rxId, decision, notes);
        Toast.makeText(requireContext(), decision + " #" + rxId, Toast.LENGTH_SHORT).show();
    }
}
