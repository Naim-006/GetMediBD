package com.getmedbd.portals.pharmacy.reviews;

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
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.ui.components.PortalUiHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.Locale;

/**
 * Pharmacy Customer Reviews & Pharmacist Public Reply Moderation.
 */
public class PharmacyReviewsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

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
        Pharmacy active = repo.getActivePharmacy();

        root.addView(PortalUiHelper.eyebrow(requireContext(), "PATIENT FEEDBACK"));
        TextView title = PortalUiHelper.serifTitle(requireContext(), "Store Reviews & Replies", 24f);
        title.setPadding(0, PortalUiHelper.dp(requireContext(), 4), 0, PortalUiHelper.dp(requireContext(), 8));
        root.addView(title);

        root.addView(PortalUiHelper.kpiRow(requireContext(),
                new String[]{"Branch Rating", "Verified Reviews"},
                new String[]{
                        active != null ? String.format(Locale.US, "★ %.1f", active.getRating()) : "★ 4.9",
                        String.valueOf(repo.getReviews().size())
                }));

        for (DemoModels.ReviewItem r : repo.getReviews()) {
            LinearLayout card = PortalUiHelper.glassCard(requireContext(), false);
            Pharmacy ph = repo.getPharmacyById(r.targetId);
            String phLabel = ph != null ? ph.getName() + " · " + ph.getBranch() : "Partner Branch";

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.cardTitle(requireContext(), r.author + "  ·  ★ " + r.rating),
                    PortalUiHelper.statusBadge(requireContext(), r.date, "accent")));

            card.addView(PortalUiHelper.body(requireContext(), phLabel + "\n" + r.comment, true));
            if (r.pharmacyReply != null && !r.pharmacyReply.isEmpty()) {
                TextView reply = PortalUiHelper.body(requireContext(), "Your Reply: " + r.pharmacyReply, false);
                reply.setPadding(0, PortalUiHelper.dp(requireContext(), 6), 0, 0);
                card.addView(reply);
            }

            card.addView(PortalUiHelper.horizontalWrapRow(requireContext(),
                    PortalUiHelper.pillButton(requireContext(),
                            (r.pharmacyReply == null || r.pharmacyReply.isEmpty()) ? "Reply to Patient" : "Edit Reply",
                            true, v -> showReplyDialog(repo, r))));
            root.addView(card);
        }
    }

    private void showReplyDialog(@NonNull DemoEcosystemRepository repo, @NonNull DemoModels.ReviewItem review) {
        EditText et = new EditText(requireContext());
        et.setHint("Write polite pharmacist response...");
        et.setText(review.pharmacyReply);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Reply to " + review.author)
                .setView(et)
                .setPositiveButton("Post Reply", (dialog, which) -> {
                    review.pharmacyReply = et.getText().toString().trim();
                    repo.notifyExternalChange();
                    Toast.makeText(requireContext(), "Reply updated!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
