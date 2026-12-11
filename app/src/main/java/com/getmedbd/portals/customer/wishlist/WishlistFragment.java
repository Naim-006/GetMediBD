package com.getmedbd.portals.customer.wishlist;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.databinding.FragmentWishlistBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.portals.customer.medicines.MedicineDetailsActivity;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.ProductBentoCard;
import java.util.List;

/**
 * Customer Saved Wishlist & Recently Viewed Products Grid.
 */
public class WishlistFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private FragmentWishlistBinding binding;
    private boolean showRecent = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentWishlistBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.wishlistRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnWishlistBack);
        binding.btnWishlistBack.setOnClickListener(v -> requireActivity().getSupportFragmentManager().popBackStack());

        binding.rvWishlist.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        renderTabs();
        renderGrid();
    }

    @Override
    public void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        renderGrid();
    }

    @Override
    public void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        if (binding != null) renderGrid();
    }

    private void renderTabs() {
        binding.wishlistModeTabs.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        String[] labels = {"Saved Wishlist", "Recently Viewed"};
        for (int i = 0; i < labels.length; i++) {
            final boolean isRecentTab = (i == 1);
            boolean active = (showRecent == isRecentTab);
            TextView pill = new TextView(requireContext());
            pill.setText(labels[i]);
            pill.setTextSize(12f);
            pill.setTextColor(ContextCompat.getColor(requireContext(), active ? R.color.gm_pill_primary_text : R.color.gm_text_secondary));
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(16 * d), Math.round(8 * d), Math.round(16 * d), Math.round(8 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                showRecent = isRecentTab;
                renderTabs();
                renderGrid();
            });
            binding.wishlistModeTabs.addView(pill);
        }
    }

    private void renderGrid() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        List<Medicine> list = showRecent ? repo.getRecentlyViewedMedicines() : repo.getWishlistMedicines();

        if (list.isEmpty()) {
            binding.wishlistEmptyState.setVisibility(View.VISIBLE);
            binding.wishlistEmptyState.bind(
                    R.drawable.ic_gm_heart,
                    showRecent ? "No Recently Viewed Medicines" : "Your Wishlist Is Empty",
                    "Tap the heart icon on any medicine detail page to keep track of price & stock.",
                    "Back",
                    v -> requireActivity().getSupportFragmentManager().popBackStack()
            );
        } else {
            binding.wishlistEmptyState.setVisibility(View.GONE);
        }

        float d = getResources().getDisplayMetrics().density;
        binding.rvWishlist.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                ProductBentoCard card = new ProductBentoCard(parent.getContext());
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                int m = Math.round(5 * d);
                lp.setMargins(m, m, m, m);
                card.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
                Medicine med = list.get(pos);
                ProductBentoCard card = (ProductBentoCard) holder.itemView;
                card.bind(med,
                        v -> {
                            Intent i = new Intent(requireContext(), MedicineDetailsActivity.class);
                            i.putExtra(MedicineDetailsActivity.EXTRA_MEDICINE_ID, med.getId());
                            startActivity(i);
                        },
                        v -> {
                            Medicine.VendorOffer offer = med.getBestOffer();
                            String phId = offer != null ? offer.getPharmacyId() : "p1";
                            String pack = !med.getPacks().isEmpty() ? med.getPacks().get(0).getLabel() : "Standard Pack";
                            repo.addToCart(med, phId, pack, med.getBestPrice(), 1);
                            Toast.makeText(requireContext(), "Added " + med.getName() + " to cart", Toast.LENGTH_SHORT).show();
                        });
            }

            @Override
            public int getItemCount() {
                return list.size();
            }
        });
    }
}
