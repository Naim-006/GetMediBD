package com.getmedbd.portals.customer.medicines;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityMedicineDetailsBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.portals.customer.cart.CartBottomSheetDialogFragment;
import com.getmedbd.portals.customer.pharmacies.VendorStorefrontActivity;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.ProductBentoCard;
import com.getmedbd.ui.components.VendorCompareRow;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Complete Medicine Details Screen with native 3D multi-angle presentation,
 * brand/generic/strength/manufacturer details, multi-pharmacy price comparison,
 * similar/alternative medicines, and Add to Cart / Buy Now actions.
 */
public class MedicineDetailsActivity extends BaseActivity {

    public static final String EXTRA_MEDICINE_ID = "extra_medicine_id";

    private ActivityMedicineDetailsBinding binding;
    private Medicine medicine;
    private int selectedPackIdx = 0;
    private int selectedOfferIdx = 0;
    private String selectedPreset = "front";
    private int quantity = 1;
    private int activeSection = 0; // 0=Overview, 1=Compare Pharmacies, 2=Clinical Info
    private boolean safetyExpanded = true;

    private static final List<String[]> CAMERA_PRESETS = Arrays.asList(
            new String[]{"front", "Front"},
            new String[]{"threeQuarter", "3/4"},
            new String[]{"top", "Top"},
            new String[]{"detail", "Pack"}
    );

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected boolean allowGuestAccess() {
        return true;
    }

    @Override
    protected boolean forceLightSystemBarIcons() { return false; }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityMedicineDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        String medId = getIntent().getStringExtra(EXTRA_MEDICINE_ID);
        medicine = repo.getMedicineById(medId);
        if (medicine == null && !repo.getMedicines().isEmpty()) {
            medicine = repo.getMedicines().get(0);
        }
        if (medicine == null) {
            finish();
            return;
        }

        repo.recordRecentlyViewed(medicine.getId());

        GlassMotionHelper.applyTopStatusInsets(binding.detailsTopBar, 6);
        GlassMotionHelper.applyBottomNavInsets(binding.detailsBottomBar, 10);
        GlassMotionHelper.setupBlur(binding.detailsBottomBar, binding.detailsBlurTarget, this, 22f);

        GlassMotionHelper.attachSpringPress(binding.btnDetailsBack);
        GlassMotionHelper.attachSpringPress(binding.btnDetailsFavorite);
        GlassMotionHelper.attachSpringPress(binding.btnDetailsAddToCart);
        GlassMotionHelper.attachSpringPress(binding.btnDetailsBuyNow);

        binding.btnDetailsBack.setOnClickListener(v -> finish());
        bindDetails();
        renderAnglePresets();
        renderSectionTabs();
        renderPackSelector();
        renderVendorCompareList();
        renderSimilarAlternatives();
        updateFavoriteIcon(false);
        updatePriceSummary();

        binding.btnJumpToCompare.setOnClickListener(v -> selectSection(1));

        binding.btnDetailsFavorite.setOnClickListener(v -> {
            repo.toggleWishlist(medicine.getId());
            updateFavoriteIcon(true);
        });

        binding.btnToggleSafety.setOnClickListener(v -> {
            safetyExpanded = !safetyExpanded;
            binding.detailsSafetyContent.setVisibility(safetyExpanded ? View.VISIBLE : View.GONE);
            binding.ivSafetyChevron.animate().rotation(safetyExpanded ? 180f : 0f).setDuration(200L).start();
        });

        binding.detailsQtyStepper.setQuantity(quantity);
        binding.detailsQtyStepper.setOnQuantityChangeListener(q -> {
            quantity = q;
            updatePriceSummary();
        });

        binding.btnDetailsAddToCart.setOnClickListener(v -> {
            addSelectionToCart();
            Toast.makeText(this, "Added " + medicine.getName() + " to cart", Toast.LENGTH_SHORT).show();
        });

        binding.btnDetailsBuyNow.setOnClickListener(v -> {
            addSelectionToCart();
            new CartBottomSheetDialogFragment().show(getSupportFragmentManager(), "cart_sheet");
        });
    }

    private void bindDetails() {
        binding.details3DStage.setProduct(
                medicine.getId(), medicine.getModelType(), medicine.getName(),
                medicine.getStrength(), medicine.getBrand(), medicine.getLabelTheme()
        );
        binding.tvDetailsRxBadge.setText(medicine.isRxRequired() ? "Rx Required" : "OTC Verified");
        binding.badgeDetailsColdChain.setVisibility(medicine.isColdChain() ? View.VISIBLE : View.GONE);
        binding.tvDetailsTitle.setText(medicine.getName());
        binding.tvDetailsGenericLine.setText(medicine.getGenericName() + " · " + medicine.getStrength() + " · " + medicine.getBrand());
        binding.tvDetailsStrengthForm.setText("Strength & Dosage Form: " + medicine.getStrength() + " · " + medicine.getDosageForm());
        binding.tvDetailsManufacturer.setText("Manufacturer: " + medicine.getBrand());
        binding.tvDetailsDescription.setText(medicine.getDescription());
        binding.tvDetailsSafetyNote.setText(medicine.getUsageSafetyNote());
        binding.tvDetailsBatchExpiry.setText(String.format(Locale.US, "Batch %s · Expiry %s · Demo Stock: %d",
                medicine.getBatchNo(), medicine.getExpiry(), medicine.getStock()));
    }

    private void renderAnglePresets() {
        binding.detailsAnglePresets.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int inactiveInk = ContextCompat.getColor(this, R.color.gm_text_primary);

        for (String[] preset : CAMERA_PRESETS) {
            final String id = preset[0];
            final String label = preset[1];
            boolean active = id.equals(selectedPreset);

            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(50 * d), Math.round(48 * d));
            lp.bottomMargin = Math.round(8 * d);
            tile.setLayoutParams(lp);

            ImageView icon = new ImageView(this);
            icon.setImageResource(R.drawable.ic_gm_layers);
            int tint = active ? ContextCompat.getColor(this, R.color.gm_pill_primary_text) : inactiveInk;
            icon.setColorFilter(tint);
            icon.setLayoutParams(new LinearLayout.LayoutParams(Math.round(14 * d), Math.round(14 * d)));

            TextView tv = new TextView(this);
            tv.setText(label);
            tv.setTextSize(9f);
            tv.setTextColor(tint);

            tile.addView(icon);
            tile.addView(tv);
            GlassMotionHelper.attachSpringPress(tile);
            tile.setOnClickListener(v -> {
                selectedPreset = id;
                binding.details3DStage.setCameraPreset(id);
                renderAnglePresets();
            });
            binding.detailsAnglePresets.addView(tile);
        }
    }

    private void renderPackSelector() {
        binding.detailsPackSelector.removeAllViews();
        List<Medicine.PackOption> packs = medicine.getPacks();
        if (packs == null || packs.isEmpty()) return;

        float d = getResources().getDisplayMetrics().density;
        int activeText = ContextCompat.getColor(this, R.color.gm_pill_primary_text);
        int inactiveText = ContextCompat.getColor(this, R.color.gm_text_primary);

        for (int i = 0; i < packs.size(); i++) {
            final int idx = i;
            boolean active = i == selectedPackIdx;
            TextView pill = new TextView(this);
            pill.setText(packs.get(i).getLabel());
            pill.setTextSize(12f);
            pill.setTextColor(active ? activeText : inactiveText);
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_glass_subtle);
            pill.setPadding(Math.round(16 * d), Math.round(9 * d), Math.round(16 * d), Math.round(9 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            GlassMotionHelper.attachSpringPress(pill);
            pill.setOnClickListener(v -> {
                selectedPackIdx = idx;
                renderPackSelector();
                renderVendorCompareList();
                updatePriceSummary();
            });
            binding.detailsPackSelector.addView(pill);
        }
    }

    private void renderVendorCompareList() {
        binding.detailsVendorCompareList.removeAllViews();
        List<Medicine.VendorOffer> offers = medicine.getOffers();
        if (offers == null || offers.isEmpty()) return;

        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        double mult = getSelectedPackMultiplier();
        float d = getResources().getDisplayMetrics().density;

        for (int i = 0; i < offers.size(); i++) {
            final int idx = i;
            Medicine.VendorOffer offer = offers.get(i);
            Pharmacy ph = repo.getPharmacyById(offer.getPharmacyId());
            if (ph == null) continue;

            VendorCompareRow row = new VendorCompareRow(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(8 * d);
            row.setLayoutParams(lp);
            row.bind(ph.getName(), ph.getBranch() + " · " + offer.getStockNote(), offer.getEta(),
                    Math.round(offer.getPrice() * mult), idx == selectedOfferIdx, v -> {
                        selectedOfferIdx = idx;
                        renderVendorCompareList();
                        updatePriceSummary();
                    });
            binding.detailsVendorCompareList.addView(row);
        }

        Pharmacy activePh = getSelectedPharmacy();
        if (activePh != null) {
            binding.btnVisitStorefront.setText("Visit " + activePh.getName() + " →");
            binding.btnVisitStorefront.setOnClickListener(v -> {
                Intent i = new Intent(this, VendorStorefrontActivity.class);
                i.putExtra(VendorStorefrontActivity.EXTRA_PHARMACY_ID, activePh.getId());
                startActivity(i);
            });
        }
    }

    private void renderSimilarAlternatives() {
        List<Medicine> alts = new ArrayList<>();
        for (Medicine m : DemoEcosystemRepository.getInstance().getMedicines()) {
            if (!m.getId().equals(medicine.getId())) alts.add(m);
        }
        float d = getResources().getDisplayMetrics().density;
        binding.rvSimilarMedicines.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        binding.rvSimilarMedicines.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                ProductBentoCard card = new ProductBentoCard(parent.getContext());
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(Math.round(162 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.setMarginEnd(Math.round(10 * d));
                card.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                Medicine alt = alts.get(position);
                ProductBentoCard card = (ProductBentoCard) holder.itemView;
                card.bind(alt,
                        v -> {
                            Intent i = new Intent(MedicineDetailsActivity.this, MedicineDetailsActivity.class);
                            i.putExtra(EXTRA_MEDICINE_ID, alt.getId());
                            startActivity(i);
                        },
                        v -> {
                            Medicine.VendorOffer best = alt.getBestOffer();
                            String phId = best != null ? best.getPharmacyId() : "p1";
                            double p = best != null ? best.getPrice() : alt.getBestPrice();
                            String pk = !alt.getPacks().isEmpty() ? alt.getPacks().get(0).getLabel() : "Standard Pack";
                            DemoEcosystemRepository.getInstance().addToCart(alt, phId, pk, p, 1);
                            Toast.makeText(MedicineDetailsActivity.this, "Added " + alt.getName() + " to cart", Toast.LENGTH_SHORT).show();
                        });
            }

            @Override
            public int getItemCount() { return Math.min(alts.size(), 4); }
        });
    }

    private void updatePriceSummary() {
        double unitPrice = getSelectedUnitPrice();
        Pharmacy ph = getSelectedPharmacy();
        binding.tvDetailsVendorSubtotal.setText("Subtotal · " + (ph != null ? ph.getName() : "Verified Pharmacy"));
        binding.tvDetailsTotalPrice.setText(CurrencyUtils.formatBdt(unitPrice * quantity));
        if (binding.tvQuickVendorSummary != null && ph != null) {
            binding.tvQuickVendorSummary.setText(ph.getName() + " · " + ph.getEta() + " (" + CurrencyUtils.formatBdt(unitPrice) + ")");
        }
        if (ph != null) binding.btnVisitStorefront.setText("Visit " + ph.getName() + " →");
    }

    private void selectSection(int idx) {
        activeSection = idx;
        renderSectionTabs();
        binding.detailsOverviewSection.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        binding.detailsCompareSection.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        binding.detailsClinicalSection.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
    }

    private void renderSectionTabs() {
        binding.detailsSectionTabsRow.removeAllViews();
        int offerCount = medicine.getOffers() != null ? medicine.getOffers().size() : 1;
        String[] labels = {"Overview", "Compare (" + offerCount + ")", "Clinical Info"};
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean active = i == activeSection;
            TextView pill = new TextView(this);
            pill.setText(labels[i]);
            pill.setTextSize(12f);
            pill.setTextColor(ContextCompat.getColor(this, active ? R.color.gm_pill_primary_text : R.color.gm_text_secondary));
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(15 * d), Math.round(8 * d), Math.round(15 * d), Math.round(8 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            GlassMotionHelper.attachSpringPress(pill);
            pill.setOnClickListener(v -> selectSection(idx));
            binding.detailsSectionTabsRow.addView(pill);
        }
    }

    private void updateFavoriteIcon(boolean animate) {
        boolean fav = DemoEcosystemRepository.getInstance().isWishlisted(medicine.getId());
        binding.btnDetailsFavorite.setImageResource(fav ? R.drawable.ic_gm_heart_filled : R.drawable.ic_gm_heart);
        if (animate) GlassMotionHelper.popScale(binding.btnDetailsFavorite);
    }

    private double getSelectedPackMultiplier() {
        if (medicine.getPacks() == null || medicine.getPacks().isEmpty()) return 1.0;
        return medicine.getPacks().get(Math.min(selectedPackIdx, medicine.getPacks().size() - 1)).getMultiplier();
    }

    private String getSelectedPackLabel() {
        if (medicine.getPacks() == null || medicine.getPacks().isEmpty()) return "Standard Pack";
        return medicine.getPacks().get(Math.min(selectedPackIdx, medicine.getPacks().size() - 1)).getLabel();
    }

    private Medicine.VendorOffer getSelectedOffer() {
        if (medicine.getOffers() == null || medicine.getOffers().isEmpty()) return null;
        return medicine.getOffers().get(Math.min(selectedOfferIdx, medicine.getOffers().size() - 1));
    }

    private Pharmacy getSelectedPharmacy() {
        Medicine.VendorOffer offer = getSelectedOffer();
        return offer != null ? DemoEcosystemRepository.getInstance().getPharmacyById(offer.getPharmacyId()) : null;
    }

    private double getSelectedUnitPrice() {
        Medicine.VendorOffer offer = getSelectedOffer();
        double base = offer != null ? offer.getPrice() : medicine.getBestPrice();
        return Math.round(base * getSelectedPackMultiplier());
    }

    private void addSelectionToCart() {
        Medicine.VendorOffer offer = getSelectedOffer();
        String phId = offer != null ? offer.getPharmacyId() : "p1";
        DemoEcosystemRepository.getInstance().addToCart(medicine, phId, getSelectedPackLabel(), getSelectedUnitPrice(), quantity);
    }
}
