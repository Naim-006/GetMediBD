package com.getmedbd.db.models;

import java.io.Serializable;

/**
 * User model representing a user in the system.
 */
public class User implements Serializable {
    private String id;
    private String email;
    private String name;
    private String role;
    private String phone = "+880 1712-449820";
    private String defaultArea = "Mirpur 10, Dhaka";

    public User() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDefaultArea() { return defaultArea; }
    public void setDefaultArea(String defaultArea) { this.defaultArea = defaultArea; }

    public String getInitials() {
        if (name == null || name.trim().isEmpty()) return "GM";
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }
}
