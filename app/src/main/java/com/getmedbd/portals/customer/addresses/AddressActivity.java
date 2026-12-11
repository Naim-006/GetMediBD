package com.getmedbd.portals.customer.addresses;

import android.os.Bundle;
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
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.databinding.ActivityAddressBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.ui.components.GlassMotionHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.List;

/**
 * Complete Dhaka Delivery Address Manager: select primary zone, add new address, edit existing address.
 */
public class AddressActivity extends BaseActivity implements DemoEcosystemRepository.EcosystemListener {

    private ActivityAddressBinding binding;

    @Override
    protected com.getmedbd.core.session.PortalRole requiredPortalRole() {
        return com.getmedbd.core.session.PortalRole.CUSTOMER;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isPortalAccessGranted()) return;
        binding = ActivityAddressBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.addressRoot, 6);
        GlassMotionHelper.attachSpringPress(binding.btnAddressBack);
        GlassMotionHelper.attachSpringPress(binding.btnAddAddress);

        binding.btnAddressBack.setOnClickListener(v -> finish());
        binding.btnAddAddress.setOnClickListener(v -> showAddressFormDialog(null));

        binding.rvAddresses.setLayoutManager(new LinearLayoutManager(this));
        render();
    }

    @Override
    protected void onStart() {
        super.onStart();
        DemoEcosystemRepository.getInstance().addListener(this);
        render();
    }

    @Override
    protected void onStop() {
        DemoEcosystemRepository.getInstance().removeListener(this);
        super.onStop();
    }

    @Override
    public void onEcosystemUpdated() {
        render();
    }

    private void render() {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        List<DemoModels.DeliveryAddress> list = repo.getAddresses();
        DemoModels.DeliveryAddress selected = repo.getSelectedAddress();

        if (list.isEmpty()) {
            binding.addressEmptyState.setVisibility(View.VISIBLE);
            binding.addressEmptyState.bind(
                    R.drawable.ic_gm_pin,
                    "No Saved Addresses",
                    "Add a Mirpur, Dhanmondi, Gulshan, Uttara or Banani delivery drop-off.",
                    "Add Address",
                    v -> showAddressFormDialog(null)
            );
        } else {
            binding.addressEmptyState.setVisibility(View.GONE);
        }

        float d = getResources().getDisplayMetrics().density;
        binding.rvAddresses.setAdapter(new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @NonNull
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                LinearLayout card = new LinearLayout(parent.getContext());
                card.setOrientation(LinearLayout.VERTICAL);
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
                DemoModels.DeliveryAddress a = list.get(pos);
                boolean isPrimary = selected != null && selected.id.equals(a.id);
                LinearLayout card = (LinearLayout) holder.itemView;
                card.removeAllViews();
                card.setBackgroundResource(isPrimary ? R.drawable.bg_glass_card_selected : R.drawable.bg_glass_card);

                LinearLayout top = new LinearLayout(AddressActivity.this);
                top.setOrientation(LinearLayout.HORIZONTAL);
                top.setGravity(android.view.Gravity.CENTER_VERTICAL);

                TextView label = new TextView(AddressActivity.this);
                label.setText(a.label + (isPrimary ? "  ·  PRIMARY" : ""));
                label.setTextSize(15f);
                label.setTextColor(ContextCompat.getColor(AddressActivity.this, isPrimary ? R.color.gm_soft_sage : R.color.gm_text_primary));
                label.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView editBtn = new TextView(AddressActivity.this);
                editBtn.setText("Edit");
                editBtn.setTextSize(11f);
                editBtn.setTextColor(ContextCompat.getColor(AddressActivity.this, R.color.gm_text_primary));
                editBtn.setBackgroundResource(R.drawable.bg_pill_glass);
                editBtn.setPadding(Math.round(12 * d), Math.round(5 * d), Math.round(12 * d), Math.round(5 * d));
                editBtn.setOnClickListener(v -> showAddressFormDialog(a));

                top.addView(label);
                top.addView(editBtn);

                TextView area = new TextView(AddressActivity.this);
                area.setText(a.area);
                area.setTextSize(12f);
                area.setTextColor(ContextCompat.getColor(AddressActivity.this, R.color.gm_soft_sage));
                area.setPadding(0, Math.round(4 * d), 0, 0);

                TextView full = new TextView(AddressActivity.this);
                full.setText(a.fullAddress);
                full.setTextSize(12f);
                full.setTextColor(ContextCompat.getColor(AddressActivity.this, R.color.gm_text_secondary));
                full.setPadding(0, Math.round(4 * d), 0, 0);

                TextView phone = new TextView(AddressActivity.this);
                phone.setText("Recipient Phone: " + a.phone);
                phone.setTextSize(11f);
                phone.setTextColor(ContextCompat.getColor(AddressActivity.this, R.color.gm_text_secondary));
                phone.setPadding(0, Math.round(6 * d), 0, 0);

                card.addView(top);
                card.addView(area);
                card.addView(full);
                card.addView(phone);

                card.setOnClickListener(v -> {
                    repo.setSelectedAddressId(a.id);
                    Toast.makeText(AddressActivity.this, "Primary zone: " + a.area, Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public int getItemCount() {
                return list.size();
            }
        });
    }

    private void showAddressFormDialog(@Nullable DemoModels.DeliveryAddress existing) {
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(18 * d);
        box.setPadding(p, p, p, Math.round(8 * d));

        EditText etLabel = new EditText(this);
        etLabel.setHint("Label (e.g., Home, Office, Parents)");
        if (existing != null) etLabel.setText(existing.label);

        List<String> zones = repo.getDhakaZones();
        Spinner spZone = new Spinner(this);
        ArrayAdapter<String> zoneAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, zones);
        spZone.setAdapter(zoneAdapter);
        if (existing != null) {
            int idx = zones.indexOf(existing.area);
            if (idx >= 0) spZone.setSelection(idx);
        }

        EditText etFull = new EditText(this);
        etFull.setHint("House, Road, Block, Apartment");
        if (existing != null) etFull.setText(existing.fullAddress);

        EditText etPhone = new EditText(this);
        etPhone.setHint("Contact Phone (+880)");
        etPhone.setText(existing != null ? existing.phone : repo.getCurrentCustomer().getPhone());

        box.addView(etLabel);
        box.addView(spZone);
        box.addView(etFull);
        box.addView(etPhone);

        new MaterialAlertDialogBuilder(this)
                .setTitle(existing == null ? "Add Dhaka Delivery Address" : "Edit Delivery Address")
                .setView(box)
                .setPositiveButton(existing == null ? "Save Address" : "Update", (dialog, which) -> {
                    String label = etLabel.getText().toString().trim();
                    String full = etFull.getText().toString().trim();
                    String phone = etPhone.getText().toString().trim();
                    String zone = String.valueOf(spZone.getSelectedItem());
                    if (label.isEmpty() || full.isEmpty()) {
                        Toast.makeText(this, "Enter label and street address", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (existing == null) {
                        repo.addAddress(label, zone, full, phone);
                    } else {
                        repo.updateAddress(existing.id, label, zone, full, phone);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
