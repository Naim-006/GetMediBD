package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Server-backed customer cart contract. The server is the single source of truth.
 * Prices are always re-checked by the checkout RPC, never trusted from the client.
 */
public interface CartContract {

    final class Line {
        @NonNull public final String id;
        @NonNull public final String medicineId;
        @NonNull public final String medicineName;
        @NonNull public final String strength;
        @NonNull public final String pharmacyId;
        @NonNull public final String packLabel;
        public final double unitPrice;
        public final int quantity;

        public Line(
                @NonNull String id,
                @NonNull String medicineId,
                @NonNull String medicineName,
                @NonNull String strength,
                @NonNull String pharmacyId,
                @NonNull String packLabel,
                double unitPrice,
                int quantity
        ) {
            this.id = id;
            this.medicineId = medicineId;
            this.medicineName = medicineName;
            this.strength = strength;
            this.pharmacyId = pharmacyId;
            this.packLabel = packLabel;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
        }

        public double lineTotal() {
            return unitPrice * quantity;
        }
    }

    final class Snapshot {
        @NonNull public final List<Line> lines;
        @NonNull public final String couponCode;

        public Snapshot(@NonNull List<Line> lines, @NonNull String couponCode) {
            this.lines = lines;
            this.couponCode = couponCode;
        }

        public static Snapshot empty() {
            return new Snapshot(Collections.emptyList(), "");
        }

        public boolean isEmpty() {
            return lines.isEmpty();
        }

        public int itemCount() {
            int count = 0;
            for (Line line : lines) count += line.quantity;
            return count;
        }

        public int pharmacyCount() {
            Set<String> ids = new LinkedHashSet<>();
            for (Line line : lines) ids.add(line.pharmacyId);
            return ids.size();
        }

        public double subtotal() {
            double total = 0.0;
            for (Line line : lines) total += line.lineTotal();
            return total;
        }
    }

    void fetchCart(@NonNull ServiceResult.Listener<Snapshot> listener);

    void addItem(
            @NonNull String medicineId,
            @NonNull String pharmacyId,
            @NonNull String packLabel,
            double unitPrice,
            int quantity,
            @NonNull ServiceResult.Listener<Snapshot> listener
    );

    void updateQuantity(@NonNull String lineId, int quantity, @NonNull ServiceResult.Listener<Snapshot> listener);

    void removeItem(@NonNull String lineId, @NonNull ServiceResult.Listener<Snapshot> listener);

    void clearCart(@NonNull ServiceResult.Listener<Snapshot> listener);
}
