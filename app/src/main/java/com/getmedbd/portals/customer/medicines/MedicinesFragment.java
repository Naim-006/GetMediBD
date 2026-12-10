package com.getmedbd.portals.customer.medicines;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.databinding.FragmentMedicinesBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.ProductBentoCard;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Customer Medicine Discovery, Search, Category Listing, Filters, and Sorting Fragment.
 */
public class MedicinesFragment extends Fragment {

    private FragmentMedicinesBinding binding;
    private String selectedCategory = "All Medicines";
    private String searchQuery = "";
    private int sortMode = 0; // 0=popular, 1=low-high, 2=high-low
    private boolean inStockOnly = false;
    private boolean otcOnly = false;
    private boolean coldChainOnly = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMedicinesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.exploreRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnExploreFilterSort);

        binding.rvExploreMedicines.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.btnExploreFilterSort.setOnClickListener(v -> showFilterSortSheet());
        binding.btnExploreClearSearch.setOnClickListener(v -> binding.etExploreSearch.setText(""));

        binding.etExploreSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString().trim() : "";
                binding.btnExploreClearSearch.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                renderResults();
            }
        });

        binding.etExploreSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (!searchQuery.isEmpty()) {
                DemoEcosystemRepository.getInstance().addRecentSearch(searchQuery);
                renderRecentSearches();
            }
            return false;
        });

        renderRecentSearches();
        renderCategoryPills();
        renderResults();
    }

    private void renderRecentSearches() {
        binding.exploreRecentRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (String term : DemoEcosystemRepository.getInstance().getRecentSearches()) {
            TextView chip = new TextView(requireContext());
            chip.setText("↻ " + term);
            chip.setTextSize(11f);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));
            chip.setBackgroundResource(R.drawable.bg_glass_subtle);
            chip.setPadding(Math.round(12 * d), Math.round(6 * d), Math.round(12 * d), Math.round(6 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(Math.round(8 * d));
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> binding.etExploreSearch.setText(term));
            binding.exploreRecentRow.addView(chip);
        }
    }

    private void renderCategoryPills() {
        binding.exploreCategoriesRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int activeText = ContextCompat.getColor(requireContext(), R.color.gm_pill_primary_text);
        int inactiveText = ContextCompat.getColor(requireContext(), R.color.gm_text_secondary);

        for (String cat : DemoEcosystemRepository.getInstance().getCategories()) {
            boolean active = cat.equals(selectedCategory);
            TextView pill = new TextView(requireContext());
            pill.setText(cat);
            pill.setTextSize(12f);
            pill.setTextColor(active ? activeText : inactiveText);
            pill.setBackgroundResource(active ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
            pill.setPadding(Math.round(14 * d), Math.round(8 * d), Math.round(14 * d), Math.round(8 * d));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(Math.round(8 * d));
            pill.setLayoutParams(lp);
            pill.setOnClickListener(v -> {
                selectedCategory = cat;
                renderCategoryPills();
                renderResults();
            });
            binding.exploreCategoriesRow.addView(pill);
        }
    }

    private void renderResults() {
        List<Medicine> all = DemoEcosystemRepository.getInstance().getMedicines();
        List<Medicine> out = new ArrayList<>();
        String q = searchQuery.toLowerCase(Locale.US);

        for (Medicine m : all) {
            if (!"All Medicines".equals(selectedCategory) && !selectedCategory.equalsIgnoreCase(m.getCategory())) continue;
            if (inStockOnly && m.getStock() <= 0) continue;
            if (otcOnly && m.isRxRequired()) continue;
            if (coldChainOnly && !m.isColdChain()) continue;
            if (!q.isEmpty()) {
                boolean match = m.getName().toLowerCase(Locale.US).contains(q)
                        || m.getGenericName().toLowerCase(Locale.US).contains(q)
                        || m.getBrand().toLowerCase(Locale.US).contains(q)
                        || m.getCategory().toLowerCase(Locale.US).contains(q);
                if (!match) continue;
            }
            out.add(m);
        }

        if (sortMode == 1) {
            Collections.sort(out, (a, b) -> Double.compare(a.getBestPrice(), b.getBestPrice()));
        } else if (sortMode == 2) {
            Collections.sort(out, (a, b) -> Double.compare(b.getBestPrice(), a.getBestPrice()));
        }

        binding.tvExploreResultsMeta.setText(String.format(Locale.US, "%d verified medicines found in %s", out.size(), selectedCategory));

        if (out.isEmpty()) {
            binding.rvExploreMedicines.setVisibility(View.GONE);
            binding.exploreEmptyState.setVisibility(View.VISIBLE);
            binding.exploreEmptyState.bind(
                    R.drawable.ic_gm_search,
                    "No Medicines Matched",
                    "Try clearing filters or searching by generic name (e.g., Paracetamol, Omeprazole).",
                    "Reset Filters",
                    v -> {
                        selectedCategory = "All Medicines";
                        inStockOnly = false;
                        otcOnly = false;
                        coldChainOnly = false;
                        binding.etExploreSearch.setText("");
                        renderCategoryPills();
                        renderResults();
                    }
            );
            return;
        }

        binding.exploreEmptyState.setVisibility(View.GONE);
        binding.rvExploreMedicines.setVisibility(View.VISIBLE);
        float d = getResources().getDisplayMetrics().density;
        binding.rvExploreMedicines.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                ProductBentoCard card = new ProductBentoCard(parent.getContext());
                GridLayoutManager.LayoutParams lp = new GridLayoutManager.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                int m = Math.round(5 * d);
                lp.setMargins(m, m, m, m);
                card.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
                Medicine med = out.get(position);
                ProductBentoCard card = (ProductBentoCard) holder.itemView;
                card.bind(med,
                        v -> {
                            Intent i = new Intent(requireContext(), MedicineDetailsActivity.class);
                            i.putExtra(MedicineDetailsActivity.EXTRA_MEDICINE_ID, med.getId());
                            startActivity(i);
                        },
                        v -> {
                            Medicine.VendorOffer best = med.getBestOffer();
                            String phId = best != null ? best.getPharmacyId() : "p1";
                            double price = best != null ? best.getPrice() : med.getBestPrice();
                            String pack = !med.getPacks().isEmpty() ? med.getPacks().get(0).getLabel() : "Standard Pack";
                            DemoEcosystemRepository.getInstance().addToCart(med, phId, pack, price, 1);
                            Toast.makeText(requireContext(), "Added " + med.getName() + " to cart", Toast.LENGTH_SHORT).show();
                        });
            }

            @Override
            public int getItemCount() { return out.size(); }
        });
    }

    private void showFilterSortSheet() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext(), R.style.ThemeOverlay_GetMediBD_GlassBottomSheet);
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.sheet_filter_sort, null);
        RadioGroup rg = sheet.findViewById(R.id.rgExploreSort);
        CheckBox cbStock = sheet.findViewById(R.id.cbFilterInStockOnly);
        CheckBox cbOtc = sheet.findViewById(R.id.cbFilterOtcOnly);
        CheckBox cbCold = sheet.findViewById(R.id.cbFilterColdChainOnly);
        TextView btnApply = sheet.findViewById(R.id.btnApplyFilterSort);

        rg.check(sortMode == 1 ? R.id.rbSortPriceLow : (sortMode == 2 ? R.id.rbSortPriceHigh : R.id.rbSortPopular));
        cbStock.setChecked(inStockOnly);
        cbOtc.setChecked(otcOnly);
        cbCold.setChecked(coldChainOnly);

        btnApply.setOnClickListener(v -> {
            int checked = rg.getCheckedRadioButtonId();
            sortMode = checked == R.id.rbSortPriceLow ? 1 : (checked == R.id.rbSortPriceHigh ? 2 : 0);
            inStockOnly = cbStock.isChecked();
            otcOnly = cbOtc.isChecked();
            coldChainOnly = cbCold.isChecked();
            dialog.dismiss();
            renderResults();
        });

        dialog.setContentView(sheet);
        dialog.show();
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
