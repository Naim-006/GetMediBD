package com.getmedbd.portals.customer.pharmacies;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.databinding.ActivityVendorStorefrontBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.portals.customer.cart.CartBottomSheetDialogFragment;
import com.getmedbd.portals.customer.medicines.MedicineDetailsActivity;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.Product3DSnapshotCache;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Pharmacy Details & Storefront Activity with Catalog, Reviews, and Info & Delivery tabs.
 */
public class VendorStorefrontActivity extends BaseActivity {

    public static final String EXTRA_PHARMACY_ID = "extra_pharmacy_id";

    private ActivityVendorStorefrontBinding binding;
    private Pharmacy pharmacy;
    private int activeTab = 0; // 0=Catalog, 1=Reviews, 2=Info & Delivery
    private String searchQuery = "";

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected boolean allowGuestAccess() {
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityVendorStorefrontBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        pharmacy = repo.getPharmacyById(getIntent().getStringExtra(EXTRA_PHARMACY_ID));
        if (pharmacy == null) {
            finish();
            return;
        }

        GlassMotionHelper.applyTopStatusInsets(binding.storefrontRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnStorefrontBack);
        GlassMotionHelper.attachSpringPress(binding.btnStorefrontCart);

        binding.btnStorefrontBack.setOnClickListener(v -> finish());
        binding.btnStorefrontCart.setOnClickListener(v ->
                new CartBottomSheetDialogFragment().show(getSupportFragmentManager(), "cart_sheet")
        );

        binding.tvStoreDgda.setText(pharmacy.getDgdaLicense() + " · PCB " + pharmacy.getPharmacistReg());
        binding.tvStoreTitle.setText(pharmacy.getName() + " · " + pharmacy.getBranch());
        binding.tvStoreAddress.setText(pharmacy.getAddress());
        binding.tvStoreMeta.setText(String.format(Locale.US, "★ %.1f (%d) · ETA %s · Express %s · %s",
                pharmacy.getRating(), pharmacy.getReviewCount(), pharmacy.getEta(),
                CurrencyUtils.formatBdt(pharmacy.getDeliveryFee()),
                pharmacy.isColdChainCapable() ? "Cold-Chain Ready" : "Standard Dispatch"));

        binding.rvStoreContent.setLayoutManager(new LinearLayoutManager(this));
        binding.etStoreSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.US) : "";
                renderTabContent();
            }
        });

        renderTabs();
        renderTabContent();
    }

    private void renderTabs() {
        binding.storeTabsRow.removeAllViews();
        List<String> labels = Arrays.asList("Catalog", "Reviews", "Info & Delivery");
        float d = getResources().getDisplayMetrics().density;
        int activeText = ContextCompat.getColor(this, R.color.gm_pill_primary_text);
        int inactiveText = ContextCompat.getColor(this, R.color.gm_text_secondary);

        for (int i = 0; i < labels.size(); i++) {
            final int idx = i;
            boolean active = i == activeTab;
            TextView pill = new TextView(this);
            pill.setText(labels.get(i));
            pill.setTextSize(12f);
            pill.setTextColor(active ? activeText : inactiveText);
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(14 * d), Math.round(8 * d), Math.round(14 * d), Math.round(8 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                activeTab = idx;
                renderTabs();
                renderTabContent();
            });
            binding.storeTabsRow.addView(pill);
        }
    }

    private void renderTabContent() {
        if (activeTab == 2) {
            binding.etStoreSearch.setVisibility(View.GONE);
            binding.rvStoreContent.setVisibility(View.GONE);
            binding.storeInfoPanel.setVisibility(View.VISIBLE);
            binding.tvStoreInfoBody.setText(String.format(Locale.US,
                    "Store: %s (%s)\nAddress: %s\nOperating Hours: %s\nDGDA License: %s\nPharmacist Reg: %s\n\nDelivery Fee: %s\nEstimated Arrival: %s\nCold-Chain Packaging: %s",
                    pharmacy.getName(), pharmacy.getBranch(), pharmacy.getAddress(),
                    pharmacy.getOperatingHours(), pharmacy.getDgdaLicense(), pharmacy.getPharmacistReg(),
                    CurrencyUtils.formatBdt(pharmacy.getDeliveryFee()), pharmacy.getEta(),
                    pharmacy.isColdChainCapable() ? "Supported (2°C–8°C)" : "Standard ambient only"
            ));
            return;
        }

        binding.storeInfoPanel.setVisibility(View.GONE);
        binding.rvStoreContent.setVisibility(View.VISIBLE);
        float d = getResources().getDisplayMetrics().density;

        if (activeTab == 1) {
            binding.etStoreSearch.setVisibility(View.GONE);
            List<DemoModels.ReviewItem> revList = new ArrayList<>();
            for (DemoModels.ReviewItem r : DemoEcosystemRepository.getInstance().getReviews()) {
                if (pharmacy.getId().equals(r.targetId)) revList.add(r);
            }
            binding.rvStoreContent.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
                @NonNull
                @Override
                public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                    LinearLayout card = new LinearLayout(parent.getContext());
                    card.setOrientation(LinearLayout.VERTICAL);
                    card.setBackgroundResource(R.drawable.bg_glass_card);
                    int p = Math.round(14 * d);
                    card.setPadding(p, p, p, p);
                    RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.bottomMargin = Math.round(10 * d);
                    card.setLayoutParams(lp);
                    return new RecyclerView.ViewHolder(card) {};
                }

                @Override
                public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
                    DemoModels.ReviewItem r = revList.get(pos);
                    LinearLayout card = (LinearLayout) holder.itemView;
                    card.removeAllViews();

                    TextView head = new TextView(VendorStorefrontActivity.this);
                    head.setText(r.author + " · ★ " + r.rating + " · " + r.date);
                    head.setTextSize(12f);
                    head.setTextColor(ContextCompat.getColor(VendorStorefrontActivity.this, R.color.gm_soft_sage));

                    TextView body = new TextView(VendorStorefrontActivity.this);
                    body.setText(r.comment);
                    body.setTextSize(13f);
                    body.setTextColor(ContextCompat.getColor(VendorStorefrontActivity.this, R.color.gm_text_primary));
                    body.setPadding(0, Math.round(4 * d), 0, 0);

                    card.addView(head);
                    card.addView(body);
                    if (r.pharmacyReply != null && !r.pharmacyReply.isEmpty()) {
                        TextView reply = new TextView(VendorStorefrontActivity.this);
                        reply.setText("Pharmacy Reply: " + r.pharmacyReply);
                        reply.setTextSize(11f);
                        reply.setTextColor(ContextCompat.getColor(VendorStorefrontActivity.this, R.color.gm_text_secondary));
                        reply.setPadding(0, Math.round(6 * d), 0, 0);
                        card.addView(reply);
                    }
                }

                @Override
                public int getItemCount() { return revList.size(); }
            });
            return;
        }

        // Tab 0: Catalog
        binding.etStoreSearch.setVisibility(View.VISIBLE);
        List<Medicine> meds = new ArrayList<>();
        for (Medicine m : DemoEcosystemRepository.getInstance().getMedicines()) {
            if (m.getOfferForPharmacy(pharmacy.getId()) != null) {
                if (searchQuery.isEmpty() || m.getName().toLowerCase(Locale.US).contains(searchQuery)
                        || m.getGenericName().toLowerCase(Locale.US).contains(searchQuery)) {
                    meds.add(m);
                }
            }
        }

        binding.rvStoreContent.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout row = new LinearLayout(parent.getContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setBackgroundResource(R.drawable.bg_glass_card);
                int p = Math.round(12 * d);
                row.setPadding(p, p, p, p);
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = Math.round(10 * d);
                row.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(row) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
                Medicine m = meds.get(pos);
                Medicine.VendorOffer offer = m.getOfferForPharmacy(pharmacy.getId());
                double price = offer != null ? offer.getPrice() : m.getBestPrice();

                LinearLayout row = (LinearLayout) holder.itemView;
                row.removeAllViews();

                ImageView iv = new ImageView(VendorStorefrontActivity.this);
                iv.setImageBitmap(Product3DSnapshotCache.getRender(VendorStorefrontActivity.this,
                        m.getId(), m.getModelType(), m.getName(), m.getStrength(), m.getLabelTheme()));
                iv.setLayoutParams(new LinearLayout.LayoutParams(Math.round(52 * d), Math.round(52 * d)));

                LinearLayout info = new LinearLayout(VendorStorefrontActivity.this);
                info.setOrientation(LinearLayout.VERTICAL);
                LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                ilp.setMarginStart(Math.round(12 * d));
                ilp.setMarginEnd(Math.round(10 * d));
                info.setLayoutParams(ilp);

                TextView name = new TextView(VendorStorefrontActivity.this);
                name.setText(m.getName());
                name.setTextSize(17f);
                name.setTypeface(ResourcesCompat.getFont(VendorStorefrontActivity.this, R.font.cormorant_garamond_bold));
                name.setTextColor(ContextCompat.getColor(VendorStorefrontActivity.this, R.color.gm_text_primary));

                TextView sub = new TextView(VendorStorefrontActivity.this);
                sub.setText(m.getStrength() + " · " + CurrencyUtils.formatBdt(price));
                sub.setTextSize(12f);
                sub.setTextColor(ContextCompat.getColor(VendorStorefrontActivity.this, R.color.gm_text_secondary));

                info.addView(name);
                info.addView(sub);

                TextView add = new TextView(VendorStorefrontActivity.this);
                add.setText("+ Add");
                add.setTextSize(11f);
                add.setTypeface(ResourcesCompat.getFont(VendorStorefrontActivity.this, R.font.plus_jakarta_sans_bold));
                add.setTextColor(ContextCompat.getColor(VendorStorefrontActivity.this, R.color.gm_pill_primary_text));
                add.setBackgroundResource(R.drawable.bg_pill_primary);
                add.setPadding(Math.round(14 * d), Math.round(8 * d), Math.round(14 * d), Math.round(8 * d));
                GlassMotionHelper.attachSpringPress(add);
                add.setOnClickListener(v -> {
                    String pk = !m.getPacks().isEmpty() ? m.getPacks().get(0).getLabel() : "Standard Pack";
                    DemoEcosystemRepository.getInstance().addToCart(m, pharmacy.getId(), pk, price, 1);
                    Toast.makeText(VendorStorefrontActivity.this, "Added " + m.getName(), Toast.LENGTH_SHORT).show();
                });

                row.addView(iv);
                row.addView(info);
                row.addView(add);
                row.setOnClickListener(v -> {
                    Intent i = new Intent(VendorStorefrontActivity.this, MedicineDetailsActivity.class);
                    i.putExtra(MedicineDetailsActivity.EXTRA_MEDICINE_ID, m.getId());
                    startActivity(i);
                });
            }

            @Override
            public int getItemCount() { return meds.size(); }
        });
    }
}
