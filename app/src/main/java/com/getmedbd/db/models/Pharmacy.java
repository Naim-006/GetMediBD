package com.getmedbd.db.models;

import java.io.Serializable;

/**
 * Pharmacy model
 */
public class Pharmacy implements Serializable {
    private String id;
    private String name;
    private String address;
    private String area;
    private boolean verified;
    private String stockStatus;

    public Pharmacy() {}

    public Pharmacy(String id, String name, String address, String area, boolean verified, String stockStatus) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.area = area;
        this.verified = verified;
        this.stockStatus = stockStatus;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }
    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }
    public String getStockStatus() { return stockStatus; }
    public void setStockStatus(String stockStatus) { this.stockStatus = stockStatus; }
}
