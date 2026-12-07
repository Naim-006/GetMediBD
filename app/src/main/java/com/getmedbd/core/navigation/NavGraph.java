package com.getmedbd.core.navigation;

/**
 * Shared Navigation Architecture across all five GetMediBD portals.
 * Preserves legacy constants while defining clean portal route identifiers
 * and team ownership boundaries.
 */
public final class NavGraph {

    // Preserved Customer routes
    public static final String HOME_FRAGMENT = "home_fragment";
    public static final String MEDICINES_FRAGMENT = "medicines_fragment";
    public static final String PHARMACIES_FRAGMENT = "pharmacies_fragment";
    public static final String PRESCRIPTION_FRAGMENT = "prescription_fragment";
    public static final String CART_FRAGMENT = "cart_fragment";
    public static final String ORDERS_FRAGMENT = "orders_fragment";
    public static final String PROFILE_FRAGMENT = "profile_fragment";
    public static final String WISHLIST_FRAGMENT = "wishlist_fragment";
    public static final String REVIEWS_FRAGMENT = "reviews_fragment";

    // Pharmacy Portal routes (Owner: Naim)
    public static final String PHARMACY_ORDERS = "pharmacy_orders";
    public static final String PHARMACY_INVENTORY = "pharmacy_inventory";
    public static final String PHARMACY_MEDICINES = "pharmacy_medicines";
    public static final String PHARMACY_PRESCRIPTIONS = "pharmacy_prescriptions";
    public static final String PHARMACY_EARNINGS = "pharmacy_earnings";
    public static final String PHARMACY_REVIEWS = "pharmacy_reviews";

    // Rider Portal routes (Owner: Jhuma)
    public static final String RIDER_ACTIVE = "rider_active";
    public static final String RIDER_REQUESTS = "rider_requests";
    public static final String RIDER_EARNINGS = "rider_earnings";
    public static final String RIDER_HISTORY = "rider_history";

    // Admin Portal routes (Owner: Rezuan)
    public static final String ADMIN_USERS = "admin_users";
    public static final String ADMIN_PHARMACIES = "admin_pharmacies";
    public static final String ADMIN_ORDERS = "admin_orders";
    public static final String ADMIN_PRESCRIPTIONS = "admin_prescriptions";
    public static final String ADMIN_MEDICINES = "admin_medicines";
    public static final String ADMIN_PAYMENTS = "admin_payments";
    public static final String ADMIN_COMPLAINTS = "admin_complaints";
    public static final String ADMIN_REPORTS = "admin_reports";

    // SuperAdmin Portal routes (Owner: Asha)
    public static final String SUPER_ADMINS = "super_admins";
    public static final String SUPER_PERMISSIONS = "super_permissions";
    public static final String SUPER_SECURITY = "super_security";
    public static final String SUPER_AUDIT = "super_audit";
    public static final String SUPER_SETTINGS = "super_settings";

    private NavGraph() {}
}
