package com.getmedbd.db.models;

import java.io.Serializable;

/**
 * Medicine model representing a medicine in the system
 */
public class Medicine implements Serializable {
    private String id;
    private String name;
    private String genericName;
    private String strength;
    private String pharmacyName;
    private double price;
    private int stock;

    public Medicine() {}

    public Medicine(String id, String name, String genericName, String strength, String pharmacyName, double price, int stock) {
        this.id = id;
        this.name = name;
        this.genericName = genericName;
        this.strength = strength;
        this.pharmacyName = pharmacyName;
        this.price = price;
        this.stock = stock;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getGenericName() { return genericName; }
    public void setGenericName(String genericName) { this.genericName = genericName; }
    public String getStrength() { return strength; }
    public void setStrength(String strength) { this.strength = strength; }
    public String getPharmacyName() { return pharmacyName; }
    public void setPharmacyName(String pharmacyName) { this.pharmacyName = pharmacyName; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public boolean isInStock() { return stock > 0; }
}
