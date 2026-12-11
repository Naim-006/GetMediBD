package com.getmedbd.db.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Medicine model representing a multi-vendor product in GetMediBD.
 * Preserves existing fields and constructors for backward compatibility.
 */
public class Medicine implements Serializable {

    public static class PackOption implements Serializable {
        private String label;
        private double multiplier;

        public PackOption() {}

        public PackOption(String label, double multiplier) {
            this.label = label;
            this.multiplier = multiplier;
        }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public double getMultiplier() { return multiplier; }
        public void setMultiplier(double multiplier) { this.multiplier = multiplier; }
    }

    public static class VendorOffer implements Serializable {
        private String pharmacyId;
        private double price;
        private String eta;
        private String stockNote;
        private boolean inStock = true;

        public VendorOffer() {}

        public VendorOffer(String pharmacyId, double price, String eta, String stockNote, boolean inStock) {
            this.pharmacyId = pharmacyId;
            this.price = price;
            this.eta = eta;
            this.stockNote = stockNote;
            this.inStock = inStock;
        }

        public String getPharmacyId() { return pharmacyId; }
        public void setPharmacyId(String pharmacyId) { this.pharmacyId = pharmacyId; }
        public double getPrice() { return price; }
        public void setPrice(double price) { this.price = price; }
        public String getEta() { return eta; }
        public void setEta(String eta) { this.eta = eta; }
        public String getStockNote() { return stockNote; }
        public void setStockNote(String stockNote) { this.stockNote = stockNote; }
        public boolean isInStock() { return inStock; }
        public void setInStock(boolean inStock) { this.inStock = inStock; }
    }

    private String id;
    private String name;
    private double price;

    private String strength = "";
    private String genericName = "";
    private String brand = "";
    private String category = "All Medicines";
    private String dosageForm = "";
    private boolean rxRequired;
    private boolean coldChain;
    private double rating = 4.9;
    private int reviewCount = 120;
    private String modelType = "vial";
    private String labelTheme = "emerald";
    private String badge = "Verified";
    private String batchNo = "";
    private String expiry = "";
    private int stock = 20;
    private String description = "";
    private String usageSafetyNote = "";
    private boolean featured;
    private List<PackOption> packs = new ArrayList<>();
    private List<VendorOffer> offers = new ArrayList<>();

    public Medicine() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getPrice() { return price > 0 ? price : getBestPrice(); }
    public void setPrice(double price) { this.price = price; }

    public String getStrength() { return strength; }
    public void setStrength(String strength) { this.strength = strength; }
    public String getGenericName() { return genericName; }
    public void setGenericName(String genericName) { this.genericName = genericName; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDosageForm() { return dosageForm; }
    public void setDosageForm(String dosageForm) { this.dosageForm = dosageForm; }
    public boolean isRxRequired() { return rxRequired; }
    public void setRxRequired(boolean rxRequired) { this.rxRequired = rxRequired; }
    public boolean isColdChain() { return coldChain; }
    public void setColdChain(boolean coldChain) { this.coldChain = coldChain; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
    public String getModelType() { return modelType; }
    public void setModelType(String modelType) { this.modelType = modelType; }
    public String getLabelTheme() { return labelTheme; }
    public void setLabelTheme(String labelTheme) { this.labelTheme = labelTheme; }
    public String getBadge() { return badge; }
    public void setBadge(String badge) { this.badge = badge; }
    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
    public String getExpiry() { return expiry; }
    public void setExpiry(String expiry) { this.expiry = expiry; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getUsageSafetyNote() { return usageSafetyNote; }
    public void setUsageSafetyNote(String usageSafetyNote) { this.usageSafetyNote = usageSafetyNote; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public List<PackOption> getPacks() { return packs; }
    public void setPacks(List<PackOption> packs) { this.packs = packs; }
    public List<VendorOffer> getOffers() { return offers; }
    public void setOffers(List<VendorOffer> offers) { this.offers = offers; }

    public double getBestPrice() {
        VendorOffer best = getBestOffer();
        return best != null ? best.getPrice() : price;
    }

    public VendorOffer getBestOffer() {
        if (offers == null || offers.isEmpty()) return null;
        VendorOffer best = offers.get(0);
        for (VendorOffer offer : offers) {
            if (offer.isInStock() && offer.getPrice() < best.getPrice()) {
                best = offer;
            }
        }
        return best;
    }

    public VendorOffer getOfferForPharmacy(String pharmacyId) {
        if (offers == null || pharmacyId == null) return null;
        for (VendorOffer offer : offers) {
            if (pharmacyId.equals(offer.getPharmacyId())) return offer;
        }
        return null;
    }
}
