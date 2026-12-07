package com.getmedbd.portals.customer.ui;

import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.models.Pharmacy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Simple in-memory data store for the Customer Portal (medicines, pharmacies, cart, orders).
 */
public class CustomerDataStore {

    private static CustomerDataStore instance;

    private final List<Medicine> medicineCatalog = new ArrayList<>();
    private final List<Pharmacy> pharmacies = new ArrayList<>();
    private final Map<Medicine, Integer> cartItems = new LinkedHashMap<>();
    private final List<Order> orders = new ArrayList<>();

    private CustomerDataStore() {
        loadSamplePharmacies();
        loadSampleMedicines();
        loadSampleOrders();
    }

    public static CustomerDataStore getInstance() {
        if (instance == null) {
            instance = new CustomerDataStore();
        }
        return instance;
    }

    private void loadSamplePharmacies() {
        pharmacies.add(new Pharmacy("P1", "Lazz Pharma", "Dhanmondi 27, Dhaka", "Dhanmondi · Dhaka", true, "In stock"));
        pharmacies.add(new Pharmacy("P2", "Tamanna Pharmacy", "Mirpur 10, Dhaka", "Mirpur · Dhaka", true, "Limited"));
        pharmacies.add(new Pharmacy("P3", "Green Life Pharmacy", "Panthapath, Dhaka", "Panthapath · Dhaka", true, "In stock"));
        pharmacies.add(new Pharmacy("P4", "BanglaMed Express", "Banani Road 11, Dhaka", "Banani · Dhaka", true, "In stock"));
    }

    private void loadSampleMedicines() {
        medicineCatalog.add(new Medicine("M1", "Napa", "Paracetamol", "500mg", "Lazz Pharma", 12.0, 120));
        medicineCatalog.add(new Medicine("M2", "Napa Extra", "Paracetamol + Caffeine", "500mg", "Green Life Pharmacy", 25.0, 80));
        medicineCatalog.add(new Medicine("M3", "Seclo", "Omeprazole", "20mg", "Lazz Pharma", 60.0, 45));
        medicineCatalog.add(new Medicine("M4", "Sergel", "Esomeprazole", "20mg", "Tamanna Pharmacy", 70.0, 30));
        medicineCatalog.add(new Medicine("M5", "Ace Plus", "Paracetamol + Caffeine", "500mg", "BanglaMed Express", 25.0, 95));
        medicineCatalog.add(new Medicine("M6", "Azithrocin", "Azithromycin", "500mg", "Lazz Pharma", 175.0, 20));
        medicineCatalog.add(new Medicine("M7", "Monas", "Montelukast", "10mg", "Green Life Pharmacy", 160.0, 15));
        medicineCatalog.add(new Medicine("M8", "Fexo", "Fexofenadine", "120mg", "Tamanna Pharmacy", 90.0, 50));
        medicineCatalog.add(new Medicine("M9", "Maxpro", "Esomeprazole", "20mg", "BanglaMed Express", 70.0, 40));
        medicineCatalog.add(new Medicine("M10", "Antacid Plus", "Magaldrate + Simethicone", "400mg", "Lazz Pharma", 35.0, 60));
    }

    private void loadSampleOrders() {
        orders.add(new Order("ORD-1001", "U1", "Ajmine", "Dhanmondi 15, Dhaka", "Napa 500mg x2, Seclo 20mg x1", 84.0, "In Transit", "Today, 11:30 AM"));
        orders.add(new Order("ORD-1000", "U1", "Ajmine", "Dhanmondi 15, Dhaka", "Sergel 20mg x1", 70.0, "Delivered", "Yesterday"));
    }

    public List<Medicine> getMedicineCatalog() {
        return medicineCatalog;
    }

    public List<Pharmacy> getPharmacies() {
        return pharmacies;
    }

    public Map<Medicine, Integer> getCartItems() {
        return cartItems;
    }

    public List<Order> getOrders() {
        return orders;
    }

    public void addToCart(Medicine medicine) {
        if (medicine == null) return;
        int currentQty = cartItems.getOrDefault(medicine, 0);
        cartItems.put(medicine, currentQty + 1);
    }

    public void updateCartQuantity(Medicine medicine, int newQty) {
        if (medicine == null) return;
        if (newQty <= 0) {
            cartItems.remove(medicine);
        } else {
            cartItems.put(medicine, newQty);
        }
    }

    public void clearCart() {
        cartItems.clear();
    }

    public double getCartTotal() {
        double total = 0;
        for (Map.Entry<Medicine, Integer> entry : cartItems.entrySet()) {
            total += entry.getKey().getPrice() * entry.getValue();
        }
        return total;
    }

    public int getCartItemCount() {
        int count = 0;
        for (int qty : cartItems.values()) {
            count += qty;
        }
        return count;
    }

    public Order placeOrder(String customerName, String address) {
        if (cartItems.isEmpty()) return null;

        StringBuilder summary = new StringBuilder();
        for (Map.Entry<Medicine, Integer> entry : cartItems.entrySet()) {
            if (summary.length() > 0) summary.append(", ");
            summary.append(entry.getKey().getName()).append(" x").append(entry.getValue());
        }

        String orderId = "ORD-" + (1002 + orders.size());
        Order newOrder = new Order(
                orderId,
                "U1",
                customerName,
                address,
                summary.toString(),
                getCartTotal(),
                "Pending",
                "Just now"
        );
        orders.add(0, newOrder);
        clearCart();
        return newOrder;
    }
}
