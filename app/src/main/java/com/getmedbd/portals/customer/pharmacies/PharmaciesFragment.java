package com.getmedbd.portals.customer.pharmacies;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.databinding.FragmentPharmaciesBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.ui.components.GlassMotionHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Nearby & Featured Verified Pharmacies Directory Fragment.
 */
public class PharmaciesFragment extends Fragment {

    private FragmentPharmaciesBinding binding;
    private String query = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentPharmaciesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GlassMotionHelper.applyTopStatusInsets(binding.pharmaciesListRoot, 6);
        binding.rvAllPharmacies.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.etPharmaciesSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                query = s != null ? s.toString().trim().toLowerCase(Locale.US) : "";
                renderList();
            }
        });
        renderList();
    }

    private void renderList() {
        List<Pharmacy> filtered = new ArrayList<>();
        for (Pharmacy p : DemoEcosystemRepository.getInstance().getPharmacies()) {
            if (query.isEmpty() || p.getName().toLowerCase(Locale.US).contains(query)
                    || p.getBranch().toLowerCase(Locale.US).contains(query)
                    || p.getAddress().toLowerCase(Locale.US).contains(query)) {
                filtered.add(p);
            }
        }
        float d = getResources().getDisplayMetrics().density;
        binding.rvAllPharmacies.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout card = new LinearLayout(parent.getContext());
                card.setOrientation(LinearLayout.VERTICAL);
                card.setBackgroundResource(R.drawable.bg_glass_card);
                int pad = Math.round(16 * d);
                card.setPadding(pad, pad, pad, pad);
                RecyclerView.LayoutParams lp = new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                );
                lp.bottomMargin = Math.round(10 * d);
                card.setLayoutParams(lp);
                return new RecyclerView.ViewHolder(card) {};
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
                Pharmacy p = filtered.get(pos);
                LinearLayout card = (LinearLayout) holder.itemView;
                card.removeAllViews();

                TextView badge = new TextView(requireContext());
                badge.setText(p.getDgdaLicense() + " · " + p.getEta() + " · ★ " + p.getRating());
                badge.setTextSize(10f);
                badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_accent_badge_text));
                badge.setBackgroundResource(R.drawable.bg_badge_accent);
                badge.setPadding(Math.round(10 * d), Math.round(3 * d), Math.round(10 * d), Math.round(3 * d));
                badge.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                TextView title = new TextView(requireContext());
                title.setText(p.getName() + " · " + p.getBranch());
                title.setTextSize(20f);
                title.setTypeface(ResourcesCompat.getFont(requireContext(), R.font.cormorant_garamond_bold));
                title.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_primary));
                title.setPadding(0, Math.round(8 * d), 0, 0);

                TextView addr = new TextView(requireContext());
                addr.setText(p.getAddress() + " · " + p.getDistance());
                addr.setTextSize(12f);
                addr.setTextColor(ContextCompat.getColor(requireContext(), R.color.gm_text_secondary));
                addr.setPadding(0, Math.round(3 * d), 0, 0);

                card.addView(badge);
                card.addView(title);
                card.addView(addr);
                GlassMotionHelper.attachSpringPress(card);
                card.setOnClickListener(v -> {
                    Intent i = new Intent(requireContext(), VendorStorefrontActivity.class);
                    i.putExtra(VendorStorefrontActivity.EXTRA_PHARMACY_ID, p.getId());
                    startActivity(i);
                });
            }

            @Override
            public int getItemCount() { return filtered.size(); }
        });
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
