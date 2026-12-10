package com.getmedbd.portals.customer.cart;

import android.app.AlertDialog;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.getmedbd.R;
import com.getmedbd.core.utils.CurrencyUtils;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.ui.components.Product3DSnapshotCache;
import com.getmedbd.ui.components.QuantityStepperPill;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Multi-vendor grouped Cart RecyclerView Adapter with remove confirmation & Save for Later.
 */
public class CartAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ITEM = 1;

    static class Row {
        final int type;
        String headerTitle;
        String headerMeta;
        DemoModels.CartItem cartItem;

        Row(String headerTitle, String headerMeta) {
            this.type = TYPE_HEADER;
            this.headerTitle = headerTitle;
            this.headerMeta = headerMeta;
        }

        Row(DemoModels.CartItem item) {
            this.type = TYPE_ITEM;
            this.cartItem = item;
        }
    }

    private final List<Row> rows = new ArrayList<>();
    private final Runnable onChanged;

    public CartAdapter(@NonNull Runnable onChanged) {
        this.onChanged = onChanged;
        rebuild();
    }

    public void rebuild() {
        rows.clear();
        DemoEcosystemRepository repo = DemoEcosystemRepository.getInstance();
        Map<String, List<DemoModels.CartItem>> grouped = repo.getCartGroupedByVendor();
        for (Map.Entry<String, List<DemoModels.CartItem>> e : grouped.entrySet()) {
            Pharmacy ph = repo.getPharmacyById(e.getKey());
            String name = ph != null ? ph.getName() + " · " + ph.getBranch() : "Verified Pharmacy";
            String eta = ph != null ? ph.getEta() : "30 min";
            double vendorSub = 0;
            for (DemoModels.CartItem ci : e.getValue()) vendorSub += ci.getLineTotal();
            rows.add(new Row(name, eta + " · " + CurrencyUtils.formatBdt(vendorSub)));
            for (DemoModels.CartItem ci : e.getValue()) rows.add(new Row(ci));
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) { return rows.get(position).type; }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) return new HeaderVH(inf.inflate(R.layout.item_cart_vendor_header, parent, false));
        return new ItemVH(inf.inflate(R.layout.item_cart_line, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Row r = rows.get(position);
        if (holder instanceof HeaderVH) {
            HeaderVH h = (HeaderVH) holder;
            h.tvVendor.setText(r.headerTitle);
            h.tvEtaSub.setText(r.headerMeta);
        } else if (holder instanceof ItemVH && r.cartItem != null) {
            ItemVH ih = (ItemVH) holder;
            DemoModels.CartItem item = r.cartItem;
            Medicine m = item.medicine;
            Context ctx = ih.itemView.getContext();
            ih.ivRender.setImageBitmap(Product3DSnapshotCache.getRender(
                    ctx, m.getId(), m.getModelType(), m.getName(), m.getStrength(), m.getLabelTheme()));
            ih.tvName.setText(m.getName());
            ih.tvMeta.setText(item.packLabel + " · " + CurrencyUtils.formatBdt(item.unitPrice) + " · Line: " + CurrencyUtils.formatBdt(item.getLineTotal()));
            ih.stepper.setMinQuantity(0);
            ih.stepper.setQuantity(item.quantity);
            ih.stepper.setOnQuantityChangeListener(newQty -> {
                if (newQty == 0) {
                    confirmRemove(ctx, item);
                } else {
                    DemoEcosystemRepository.getInstance().updateCartQuantity(item, newQty);
                    rebuild();
                    onChanged.run();
                }
            });
            ih.btnSaveForLater.setOnClickListener(v -> {
                DemoEcosystemRepository.getInstance().moveCartItemToSaved(item);
                rebuild();
                onChanged.run();
            });
            ih.btnRemove.setOnClickListener(v -> confirmRemove(ctx, item));
        }
    }

    private void confirmRemove(Context ctx, DemoModels.CartItem item) {
        new AlertDialog.Builder(ctx)
                .setTitle("Remove Item?")
                .setMessage("Remove " + item.medicine.getName() + " (" + item.packLabel + ") from your cart?")
                .setPositiveButton("Remove", (d, w) -> {
                    DemoEcosystemRepository.getInstance().updateCartQuantity(item, 0);
                    rebuild();
                    onChanged.run();
                })
                .setNegativeButton("Keep", (d, w) -> {
                    rebuild();
                    onChanged.run();
                })
                .show();
    }

    @Override
    public int getItemCount() { return rows.size(); }

    static class HeaderVH extends RecyclerView.ViewHolder {
        final TextView tvVendor, tvEtaSub;
        HeaderVH(@NonNull View v) {
            super(v);
            tvVendor = v.findViewById(R.id.tvCartVendorHeader);
            tvEtaSub = v.findViewById(R.id.tvCartVendorEtaSub);
        }
    }

    static class ItemVH extends RecyclerView.ViewHolder {
        final ImageView ivRender;
        final TextView tvName, tvMeta, btnSaveForLater, btnRemove;
        final QuantityStepperPill stepper;
        ItemVH(@NonNull View v) {
            super(v);
            ivRender = v.findViewById(R.id.ivCartItemRender);
            tvName = v.findViewById(R.id.tvCartItemName);
            tvMeta = v.findViewById(R.id.tvCartItemMeta);
            stepper = v.findViewById(R.id.cartItemStepper);
            btnSaveForLater = v.findViewById(R.id.btnCartSaveForLater);
            btnRemove = v.findViewById(R.id.btnCartRemoveItem);
        }
    }
}
