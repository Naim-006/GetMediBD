package com.getmedbd.portals.customer.reviews;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.databinding.FragmentReviewsBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Customer Verified Pharmacy Reviews & Feedback Submission Screen.
 */
public class ReviewsFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private FragmentReviewsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentReviewsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.reviewsRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnReviewsBack);
        GlassMotionHelper.attachSpringPress(binding.btnWriteReview);

        binding.btnReviewsBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());
        binding.btnWriteReview.setOnClickListener(v -> showWriteReviewDialog());
        binding.rvReviews.setLayoutManager(new LinearLayoutManager(requireContext()));
        render();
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
        if (binding != null) render();
    }

    private void render() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        List<DemoModels.ReviewItem> items = repo.getReviews();
        float d = getResources().getDisplayMetrics().density;

        binding.rvReviews.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout card = new LinearLayout(parent.getContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_glass_card);
                int p = Math.round(16 * d);
                card.setPadding(p, p, p, p);
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.bottomMargin = Math.round(10 * d);
                card.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
                DemoModels.ReviewItem r = items.get(pos);
                Pharmacy ph = repo.getPharmacyById(r.targetId);
                String targetName = ph != null ? ph.getName() + " · " + ph.getBranch() : "Verified Partner";

                LinearLayout card = (LinearLayout) holder.itemView;
                card.removeAllViews();

                TextView meta = new TextView(requireContext());
                meta.setText(String.format(Locale.US, "%s  ·  ★ %.1f  ·  %s", targetName, r.rating, r.date));
                meta.setTextSize(11f);
                meta.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_soft_sage));

                TextView author = new TextView(requireContext());
                author.setText(r.author);
                author.setTextSize(15f);
                author.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));
                author.setPadding(0, Math.round(4 * d), 0, 0);

                TextView body = new TextView(requireContext());
                body.setText(r.comment);
                body.setTextSize(12f);
                body.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));
                body.setPadding(0, Math.round(4 * d), 0, 0);

                card.addView(meta);
                card.addView(author);
                card.addView(body);

                if (r.pharmacyReply != null && !r.pharmacyReply.isEmpty()) {
                    TextView reply = new TextView(requireContext());
                    reply.setText("Pharmacy Reply: " + r.pharmacyReply);
                    reply.setTextSize(11f);
                    reply.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_accent_badge_text));
                    reply.setBackgroundResource(R.drawable.bg_glass_subtle);
                    int rp = Math.round(10 * d);
                    reply.setPadding(rp, rp, rp, rp);
                    LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                    );
                    rlp.topMargin = Math.round(8 * d);
                    reply.setLayoutParams(rlp);
                    card.addView(reply);
                }
            }

            @Override
            public int getItemCount() {
                return items.size();
            }
        });
    }

    private void showWriteReviewDialog() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        List<Pharmacy> pharmacies = repo.getPharmacies();
        if (pharmacies.isEmpty()) return;

        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(18 * d);
        box.setPadding(p, p, p, Math.round(8 * d));

        List<String> phNames = new ArrayList<>();
        for (Pharmacy ph : pharmacies) phNames.add(ph.getName() + " · " + ph.getBranch());

        Spinner spPharmacy = new Spinner(requireContext());
        spPharmacy.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, phNames));

        String[] stars = {"5.0 ★ Excellent", "4.5 ★ Very Good", "4.0 ★ Good", "3.0 ★ Average"};
        double[] starVals = {5.0, 4.5, 4.0, 3.0};
        Spinner spRating = new Spinner(requireContext());
        spRating.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, stars));

        EditText etComment = new EditText(requireContext());
        etComment.setHint("Share delivery packaging, authenticity & speed feedback...");
        etComment.setMinLines(3);

        box.addView(spPharmacy);
        box.addView(spRating);
        box.addView(etComment);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Write Verified Review")
                .setView(box)
                .setPositiveButton("Submit Review", (dialog, which) -> {
                    String comment = etComment.getText().toString().trim();
                    if (comment.isEmpty()) {
                        Toast.makeText(requireContext(), "Please enter a brief review comment", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    Pharmacy chosen = pharmacies.get(spPharmacy.getSelectedItemPosition());
                    double val = starVals[spRating.getSelectedItemPosition()];
                    repo.addReview(chosen.getId(), val, comment);
                    Toast.makeText(requireContext(), "Review posted!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
