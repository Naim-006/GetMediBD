package com.getmedbd.portals.customer.medicines;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.contracts.CartContract;
import com.getmedbd.core.contracts.CatalogContract;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.databinding.FragmentMedicinesBinding;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.remote.repository.RepositoryProvider;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.getmedbd.ui.components.ProductBentoCard;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Customer medicine discovery. Reads the live catalog and writes to the server-backed cart.
 */
public class MedicinesFragment extends Fragment {

    private static final String PREFS = "gm_prefs";
    private static final String PREF_RECENT = "recent_searches";
    private static final int MAX_RECENT = 6;

    private FragmentMedicinesBinding binding;
    private String selectedCategory = "All Medicines";
    private String searchQuery = "";
    private int sortMode = 0; // 0=popular, 1=low-high, 2=high-low
    private boolean inStockOnly = false;
    private boolean otcOnly = false;
    private boolean coldChainOnly = false;

    private final List<Medicine> source = new ArrayList<>();
    private final List<String> categories = new ArrayList<>();
    private final Handler debounceHandler = new Handler(Looper.getMainLooper());
    private Runnable pendingSearch;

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
                scheduleSearch();
            }
        });

        categories.add("All Medicines");
        renderCategoryPills();
        renderRecentSearches();
        loadCategories();
        loadMedicines();
    }

    private void scheduleSearch() {
        if (pendingSearch != null) debounceHandler.removeCallbacks(pendingSearch);
        pendingSearch = () -> {
            if (binding != null) loadMedicines();
        };
        debounceHandler.postDelayed(pendingSearch, 350L);
    }

    private void loadCategories() {
        RepositoryProvider.catalog(requireContext()).fetchCategories(new CatalogContract.Callback<List<String>>() {
            @Override
            public void onSuccess(@NonNull List<String> data) {
                if (binding == null) return;
                categories.clear();
                categories.addAll(data);
                renderCategoryPills();
            }

            @Override
            public void onError(@NonNull String message) {
                // Keep the single "All Medicines" tab. Medicines still load.
            }
        });
    }

    private void loadMedicines() {
        if (binding == null) return;
        binding.tvExploreResultsMeta.setText(getString(R.string.medicines_loading));
        binding.exploreEmptyState.setVisibility(View.GONE);
        binding.rvExploreMedicines.setVisibility(View.VISIBLE);

        CatalogContract catalog = RepositoryProvider.catalog(requireContext());
        CatalogContract.Callback<List<Medicine>> callback = new CatalogContract.Callback<List<Medicine>>() {
            @Override
            public void onSuccess(@NonNull List<Medicine> data) {
                if (binding == null) return;
                source.clear();
                source.addAll(data);
                renderResults();
            }

            @Override
            public void onError(@NonNull String message) {
                if (binding == null) return;
                showLoadError(message);
            }
        };

        if (searchQuery.isEmpty()) {
            catalog.fetchMedicines(selectedCategory, callback);
        } else {
            catalog.searchMedicines(searchQuery, callback);
        }
    }

    private void showLoadError(@NonNull String message) {
        source.clear();
        binding.rvExploreMedicines.setVisibility(View.GONE);
        binding.tvExploreResultsMeta.setText(getString(R.string.medicines_load_failed));
        binding.exploreEmptyState.setVisibility(View.VISIBLE);
        binding.exploreEmptyState.bind(
                R.drawable.ic_gm_search,
                getString(R.string.medicines_load_failed),
                message,
                getString(R.string.retry),
                v -> loadMedicines()
        );
    }

    private void renderRecentSearches() {
        binding.exploreRecentRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        for (String term : readRecentSearches()) {
            TextView chip = new TextView(requireContext());
            chip.setText(term);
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

    private List<String> readRecentSearches() {
        String raw = requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(PREF_RECENT, "");
        List<String> out = new ArrayList<>();
        if (raw == null || raw.isEmpty()) return out;
        for (String term : raw.split("\n")) {
            if (!term.trim().isEmpty()) out.add(term.trim());
        }
        return out;
    }

    private void saveRecentSearch(@NonNull String query) {
        String clean = query.trim();
        if (clean.isEmpty()) return;
        List<String> recent = readRecentSearches();
        recent.remove(clean);
        recent.add(0, clean);
        while (recent.size() > MAX_RECENT) recent.remove(recent.size() - 1);
        requireContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(PREF_RECENT, android.text.TextUtils.join("\n", recent)).apply();
    }

    private void renderCategoryPills() {
        if (binding == null) return;
        binding.exploreCategoriesRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int activeText = ContextCompat.getColor(requireContext(), R.color.gm_pill_primary_text);
        int inactiveText = ContextCompat.getColor(requireContext(), R.color.gm_text_secondary);

        for (String cat : categories) {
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
                if (searchQuery.isEmpty()) loadMedicines();
                else renderResults();
            });
            binding.exploreCategoriesRow.addView(pill);
        }
    }

    private void renderResults() {
        if (binding == null) return;
        List<Medicine> out = new ArrayList<>();
        for (Medicine m : source) {
            if (!"All Medicines".equals(selectedCategory) && !selectedCategory.equalsIgnoreCase(m.getCategory())) continue;
            if (inStockOnly && m.getStock() <= 0) continue;
            if (otcOnly && m.isRxRequired()) continue;
            if (coldChainOnly && !m.isColdChain()) continue;
            out.add(m);
        }

        if (sortMode == 1) {
            Collections.sort(out, (a, b) -> Double.compare(a.getBestPrice(), b.getBestPrice()));
        } else if (sortMode == 2) {
            Collections.sort(out, (a, b) -> Double.compare(b.getBestPrice(), a.getBestPrice()));
        }

        binding.tvExploreResultsMeta.setText(
                getResources().getQuantityString(R.plurals.medicines_found, out.size(), out.size(), selectedCategory)
        );

        if (out.isEmpty()) {
            binding.rvExploreMedicines.setVisibility(View.GONE);
            binding.exploreEmptyState.setVisibility(View.VISIBLE);
            binding.exploreEmptyState.bind(
                    R.drawable.ic_gm_search,
                    getString(R.string.medicines_empty_title),
                    getString(R.string.medicines_empty_body),
                    getString(R.string.reset_filters),
                    v -> {
                        selectedCategory = "All Medicines";
                        inStockOnly = false;
                        otcOnly = false;
                        coldChainOnly = false;
                        binding.etExploreSearch.setText("");
                        loadMedicines();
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
                card.bind(med, v -> openDetails(med), v -> addToServerCart(med));
            }

            @Override
            public int getItemCount() { return out.size(); }
        });
    }

    private void openDetails(@NonNull Medicine med) {
        Intent i = new Intent(requireContext(), MedicineDetailsActivity.class);
        i.putExtra(MedicineDetailsActivity.EXTRA_MEDICINE_ID, med.getId());
        startActivity(i);
    }

    private void addToServerCart(@NonNull Medicine med) {
        CurrentSession session = AuthSessionManager.getInstance(requireContext()).getSession();
        if (session == null || session.isGuest()) {
            Toast.makeText(requireContext(), R.string.cart_sign_in_required, Toast.LENGTH_SHORT).show();
            NavigationCoordinator.routeToRoleLogin(requireActivity(), PortalRole.CUSTOMER, false);
            return;
        }

        Medicine.VendorOffer offer = med.getBestOffer();
        if (offer == null || offer.getPharmacyId().isEmpty()) {
            Toast.makeText(requireContext(), R.string.cart_choose_pharmacy, Toast.LENGTH_SHORT).show();
            openDetails(med);
            return;
        }

        String pack = (med.getPacks() != null && !med.getPacks().isEmpty())
                ? med.getPacks().get(0).getLabel() : "Standard";

        RepositoryProvider.cart(requireContext()).addItem(
                med.getId(), offer.getPharmacyId(), pack, offer.getPrice(), 1,
                new ServiceResult.Listener<CartContract.Snapshot>() {
                    @Override
                    public void onResult(@NonNull ServiceResult<CartContract.Snapshot> result) {
                        if (binding == null) return;
                        if (result.status == ServiceResult.Status.LOADING) return;
                        if (result.isSuccess()) {
                            Toast.makeText(requireContext(),
                                    getString(R.string.cart_added, med.getName()), Toast.LENGTH_SHORT).show();
                        } else if (result.status == ServiceResult.Status.AUTH_EXPIRED) {
                            Toast.makeText(requireContext(), result.errorMessage, Toast.LENGTH_SHORT).show();
                            NavigationCoordinator.routeToRoleLogin(requireActivity(), PortalRole.CUSTOMER, false);
                        } else {
                            Toast.makeText(requireContext(),
                                    result.errorMessage != null ? result.errorMessage : getString(R.string.cart_add_failed),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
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
        if (pendingSearch != null) debounceHandler.removeCallbacks(pendingSearch);
        binding = null;
        super.onDestroyView();
    }
}
