package com.getmedbd.db.models;

import java.io.Serializable;

/**
 * Pharmacy / Vendor model for GetMediBD multi-vendor marketplace.
 */
public class Pharmacy implements Serializable {
    private String id;
    private String name;
    private String address;

    private String branch = "";
    private String dgdaLicense = "";
    private String pharmacistReg = "";
    private double rating = 4.9;
    private int reviewCount = 500;
    private String eta = "25 min";
    private int etaMinutes = 25;
    private String distance = "1.2 km";
    private double deliveryFee = 40;
    private String operatingHours = "08:00 AM – 11:30 PM";
    private boolean verified = true;
    private boolean open = true;
    private boolean coldChainCapable = true;

    public Pharmacy() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getBranch() { return branch; }
    public void setBranch(String branch) { this.branch = branch; }
    public String getDgdaLicense() { return dgdaLicense; }
    public void setDgdaLicense(String dgdaLicense) { this.dgdaLicense = dgdaLicense; }
    public String getPharmacistReg() { return pharmacistReg; }
    public void setPharmacistReg(String pharmacistReg) { this.pharmacistReg = pharmacistReg; }
    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
    public String getEta() { return eta; }
    public void setEta(String eta) { this.eta = eta; }
    public int getEtaMinutes() { return etaMinutes; }
    public void setEtaMinutes(int etaMinutes) { this.etaMinutes = etaMinutes; }
    public String getDistance() { return distance; }
    public void setDistance(String distance) { this.distance = distance; }
    public double getDeliveryFee() { return deliveryFee; }
    public void setDeliveryFee(double deliveryFee) { this.deliveryFee = deliveryFee; }
    public String getOperatingHours() { return operatingHours; }
    public void setOperatingHours(String operatingHours) { this.operatingHours = operatingHours; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public boolean isOpen() { return open; }
    public void setOpen(boolean open) { this.open = open; }
    public boolean isColdChainCapable() { return coldChainCapable; }
    public void setColdChainCapable(boolean coldChainCapable) { this.coldChainCapable = coldChainCapable; }
}
