package com.getmedbd.portals.customer.home;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.FragmentHomeBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.portals.customer.addresses.AddressActivity;
import com.getmedbd.portals.customer.medicines.MedicineDetailsActivity;
import com.getmedbd.portals.customer.pharmacies.PharmaciesFragment;
import com.getmedbd.portals.customer.pharmacies.VendorStorefrontActivity;
import com.getmedbd.ui.components.FloatingGlassBottomNav;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.Product3DSnapshotCache;
import com.getmedbd.ui.components.ProductBentoCard;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Customer Home Dashboard featuring Location/Address selector, Promotional Campaigns,
 * Category discovery, Asymmetric Bento 3D product grid, Quick Rx Banner, and Verified Pharmacies.
 */
public class HomeFragment extends Fragment implements DemoEcosystemRepository.EcosystemListener {

    private FragmentHomeBinding binding;
    private String selectedCategory = "All Medicines";
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.homeTopHeader, 6);

        GlassMotionHelper.attachSpringPress(binding.tvHeaderAvatar);
        GlassMotionHelper.attachSpringPress(binding.btnLocationPill);
        GlassMotionHelper.attachSpringPress(binding.btnHeaderNotifications);
        GlassMotionHelper.attachSpringPress(binding.homeSearchBarTrigger);
        GlassMotionHelper.attachSpringPress(binding.homeRxBanner);
        GlassMotionHelper.attachSpringPress(binding.btnDismissRxBanner);

        binding.tvHeaderAvatar.setOnClickListener(v -> openMainTab(FloatingGlassBottomNav.Tab.PROFILE));
        binding.btnHeaderNotifications.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), NotificationsActivity.class))
        );
        binding.homeSearchBarTrigger.setOnClickListener(v -> openMainTab(FloatingGlassBottomNav.Tab.EXPLORE));
        binding.homeRxBanner.setOnClickListener(v -> openMainTab(FloatingGlassBottomNav.Tab.RX));
        binding.btnDismissRxBanner.setOnClickListener(v -> {
            binding.homeRxBanner.setVisibility(View.GONE);
            requireContext().getSharedPreferences("gm_prefs", android.content.Context.MODE_PRIVATE)
                    .edit().putBoolean("hide_home_rx_banner", true).apply();
        });
        binding.btnHomeSeeAllMedicines.setOnClickListener(v -> openMainTab(FloatingGlassBottomNav.Tab.EXPLORE));
        binding.btnViewAllPharmacies.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openDestinationFragment(new PharmaciesFragment());
            }
        });
        binding.btnLocationPill.setOnClickListener(v -> showLocationPickerSheet());

        setupCampaignsCarousel();
        renderCategoryPills();
        renderBentoProducts(false);
        setupPharmaciesCarousel();
        onEcosystemUpdated();
        GlassMotionHelper.staggerChildren(binding.homeContentRoot);
    }

    @Override
    public void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        onEcosystemUpdated();
    }

    @Override
    public void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        if (binding == null) return;
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        boolean guest = repo.isGuestMode();
        binding.tvHeaderAvatar.setText(guest ? "GS" : repo.getCurrentCustomer().getInitials());

        // Guest mode: don't show location selector (no delivery address context).
        binding.btnLocationPill.setVisibility(guest ? View.GONE : View.VISIBLE);
        binding.homeHeaderSpacer.setVisibility(guest ? View.VISIBLE : View.GONE);
        binding.tvSelectedLocation.setText(repo.getSelectedArea());
        binding.tvHomeGuestTag.setText(getString(R.string.deliver_to));

        boolean hideRxBanner = requireContext().getSharedPreferences("gm_prefs", android.content.Context.MODE_PRIVATE)
                .getBoolean("hide_home_rx_banner", false);
        binding.homeRxBanner.setVisibility(hideRxBanner ? View.GONE : View.VISIBLE);

        setupPharmaciesCarousel();
        populateBentoCards();
    }

    private void openMainTab(@NonNull FloatingGlassBottomNav.Tab tab) {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openTab(tab);
        }
    }

    private void setupCampaignsCarousel() {
        List<DemoModels.CampaignItem> list = DemoEcosystemRepository.getInstance().getCampaigns();
        binding.rvHomeCampaigns.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvHomeCampaigns.setAdapter(new RecyclerView.Adapter<CampaignVH>() {
            @NonNull
            @Override
            public CampaignVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                return new CampaignVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_campaign_card, parent, false));
            }

            @Override
            public void onBindViewHolder(@NonNull CampaignVH h, int pos) {
                DemoModels.CampaignItem c = list.get(pos);
                h.tag.setText(c.tag);
                h.title.setText(c.title);
                h.sub.setText(c.subtitle);
                GlassMotionHelper.attachSpringPress(h.itemView);
                h.itemView.setOnClickListener(v -> {
                    selectedCategory = c.category;
                    renderCategoryPills();
                    renderBentoProducts(true);
                });
            }

            @Override
            public int getItemCount() { return list.size(); }
        });
    }

    private void renderCategoryPills() {
        binding.categoryPillsRow.removeAllViews();
        List<String> cats = DemoEcosystemRepository.getInstance().getCategories();
        float d = getResources().getDisplayMetrics().density;
        int activeText = ContextCompat.getColor(requireContext(), R.color.gm_pill_primary_text);
        int inactiveText = ContextCompat.getColor(requireContext(), R.color.gm_text_secondary);

        for (String cat : cats) {
            boolean active = cat.equals(selectedCategory);
            TextView pill = new TextView(requireContext());
            pill.setText(cat);
            pill.setTextSize(12f);
            pill.setTextColor(active ? activeText : inactiveText);
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(16 * d), Math.round(9 * d), Math.round(16 * d), Math.round(9 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            GlassMotionHelper.attachSpringPress(pill);
            pill.setOnClickListener(v -> {
                if (!cat.equals(selectedCategory)) {
                    selectedCategory = cat;
                    renderCategoryPills();
                    renderBentoProducts(true);
                }
            });
            binding.categoryPillsRow.addView(pill);
        }
    }

    private void renderBentoProducts(boolean withSkeleton) {
        if (withSkeleton) {
            binding.homeSkeletonLoader.setVisibility(View.VISIBLE);
            binding.homeSkeletonLoader.startPulse();
            binding.rvHomeMedicines.setVisibility(View.GONE);
            uiHandler.postDelayed(() -> {
                if (binding == null) return;
                binding.homeSkeletonLoader.stopPulse();
                binding.homeSkeletonLoader.setVisibility(View.GONE);
                binding.rvHomeMedicines.setVisibility(View.VISIBLE);
                populateBentoCards();
            }, 180L);
        } else {
            populateBentoCards();
        }
    }

    private void populateBentoCards() {
        List<Medicine> all = DemoEcosystemRepository.getInstance().getMedicines();
        List<Medicine> filtered = new ArrayList<>();
        if ("All Medicines".equals(selectedCategory)) {
            filtered.addAll(all);
        } else {
            for (Medicine m : all) {
                if (selectedCategory.equalsIgnoreCase(m.getCategory())) filtered.add(m);
            }
            if (filtered.isEmpty()) filtered.addAll(all);
        }

        final List<Medicine> displayList = filtered.size() > 6 ? filtered.subList(0, 6) : filtered;
        if (binding.rvHomeMedicines.getLayoutManager() == null) {
            binding.rvHomeMedicines.setLayoutManager(new GridLayoutManager(requireContext(), 2));
            final int gap = Math.round(10 * getResources().getDisplayMetrics().density);
            binding.rvHomeMedicines.addItemDecoration(new RecyclerView.ItemDecoration() {
                @Override
                public void getItemOffsets(@NonNull android.graphics.Rect outRect, @NonNull View view,
                                           @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                    int pos = parent.getChildAdapterPosition(view);
                    int col = pos % 2;
                    outRect.left = col == 0 ? 0 : gap / 2;
                    outRect.right = col == 0 ? gap / 2 : 0;
                    outRect.bottom = gap;
                }
            });
        }

        binding.rvHomeMedicines.setAdapter(new RecyclerView.Adapter<MedicineGridVH>() {
            @NonNull
            @Override
            public MedicineGridVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                ProductBentoCard card = new ProductBentoCard(parent.getContext());
                card.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                return new MedicineGridVH(card);
            }

            @Override
            public void onBindViewHolder(@NonNull MedicineGridVH holder, int position) {
                Medicine med = displayList.get(position);
                holder.card.bind(med, v -> openMedicineDetails(med), v -> quickAdd(med));
            }

            @Override
            public int getItemCount() {
                return displayList.size();
            }
        });
    }

    private void setupPharmaciesCarousel() {
        List<Pharmacy> list = DemoEcosystemRepository.getInstance().getPharmacies();
        binding.rvVerifiedPharmacies.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        );
        binding.rvVerifiedPharmacies.setAdapter(new RecyclerView.Adapter<PharmacyVH>() {
            @NonNull
            @Override
            public PharmacyVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                return new PharmacyVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pharmacy_carousel, parent, false));
            }

            @Override
            public void onBindViewHolder(@NonNull PharmacyVH h, int pos) {
                Pharmacy p = list.get(pos);
                h.tvEta.setText(p.getEta());
                h.tvRating.setText(String.format(Locale.US, "%.1f", p.getRating()));
                h.tvName.setText(p.getName());
                h.tvBranchDist.setText(p.getBranch() + " · " + p.getDistance());
                h.tvDgda.setText("Verified Pharmacy");
                GlassMotionHelper.attachSpringPress(h.itemView);
                h.itemView.setOnClickListener(v -> {
                    Intent i = new Intent(requireContext(), VendorStorefrontActivity.class);
                    i.putExtra(VendorStorefrontActivity.EXTRA_PHARMACY_ID, p.getId());
                    startActivity(i);
                });
            }

            @Override
            public int getItemCount() { return list.size(); }
        });
    }

    private void openMedicineDetails(@NonNull Medicine med) {
        Intent intent = new Intent(requireContext(), MedicineDetailsActivity.class);
        intent.putExtra(MedicineDetailsActivity.EXTRA_MEDICINE_ID, med.getId());
        startActivity(intent);
    }

    private void quickAdd(@NonNull Medicine med) {
        Medicine.VendorOffer best = med.getBestOffer();
        String phId = best != null ? best.getPharmacyId() : "p1";
        double price = best != null ? best.getPrice() : med.getBestPrice();
        String pack = (med.getPacks() != null && !med.getPacks().isEmpty())
                ? med.getPacks().get(0).getLabel() : "Standard Pack";
        DemoEcosystemRepository.getInstance().addToCart(med, phId, pack, price, 1);
        Toast.makeText(requireContext(), "Added " + med.getName() + " to cart", Toast.LENGTH_SHORT).show();
    }

    private void showLocationPickerSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ThemeOverlay_GetMediBD_GlassBottomSheet);
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_location_picker, null);
        LinearLayout list = sheet.findViewById(R.id.locationZonesList);
        TextView btnManage = sheet.findViewById(R.id.btnManageAddressesFromSheet);
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        float d = getResources().getDisplayMetrics().density;

        for (String zone : repo.getDhakaZones()) {
            boolean selected = zone.equals(repo.getSelectedArea());
            TextView row = new TextView(requireContext());
            row.setText(zone + (selected ? "   ✓" : ""));
            row.setTextSize(14f);
            row.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));
            row.setBackgroundResource(selected ? R.drawable.bg_glass_card_selected : R.drawable.bg_glass_subtle);
            row.setPadding(Math.round(16 * d), Math.round(14 * d), Math.round(16 * d), Math.round(14 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.bottomMargin = Math.round(10 * d);
            row.setLayoutParams(lp);
            GlassMotionHelper.attachSpringPress(row);
            row.setOnClickListener(v -> {
                repo.setSelectedArea(zone);
                dialog.dismiss();
            });
            list.addView(row);
        }

        btnManage.setOnClickListener(v -> {
            dialog.dismiss();
            startActivity(new Intent(requireContext(), AddressActivity.class));
        });

        dialog.setContentView(sheet);
        dialog.show();
    }

    @Override
    public void onDestroyView() {
        uiHandler.removeCallbacksAndMessages(null);
        binding = null;
        super.onDestroyView();
    }

    static class MedicineGridVH extends RecyclerView.ViewHolder {
        final ProductBentoCard card;
        MedicineGridVH(@NonNull ProductBentoCard card) {
            super(card);
            this.card = card;
        }
    }

    static class CampaignVH extends RecyclerView.ViewHolder {
        final TextView tag, title, sub;
        CampaignVH(@NonNull View v) {
            super(v);
            tag = v.findViewById(R.id.tvCampaignTag);
            title = v.findViewById(R.id.tvCampaignTitle);
            sub = v.findViewById(R.id.tvCampaignSub);
        }
    }

    static class PharmacyVH extends RecyclerView.ViewHolder {
        final TextView tvEta, tvRating, tvName, tvBranchDist, tvDgda;
        PharmacyVH(@NonNull View v) {
            super(v);
            tvEta = v.findViewById(R.id.tvPharmacyEta);
            tvRating = v.findViewById(R.id.tvPharmacyRating);
            tvName = v.findViewById(R.id.tvPharmacyName);
            tvBranchDist = v.findViewById(R.id.tvPharmacyBranchDist);
            tvDgda = v.findViewById(R.id.tvPharmacyDgda);
        }
    }
}
