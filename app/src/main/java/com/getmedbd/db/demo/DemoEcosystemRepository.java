package com.getmedbd.db.demo;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Delivery;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.Order;
import com.getmedbd.db.models.Pharmacy;
import com.getmedbd.db.models.User;
import com.getmedbd.db.remote.supabase.SupabaseLiveSync;
import com.getmedbd.portals.rider.data.RiderRepository;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Centralized reactive Demo Repository connecting all five GetMediBD portals
 * (Customer, Pharmacy, Rider, Admin, SuperAdmin) with realistic Dhaka marketplace data.
 */
public final class DemoEcosystemRepository {

    public interface EcosystemListener {
        void onEcosystemUpdated();
    }

    private static DemoEcosystemRepository instance;

    private final List<EcosystemListener> listeners = new ArrayList<>();
    private final List<Pharmacy> pharmacies = new ArrayList<>();
    private final List<Pharmacy> pendingPharmacies = new ArrayList<>();
    private final List<Medicine> medicines = new ArrayList<>();
    private final List<DemoModels.CartItem> cartItems = new ArrayList<>();
    private final List<DemoModels.CartItem> savedForLater = new ArrayList<>();
    private final List<Order> orders = new ArrayList<>();
    private final List<DemoModels.DemoPrescription> prescriptions = new ArrayList<>();
    private final List<DemoModels.DeliveryAddress> addresses = new ArrayList<>();
    private final List<DemoModels.CouponItem> coupons = new ArrayList<>();
    private final List<DemoModels.CampaignItem> campaigns = new ArrayList<>();
    private final List<DemoModels.NotificationItem> notifications = new ArrayList<>();
    private final List<DemoModels.ReviewItem> reviews = new ArrayList<>();
    private final List<DemoModels.DisputeTicket> disputes = new ArrayList<>();
    private final List<DemoModels.RiderApplicant> riders = new ArrayList<>();
    private final List<DemoModels.AdminAccount> admins = new ArrayList<>();
    private final List<DemoModels.StaffMember> pharmacyStaff = new ArrayList<>();
    private final List<DemoModels.AuditEvent> auditLogs = new ArrayList<>();
    private final List<User> customers = new ArrayList<>();

    private final List<String> wishlistIds = new ArrayList<>();
    private final List<String> recentlyViewedIds = new ArrayList<>();
    private final List<String> recentSearches = new ArrayList<>(Arrays.asList("Napa Extend", "Seclo 20mg", "Vitamin D3", "Lazz Pharma"));

    private final DemoModels.PlatformSettings platformSettings = new DemoModels.PlatformSettings();
    private final DemoModels.RbacPolicy rbacPolicy = new DemoModels.RbacPolicy();
    @Nullable
    private android.content.Context appContext;

    private User currentCustomer;
    private boolean guestMode = false;
    private String selectedArea = "Mirpur 10, Dhaka";
    private String selectedAddressId = "addr1";
    private String activePharmacyPortalId = "p1";
    private String appliedCouponCode = "";
    private String preferredLanguage = "English";
    private String preferredPayment = "bKash";

    private DemoEcosystemRepository() {
        currentCustomer = makeUser("", "Guest Visitor", "", "", "Mirpur 10, Dhaka", "customer");
        if (AppRuntimeConfig.isDemoMode()) {
            seedAllDemoData();
        }
    }

    public synchronized void resetForDemoTest() {
        clearAllLists();
        seedAllDemoData();
    }

    private void clearAllLists() {
        pharmacies.clear();
        pendingPharmacies.clear();
        medicines.clear();
        cartItems.clear();
        savedForLater.clear();
        orders.clear();
        prescriptions.clear();
        addresses.clear();
        coupons.clear();
        campaigns.clear();
        notifications.clear();
        reviews.clear();
        disputes.clear();
        riders.clear();
        admins.clear();
        pharmacyStaff.clear();
        auditLogs.clear();
        customers.clear();
    }

    private void seedAllDemoData() {
        seedUsers();
        seedPharmacies();
        seedMedicines();
        seedAddresses();
        seedCouponsAndCampaigns();
        seedCart();
        seedOrders();
        seedPrescriptions();
        seedReviewsAndDisputes();
        seedRidersAdminsAndAudit();
        seedNotifications();
    }

    public static synchronized DemoEcosystemRepository getInstance() {
        if (instance == null) {
            instance = new DemoEcosystemRepository();
        }
        return instance;
    }

    public void attachContext(@Nullable android.content.Context context) {
        if (context != null) {
            this.appContext = context.getApplicationContext();
        }
    }

    public void refreshFromRemote(boolean force) {
        SupabaseLiveSync.syncAllAsync(appContext, force);
    }

    public void applyRemoteSnapshot(
            @Nullable List<Pharmacy> remotePharmacies,
            @Nullable List<Pharmacy> remotePendingPharmacies,
            @Nullable List<Medicine> remoteMedicines,
            @Nullable List<DemoModels.ReviewItem> remoteReviews,
            @Nullable DemoModels.PlatformSettings remoteSettings,
            @Nullable List<DemoModels.DeliveryAddress> remoteAddresses,
            @Nullable List<Order> remoteOrders,
            @Nullable List<DemoModels.DemoPrescription> remotePrescriptions,
            @Nullable List<DemoModels.DisputeTicket> remoteDisputes,
            @Nullable List<DemoModels.RiderApplicant> remoteRiders,
            @Nullable List<DemoModels.AuditEvent> remoteAudits,
            @Nullable List<User> remoteCustomers,
            @Nullable List<DemoModels.NotificationItem> remoteNotifications
    ) {
        boolean changed = false;
        if (remotePharmacies != null) {
            pharmacies.clear();
            pharmacies.addAll(remotePharmacies);
            changed = true;
        }
        if (remotePendingPharmacies != null) {
            pendingPharmacies.clear();
            pendingPharmacies.addAll(remotePendingPharmacies);
            changed = true;
        }
        if (remoteMedicines != null) {
            medicines.clear();
            medicines.addAll(remoteMedicines);
            changed = true;
        }
        if (remoteReviews != null) {
            reviews.clear();
            reviews.addAll(remoteReviews);
            changed = true;
        }
        if (remoteSettings != null) {
            platformSettings.commissionPct = remoteSettings.commissionPct;
            platformSettings.expressDeliveryFee = remoteSettings.expressDeliveryFee;
            platformSettings.coldChainSurcharge = remoteSettings.coldChainSurcharge;
            platformSettings.coldChainRouting = remoteSettings.coldChainRouting;
            platformSettings.aiOcrSimulationEnabled = remoteSettings.aiOcrSimulationEnabled;
            platformSettings.codEnabled = remoteSettings.codEnabled;
            platformSettings.maintenanceMode = remoteSettings.maintenanceMode;
            changed = true;
        }
        if (remoteAddresses != null) {
            addresses.clear();
            addresses.addAll(remoteAddresses);
            if (!addresses.isEmpty()) {
                selectedAddressId = addresses.get(0).id;
                selectedArea = addresses.get(0).area;
            }
            changed = true;
        }
        if (remoteOrders != null) {
            orders.clear();
            orders.addAll(remoteOrders);
            changed = true;
        }
        if (remotePrescriptions != null) {
            prescriptions.clear();
            prescriptions.addAll(remotePrescriptions);
            changed = true;
        }
        if (remoteDisputes != null) {
            disputes.clear();
            disputes.addAll(remoteDisputes);
            changed = true;
        }
        if (remoteRiders != null) {
            riders.clear();
            riders.addAll(remoteRiders);
            changed = true;
        }
        if (remoteAudits != null) {
            auditLogs.clear();
            auditLogs.addAll(remoteAudits);
            changed = true;
        }
        if (remoteCustomers != null) {
            customers.clear();
            customers.addAll(remoteCustomers);
            changed = true;
        }
        if (remoteNotifications != null) {
            notifications.clear();
            notifications.addAll(remoteNotifications);
            changed = true;
        }
        if (changed) notifyUpdated();
    }

    private void seedUsers() {
        currentCustomer = makeUser("u_naim", "Naim Hossain", "naim@getmedibd.com", "+880 1712-449820", "Mirpur 10, Dhaka", "customer");
        customers.add(currentCustomer);
        customers.add(makeUser("u_farhana", "Farhana Rahman", "farhana@dhakamail.com", "+880 1819-332104", "Dhanmondi 27, Dhaka", "customer"));
        customers.add(makeUser("u_mahmud", "Mahmudul Hasan", "mahmud@getmedibd.com", "+880 1911-882940", "Gulshan 2, Dhaka", "customer"));
        customers.add(makeUser("u_sadia", "Sadia Afrin", "sadia@dhakacare.com", "+880 1614-772109", "Uttara Sector 7, Dhaka", "customer"));
    }

    private User makeUser(String id, String name, String email, String phone, String area, String role) {
        User u = new User();
        u.setId(id);
        u.setName(name);
        u.setEmail(email);
        u.setPhone(phone);
        u.setDefaultArea(area);
        u.setRole(role);
        return u;
    }

    private void seedPharmacies() {
        pharmacies.add(makePharmacy("p1", "Lazz Pharma", "Mirpur 10", "Begum Rokeya Sarani, Mirpur 10, Dhaka", "DGDA-DHK-48291", "PCB-A-14920", 4.9, 1640, "25 min", 25, "0.8 km", true, true));
        pharmacies.add(makePharmacy("p2", "Tamanna Pharmacy", "Dhanmondi 27", "Satmasjid Road, Dhanmondi 27, Dhaka", "DGDA-DHK-39102", "PCB-A-11803", 4.8, 1210, "32 min", 32, "2.3 km", true, true));
        pharmacies.add(makePharmacy("p3", "Wellbeing Care", "Gulshan 2", "Road 71, Circle 2, Gulshan, Dhaka", "DGDA-DHK-51904", "PCB-A-18211", 4.9, 940, "28 min", 28, "3.4 km", true, true));
        pharmacies.add(makePharmacy("p4", "Model Pharmacy", "Uttara Sector 7", "Sonargaon Janapath, Sector 7, Uttara", "DGDA-DHK-44120", "PCB-A-13245", 4.7, 720, "40 min", 40, "4.9 km", false, true));

        pendingPharmacies.add(makePharmacy("p5", "Shohag Medico", "Uttara Sector 11", "Garib-E-Newaz Ave, Sector 11, Uttara", "DGDA-DHK-60319", "PCB-A-21908", 4.6, 0, "35 min", 35, "5.4 km", true, false));
        pendingPharmacies.add(makePharmacy("p6", "Arogya Health Hub", "Banani 11", "Road 11, Block H, Banani, Dhaka", "DGDA-DHK-61402", "PCB-A-22411", 4.8, 0, "26 min", 26, "3.1 km", true, false));
    }

    private Pharmacy makePharmacy(String id, String name, String branch, String address, String dgda, String pcb,
                                  double rating, int reviews, String eta, int etaMins, String dist, boolean cold, boolean verified) {
        Pharmacy p = new Pharmacy();
        p.setId(id);
        p.setName(name);
        p.setBranch(branch);
        p.setAddress(address);
        p.setDgdaLicense(dgda);
        p.setPharmacistReg(pcb);
        p.setRating(rating);
        p.setReviewCount(reviews);
        p.setEta(eta);
        p.setEtaMinutes(etaMins);
        p.setDistance(dist);
        p.setDeliveryFee(40.0);
        p.setOperatingHours("Open 24 Hours");
        p.setVerified(verified);
        p.setOpen(verified);
        p.setColdChainCapable(cold);
        return p;
    }

    private void seedMedicines() {
        medicines.add(buildMed("m1", "Napa Extend Vial", "665mg · Bio-Vial", "Paracetamol Extended", "Beximco Pharma",
                "Daily Relief", "Extended-Release Vial", false, false, 4.9, 518, "vial", "emerald", "Bestseller",
                "BX-2609A", "2028-04", 46, true,
                "Sustained-release analgesic formulation sealed in UV-shielded botanical emerald pharmaceutical glass.",
                "Follow pack labeling or registered physician instructions. Store below 25°C.",
                Arrays.asList(new Medicine.PackOption("1 Vial (20)", 1.0), new Medicine.PackOption("Twin Pack", 1.9)),
                Arrays.asList(
                        new Medicine.VendorOffer("p1", 185, "25 min", "In stock · Mirpur 10", true),
                        new Medicine.VendorOffer("p2", 178, "32 min", "Lowest price", true),
                        new Medicine.VendorOffer("p3", 192, "28 min", "Express sealed", true)
                )));

        medicines.add(buildMed("m2", "Omega-3 & D3 Complex", "1000mg + 2000IU", "EPA/DHA + Cholecalciferol", "Incepta Pharma",
                "Daily Nutrition", "Softgel Capsule Jar", false, false, 4.9, 394, "jar", "ivory", "Bestseller",
                "IN-2611C", "2028-08", 18, true,
                "Molecularly distilled Omega-3 paired with high-bioavailability Vitamin D3 in a moisture-barrier jar.",
                "Take with a primary meal or as advised by your healthcare provider. Keep tightly capped.",
                Arrays.asList(new Medicine.PackOption("30 Softgels", 1.0), new Medicine.PackOption("60 Softgels", 1.88)),
                Arrays.asList(
                        new Medicine.VendorOffer("p1", 540, "25 min", "Fresh batch", true),
                        new Medicine.VendorOffer("p2", 520, "32 min", "Best price", true),
                        new Medicine.VendorOffer("p3", 550, "28 min", "24/7 dispatch", true)
                )));

        medicines.add(buildMed("m3", "Seclo 20mg GastroCare", "20mg MUPS", "Omeprazole BP", "Square Pharma",
                "Gastro Care", "Enteric Capsule Blister", true, false, 4.9, 672, "blister", "ivory", "Featured Rx",
                "SQ-2610M", "2027-11", 84, true,
                "Enteric-coated proton pump inhibitor capsules sealed in moisture-proof aluminum blisters. Dispensed via pharmacist review.",
                "Dispensed against a valid prescription or licensed pharmacist review. Swallow whole.",
                Arrays.asList(new Medicine.PackOption("10 Caps", 1.0), new Medicine.PackOption("30 Caps", 2.85), new Medicine.PackOption("Box (60)", 5.4)),
                Arrays.asList(
                        new Medicine.VendorOffer("p1", 72, "25 min", "Nearest branch", true),
                        new Medicine.VendorOffer("p2", 68, "32 min", "Lowest price", true),
                        new Medicine.VendorOffer("p3", 75, "28 min", "Verified stock", true),
                        new Medicine.VendorOffer("p4", 70, "40 min", "Uttara stock", true)
                )));

        medicines.add(buildMed("m4", "Vitamin D3 Oral Drops", "400 IU/ml · 30ml", "Cholecalciferol", "Renata Limited",
                "Vitamins", "Apothecary Dropper", false, true, 4.9, 281, "dropper", "emerald", "Cold-Chain",
                "RN-2608D", "2027-09", 9, false,
                "Calibrated oral Vitamin D3 elixir housed in dark emerald UV-filtering glass with precision pipette.",
                "Monitored 2°C–8°C thermal transit pack required. Use calibrated dropper as directed.",
                Arrays.asList(new Medicine.PackOption("30ml Dropper", 1.0), new Medicine.PackOption("Family Twin", 1.9)),
                Arrays.asList(
                        new Medicine.VendorOffer("p3", 360, "28 min", "2°C–8°C Cold Pack", true),
                        new Medicine.VendorOffer("p1", 370, "25 min", "Cold-chain ready", true),
                        new Medicine.VendorOffer("p2", 355, "32 min", "Best price", true)
                )));

        medicines.add(buildMed("m5", "Brodil Respira Inhaler", "100mcg · 200 Doses", "Salbutamol CFC-Free", "Square Pharma",
                "Devices", "Metered Dose Inhaler", true, false, 4.8, 315, "inhaler", "ivory", "Rx Certified",
                "SQ-2612R", "2028-02", 22, false,
                "Ergonomic CFC-free metered-dose respiratory inhaler with anodized pressurized canister and precision actuator.",
                "Shake before actuation. Pressurized canister; store away from direct heat.",
                Arrays.asList(new Medicine.PackOption("200 Puffs", 1.0), new Medicine.PackOption("2× Rescue Kit", 1.92)),
                Arrays.asList(
                        new Medicine.VendorOffer("p1", 165, "25 min", "Pharmacist verified", true),
                        new Medicine.VendorOffer("p3", 170, "28 min", "24/7 Gulshan", true),
                        new Medicine.VendorOffer("p4", 160, "40 min", "Best value", true)
                )));

        medicines.add(buildMed("m6", "Dermal Ceramide Serum", "5% Barrier · 30ml", "Ceramide NP + Niacinamide", "Radiant Dermacare",
                "Skin & Care", "Topical Glass Dropper", false, false, 4.9, 190, "dropper", "emerald", "Derm Verified",
                "RD-2607S", "2028-05", 28, false,
                "Fragrance-free dermatological barrier serum formulated in UV-shielded emerald glass.",
                "External use only. Patch test before routine application.",
                Arrays.asList(new Medicine.PackOption("30ml Bottle", 1.0), new Medicine.PackOption("50ml Pro", 1.55)),
                Arrays.asList(
                        new Medicine.VendorOffer("p1", 690, "25 min", "Mirpur 10 stock", true),
                        new Medicine.VendorOffer("p3", 675, "28 min", "Lowest price", true)
                )));

        medicines.add(buildMed("m7", "Sergel 20mg MUPS", "20mg · Blister", "Esomeprazole", "Healthcare Pharma",
                "Gastro Care", "Tablet Blister", true, false, 4.8, 412, "blister", "ivory", "Popular",
                "HP-2605G", "2027-12", 5, false,
                "Delayed-release gastro-protective formulation in foil blister packaging.",
                "Dispensed per prescription. Swallow intact with water.",
                Arrays.asList(new Medicine.PackOption("10 Tabs", 1.0), new Medicine.PackOption("30 Tabs", 2.9)),
                Arrays.asList(
                        new Medicine.VendorOffer("p1", 80, "25 min", "Low stock (5 left)", true),
                        new Medicine.VendorOffer("p2", 78, "32 min", "In stock", true)
                )));

        medicines.add(buildMed("m8", "Fexo 120mg Relief", "120mg · Film Coated", "Fexofenadine HCl", "Square Pharma",
                "Daily Relief", "Tablet Blister", false, false, 4.8, 298, "blister", "emerald", "Trending",
                "SQ-2604F", "2028-06", 0, false,
                "Non-drowsy second-generation antihistamine tablets in tamper-evident blister.",
                "Review manufacturer leaflet prior to use. Keep in dry place.",
                Arrays.asList(new Medicine.PackOption("10 Tabs", 1.0), new Medicine.PackOption("20 Tabs", 1.95)),
                Arrays.asList(
                        new Medicine.VendorOffer("p2", 95, "32 min", "Dhanmondi stock", true),
                        new Medicine.VendorOffer("p4", 92, "40 min", "Uttara stock", true)
                )));

        wishlistIds.add("m1");
        wishlistIds.add("m4");
        recentlyViewedIds.add("m1");
        recentlyViewedIds.add("m3");
    }

    private Medicine buildMed(String id, String name, String strength, String generic, String brand, String category, String form,
                              boolean rx, boolean cold, double rating, int reviews, String modelType, String labelTheme, String badge,
                              String batch, String expiry, int stock, boolean featured, String desc, String safety,
                              List<Medicine.PackOption> packs, List<Medicine.VendorOffer> offers) {
        Medicine m = new Medicine();
        m.setId(id);
        m.setName(name);
        m.setStrength(strength);
        m.setGenericName(generic);
        m.setBrand(brand);
        m.setCategory(category);
        m.setDosageForm(form);
        m.setRxRequired(rx);
        m.setColdChain(cold);
        m.setRating(rating);
        m.setReviewCount(reviews);
        m.setModelType(modelType);
        m.setLabelTheme(labelTheme);
        m.setBadge(badge);
        m.setBatchNo(batch);
        m.setExpiry(expiry);
        m.setStock(stock);
        m.setFeatured(featured);
        m.setDescription(desc);
        m.setUsageSafetyNote(safety);
        m.setPacks(packs);
        m.setOffers(offers);
        m.setPrice(m.getBestPrice());
        return m;
    }

    private void seedAddresses() {
        addresses.add(new DemoModels.DeliveryAddress("addr1", "Home", "Mirpur 10, Dhaka", "House 14, Road 6, Block B, Mirpur 10, Dhaka 1216", "+880 1712-449820"));
        addresses.add(new DemoModels.DeliveryAddress("addr2", "Office", "Dhanmondi 27, Dhaka", "Level 5, Satmasjid Road, Dhanmondi 27, Dhaka 1209", "+880 1712-449820"));
        addresses.add(new DemoModels.DeliveryAddress("addr3", "Family", "Gulshan 2, Dhaka", "Apt 4B, Road 71, Gulshan 2, Dhaka 1212", "+880 1819-332104"));
    }

    private void seedCouponsAndCampaigns() {
        coupons.add(new DemoModels.CouponItem("MEDI10", "10% Wellness Savings", "10% off subtotal on orders above ৳200", 10, 0, 200, true));
        coupons.add(new DemoModels.CouponItem("WELCOME50", "৳50 First Order", "Flat ৳50 off orders above ৳400", 0, 50, 400, true));
        coupons.add(new DemoModels.CouponItem("DHAKA25", "৳25 Express Rebate", "৳25 off Dhaka express delivery", 0, 25, 150, true));

        campaigns.add(new DemoModels.CampaignItem("c1", "25-MIN DHAKA EXPRESS", "Cold-Chain Verified", "2°C–8°C monitored thermal packs across Mirpur, Dhanmondi & Gulshan", "Vitamins"));
        campaigns.add(new DemoModels.CampaignItem("c2", "USE CODE: MEDI10", "10% Off Daily Essentials", "Save on verified supplements, skincare & OTC wellness packs", "Daily Nutrition"));
        campaigns.add(new DemoModels.CampaignItem("c3", "PHARMACIST DESK", "Rx Quote in Minutes", "Upload a prescription photo for multi-pharmacy availability & pricing", "Gastro Care"));
    }

    private void seedCart() {
        Medicine m1 = getMedicineById("m1");
        Medicine m4 = getMedicineById("m4");
        if (m1 != null) cartItems.add(new DemoModels.CartItem(m1, "p1", "Lazz Pharma · Mirpur 10", "1 Vial (20)", 185, 1));
        if (m4 != null) cartItems.add(new DemoModels.CartItem(m4, "p3", "Wellbeing Care · Gulshan 2", "30ml Dropper", 360, 1));
    }

    private void seedOrders() {
        Order o1 = new Order();
        o1.setId("GMB-9482");
        o1.setUserId("u_naim");
        o1.setCustomerName("Naim Hossain");
        o1.setCustomerArea("Mirpur 10, Dhaka");
        o1.setCustomerPhone("+880 1712-449820");
        o1.setPharmacyId("p1");
        o1.setPharmacyName("Lazz Pharma · Mirpur 10");
        o1.setStatus("Picked Up");
        o1.setRxStatus("Approved");
        o1.setColdChain(true);
        o1.setTempReading("4.2°C");
        o1.setPaymentMethod("bKash");
        o1.setOtp("4829");
        o1.setCreatedAt("Today, 01:34 AM");
        o1.setRiderName("Tanvir Ahmed");
        o1.setSubtotal(555);
        o1.setDeliveryFee(40);
        o1.setColdSurcharge(25);
        o1.setTotal(620);
        o1.setItems(Arrays.asList(
                new Order.OrderItem("m4", "Vitamin D3 Oral Drops", "30ml Dropper", 1, 370),
                new Order.OrderItem("m1", "Napa Extend Vial", "1 Vial (20)", 1, 185)
        ));
        orders.add(o1);

        Order o2 = new Order();
        o2.setId("GMB-9481");
        o2.setUserId("u_farhana");
        o2.setCustomerName("Farhana Rahman");
        o2.setCustomerArea("Dhanmondi 27, Dhaka");
        o2.setCustomerPhone("+880 1819-332104");
        o2.setPharmacyId("p2");
        o2.setPharmacyName("Tamanna Pharmacy · Dhanmondi 27");
        o2.setStatus("New Order");
        o2.setRxStatus("Approved");
        o2.setPaymentMethod("COD");
        o2.setOtp("7315");
        o2.setCreatedAt("Today, 01:41 AM");
        o2.setRiderName("Unassigned");
        o2.setSubtotal(714);
        o2.setDeliveryFee(40);
        o2.setDiscount(71);
        o2.setTotal(683);
        o2.setItems(Arrays.asList(
                new Order.OrderItem("m2", "Omega-3 & D3 Complex", "30 Softgels", 1, 520),
                new Order.OrderItem("m3", "Seclo 20mg GastroCare", "30 Caps", 1, 194)
        ));
        orders.add(o2);

        Order o3 = new Order();
        o3.setId("GMB-9471");
        o3.setUserId("u_naim");
        o3.setCustomerName("Naim Hossain");
        o3.setCustomerArea("Mirpur 10, Dhaka");
        o3.setCustomerPhone("+880 1712-449820");
        o3.setPharmacyId("p2");
        o3.setPharmacyName("Tamanna Pharmacy · Dhanmondi 27");
        o3.setStatus("Delivered");
        o3.setRxStatus("Not Required");
        o3.setPaymentMethod("Nagad");
        o3.setOtp("5192");
        o3.setCreatedAt("Yesterday, 08:15 PM");
        o3.setRiderName("Tanvir Ahmed");
        o3.setSubtotal(520);
        o3.setDeliveryFee(40);
        o3.setTotal(560);
        o3.setItems(Arrays.asList(new Order.OrderItem("m2", "Omega-3 & D3 Complex", "30 Softgels", 1, 520)));
        orders.add(o3);
    }

    private void seedPrescriptions() {
        DemoModels.DemoPrescription rx1 = new DemoModels.DemoPrescription(
                "RX-7041", "GMB-9479", "Mahmudul Hasan", "Gulshan 2, Dhaka", "p3", "Wellbeing Care · Gulshan 2",
                "Prof. Dr. Kamrul Islam", "BMDC-A-34812", "United Hospital, Gulshan", "High", 96, "Quoted", "Today, 01:46 AM"
        );
        rx1.lines.add(new DemoModels.DetectedLine("m3", "Seclo 20mg GastroCare", "1+0+1 Before Meal (14 Days)", 2, true, 75));
        rx1.lines.add(new DemoModels.DetectedLine("m5", "Brodil Respira Inhaler", "2 Puffs SOS", 1, true, 170));
        prescriptions.add(rx1);

        DemoModels.DemoPrescription rx2 = new DemoModels.DemoPrescription(
                "RX-7039", null, "Naim Hossain", "Mirpur 10, Dhaka", "p1", "Lazz Pharma · Mirpur 10",
                "Dr. Nusrat Jahan", "BMDC-A-51209", "Popular Diagnostic, Mirpur", "Urgent", 92, "Pending Review", "Today, 01:39 AM"
        );
        rx2.lines.add(new DemoModels.DetectedLine("m3", "Seclo 20mg GastroCare", "1+0+1 Before Meal", 1, true, 72));
        rx2.lines.add(new DemoModels.DetectedLine("m1", "Napa Extend Vial", "1+1+1 After Meal (5 Days)", 1, true, 185));
        prescriptions.add(rx2);
    }

    private void seedReviewsAndDisputes() {
        reviews.add(new DemoModels.ReviewItem("rev1", "p1", "Naim Hossain", 5.0, "Sealed emerald packaging and thermal pack arrived right on time in Mirpur 10.", "Yesterday", "Thank you for trusting Lazz Pharma!"));
        reviews.add(new DemoModels.ReviewItem("rev2", "p2", "Farhana Rahman", 4.8, "Genuine Square & Incepta batches with clear expiry stickers.", "2 days ago", ""));
        reviews.add(new DemoModels.ReviewItem("rev3", "p3", "Mahmudul Hasan", 4.9, "24/7 Gulshan dispatch verified my Rx in under 10 minutes.", "3 days ago", "Always here for Dhaka care."));

        disputes.add(new DemoModels.DisputeTicket("DSP-408", "GMB-9452", "Arifuzzaman Khan", "Tamanna Pharmacy", "Outer foil blister arrived slightly dented during courier transit.", 210, "Medium", "Open", "Yesterday, 9:14 PM"));
        disputes.add(new DemoModels.DisputeTicket("DSP-409", "GMB-9468", "Tasnim Chowdhury", "Model Pharmacy", "Delivery delayed 28 mins beyond Uttara express ETA.", 40, "Low", "Open", "Today, 11:20 AM"));
    }

    private void seedRidersAdminsAndAudit() {
        riders.add(new DemoModels.RiderApplicant("RIDER-713", "Jhuma (Tanvir Unit)", "+880 1712-345678", "Motorbike", "Dhaka Metro-Ha-45-7890", "Mirpur & Dhanmondi", "Verified", 4.9, 142));
        riders.add(new DemoModels.RiderApplicant("RIDER-728", "Kamrul Islam", "+880 1815-990211", "E-Bike", "Dhaka Metro-Ga-12-4091", "Gulshan 2 & Banani", "Pending KYC", 4.7, 0));
        riders.add(new DemoModels.RiderApplicant("RIDER-731", "Rashed Mia", "+880 1918-441205", "Motorbike", "Dhaka Metro-La-22-9102", "Uttara Sector 7", "Pending KYC", 4.8, 0));

        admins.add(new DemoModels.AdminAccount("ADM-01", "Rezuan Ahmed", "rezuan@getmedibd.com", "Operations Lead", "Dhaka North & South", true));
        admins.add(new DemoModels.AdminAccount("ADM-02", "Dr. Farzana Kabir", "farzana.pcb@getmedibd.com", "Lead Pharmacist Auditor", "All Dhaka Zones", true));
        admins.add(new DemoModels.AdminAccount("ADM-03", "Sabbir Mahmud", "sabbir.ops@getmedibd.com", "Dispute & COD Specialist", "Mirpur & Uttara", true));

        pharmacyStaff.add(new DemoModels.StaffMember("STF-1", "Md. Rakibul Hasan", "Lead Pharmacist (PCB-A-14920)", "+880 1711-223344", true));
        pharmacyStaff.add(new DemoModels.StaffMember("STF-2", "Taslima Akter", "Cold-Chain & Inventory Lead", "+880 1812-556677", true));

        auditLogs.add(new DemoModels.AuditEvent("AUD-104", "01:46:12", "Customer", "Mahmudul Hasan", "Submitted Rx #RX-7041 (Gulshan 2)"));
        auditLogs.add(new DemoModels.AuditEvent("AUD-103", "01:41:05", "Pharmacy", "Lazz Pharma Mirpur 10", "Marked Order #GMB-9482 Picked Up (4.2°C)"));
        auditLogs.add(new DemoModels.AuditEvent("AUD-102", "01:36:48", "Rider", "RIDER-713", "Verified pickup OTP for #GMB-9482"));
        auditLogs.add(new DemoModels.AuditEvent("AUD-101", "01:28:19", "SuperAdmin", "Asha (SuperAdmin)", "Confirmed 10% Commission & ৳40 Express Fee"));
    }

    private void seedNotifications() {
        notifications.add(new DemoModels.NotificationItem("n1", "Customer", "Order #GMB-9482 In Transit", "Tanvir Ahmed picked up your cold-chain parcel (4.2°C). Delivery OTP: 4829", "12 min ago", false));
        notifications.add(new DemoModels.NotificationItem("n2", "Customer", "Rx #RX-7041 Quoted", "Wellbeing Care quoted ৳320 for your uploaded prescription.", "28 min ago", false));
        notifications.add(new DemoModels.NotificationItem("n3", "Pharmacy", "New Order #GMB-9481", "Tamanna Pharmacy received an order from Farhana Rahman (৳683).", "18 min ago", false));
        notifications.add(new DemoModels.NotificationItem("n4", "Admin", "2 Pending Pharmacy KYC", "Shohag Medico & Arogya Health Hub awaiting DGDA verification.", "1 hr ago", false));
    }

    // --- Listeners ---
    public void addListener(@NonNull EcosystemListener l) {
        if (!listeners.contains(l)) listeners.add(l);
    }

    public void removeListener(@NonNull EcosystemListener l) {
        listeners.remove(l);
    }

    private void notifyUpdated() {
        for (EcosystemListener l : new ArrayList<>(listeners)) {
            l.onEcosystemUpdated();
        }
    }

    public void logAudit(@NonNull String portal, @NonNull String actor, @NonNull String action) {
        String ts = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date());
        auditLogs.add(0, new DemoModels.AuditEvent("AUD-" + (105 + auditLogs.size()), ts, portal, actor, action));
        SupabaseLiveSync.insertAuditEvent(appContext, portal, actor, action);
    }

    // --- Getters ---
    public User getCurrentCustomer() { return currentCustomer; }
    public boolean isGuestMode() { return guestMode; }
    public void setGuestMode(boolean guest) { this.guestMode = guest; }
    public List<User> getCustomers() { return customers; }
    public List<Pharmacy> getPharmacies() { return pharmacies; }
    public List<Pharmacy> getPendingPharmacies() { return pendingPharmacies; }
    public List<Medicine> getMedicines() { return medicines; }
    public List<DemoModels.CartItem> getCartItems() { return cartItems; }
    public List<DemoModels.CartItem> getSavedForLater() { return savedForLater; }
    public List<Order> getOrders() { return orders; }
    public List<DemoModels.DemoPrescription> getPrescriptions() { return prescriptions; }
    public List<DemoModels.DeliveryAddress> getAddresses() { return addresses; }
    public List<DemoModels.CouponItem> getCoupons() { return coupons; }
    public List<DemoModels.CampaignItem> getCampaigns() { return campaigns; }
    public List<DemoModels.NotificationItem> getNotifications() { return notifications; }
    public List<DemoModels.ReviewItem> getReviews() { return reviews; }
    public List<DemoModels.DisputeTicket> getDisputes() { return disputes; }
    public List<DemoModels.RiderApplicant> getRiders() { return riders; }
    public List<DemoModels.AdminAccount> getAdmins() { return admins; }
    public List<DemoModels.StaffMember> getPharmacyStaff() { return pharmacyStaff; }
    public List<DemoModels.AuditEvent> getAuditLogs() { return auditLogs; }
    public DemoModels.PlatformSettings getPlatformSettings() { return platformSettings; }
    public DemoModels.RbacPolicy getRbacPolicy() { return rbacPolicy; }
    public List<String> getRecentSearches() { return recentSearches; }
    public List<String> getDhakaZones() {
        return Arrays.asList("Mirpur 10, Dhaka", "Dhanmondi 27, Dhaka", "Gulshan 2, Dhaka", "Uttara Sector 7, Dhaka", "Banani 11, Dhaka");
    }
    public List<String> getCategories() {
        return Arrays.asList("All Medicines", "Daily Relief", "Daily Nutrition", "Gastro Care", "Vitamins", "Skin & Care", "Devices");
    }

    public String getSelectedArea() { return selectedArea; }
    public void setSelectedArea(@NonNull String area) {
        this.selectedArea = area;
        if (currentCustomer != null) currentCustomer.setDefaultArea(area);
        notifyUpdated();
    }

    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(@NonNull String lang) { this.preferredLanguage = lang; notifyUpdated(); }
    public String getPreferredPayment() { return preferredPayment; }
    public void setPreferredPayment(@NonNull String payment) { this.preferredPayment = payment; notifyUpdated(); }

    public String getActivePharmacyPortalId() { return activePharmacyPortalId; }
    public void setActivePharmacyPortalId(@NonNull String id) { this.activePharmacyPortalId = id; notifyUpdated(); }
    public Pharmacy getActivePharmacy() { return getPharmacyById(activePharmacyPortalId); }

    @Nullable
    public Pharmacy getPharmacyById(@Nullable String id) {
        for (Pharmacy p : pharmacies) {
            if (p.getId().equals(id)) return p;
        }
        for (Pharmacy p : pendingPharmacies) {
            if (p.getId().equals(id)) return p;
        }
        return pharmacies.isEmpty() ? null : pharmacies.get(0);
    }

    @Nullable
    public Medicine getMedicineById(@Nullable String id) {
        if (id == null) return null;
        for (Medicine m : medicines) {
            if (id.equals(m.getId())) return m;
        }
        return null;
    }

    public void recordRecentlyViewed(@NonNull String medId) {
        recentlyViewedIds.remove(medId);
        recentlyViewedIds.add(0, medId);
        if (recentlyViewedIds.size() > 8) recentlyViewedIds.remove(recentlyViewedIds.size() - 1);
    }

    public List<Medicine> getRecentlyViewedMedicines() {
        List<Medicine> out = new ArrayList<>();
        for (String id : recentlyViewedIds) {
            Medicine m = getMedicineById(id);
            if (m != null) out.add(m);
        }
        return out;
    }

    public List<Medicine> getWishlistMedicines() {
        List<Medicine> out = new ArrayList<>();
        for (String id : wishlistIds) {
            Medicine m = getMedicineById(id);
            if (m != null) out.add(m);
        }
        return out;
    }

    public boolean isWishlisted(@NonNull String medId) { return wishlistIds.contains(medId); }

    public boolean toggleWishlist(@NonNull String medId) {
        boolean nowFav;
        if (wishlistIds.contains(medId)) {
            wishlistIds.remove(medId);
            nowFav = false;
        } else {
            wishlistIds.add(medId);
            nowFav = true;
        }
        notifyUpdated();
        return nowFav;
    }

    public void addRecentSearch(@NonNull String q) {
        String s = q.trim();
        if (s.isEmpty()) return;
        recentSearches.remove(s);
        recentSearches.add(0, s);
        if (recentSearches.size() > 6) recentSearches.remove(recentSearches.size() - 1);
    }

    @Nullable
    public DemoModels.DeliveryAddress getSelectedAddress() {
        for (DemoModels.DeliveryAddress a : addresses) {
            if (a.id.equals(selectedAddressId)) return a;
        }
        return addresses.isEmpty() ? null : addresses.get(0);
    }

    public void setSelectedAddressId(@NonNull String id) {
        this.selectedAddressId = id;
        DemoModels.DeliveryAddress a = getSelectedAddress();
        if (a != null) setSelectedArea(a.area);
    }

    public void addAddress(@NonNull String label, @NonNull String area, @NonNull String full, @NonNull String phone) {
        String id = "addr_" + (System.currentTimeMillis() % 1000000L);
        DemoModels.DeliveryAddress addr = new DemoModels.DeliveryAddress(id, label, area, full, phone);
        addresses.add(0, addr);
        SupabaseLiveSync.persistAddress(appContext, addr);
        setSelectedAddressId(id);
    }

    public void updateAddress(@NonNull String id, @NonNull String label, @NonNull String area, @NonNull String full, @NonNull String phone) {
        for (DemoModels.DeliveryAddress a : addresses) {
            if (a.id.equals(id)) {
                a.label = label;
                a.area = area;
                a.fullAddress = full;
                a.phone = phone;
                if (id.equals(selectedAddressId)) selectedArea = area;
                SupabaseLiveSync.persistAddress(appContext, a);
                notifyUpdated();
                return;
            }
        }
    }

    // --- Cart & Checkout ---
    public void addToCart(@NonNull Medicine med, @NonNull String pharmacyId, @NonNull String packLabel, double unitPrice, int qty) {
        Pharmacy ph = getPharmacyById(pharmacyId);
        String phName = ph != null ? ph.getName() + " · " + ph.getBranch() : "Verified Pharmacy";
        for (DemoModels.CartItem ci : cartItems) {
            if (ci.medicine.getId().equals(med.getId()) && ci.pharmacyId.equals(pharmacyId) && ci.packLabel.equals(packLabel)) {
                ci.quantity += qty;
                notifyUpdated();
                return;
            }
        }
        cartItems.add(new DemoModels.CartItem(med, pharmacyId, phName, packLabel, unitPrice, qty));
        notifyUpdated();
    }

    public void updateCartQuantity(@NonNull DemoModels.CartItem item, int qty) {
        if (qty <= 0) cartItems.remove(item);
        else item.quantity = qty;
        notifyUpdated();
    }

    public void moveCartItemToSaved(@NonNull DemoModels.CartItem item) {
        cartItems.remove(item);
        savedForLater.add(item);
        notifyUpdated();
    }

    public void moveSavedToCart(@NonNull DemoModels.CartItem item) {
        savedForLater.remove(item);
        addToCart(item.medicine, item.pharmacyId, item.packLabel, item.unitPrice, item.quantity);
    }

    public Map<String, List<DemoModels.CartItem>> getCartGroupedByVendor() {
        Map<String, List<DemoModels.CartItem>> map = new LinkedHashMap<>();
        for (DemoModels.CartItem ci : cartItems) {
            List<DemoModels.CartItem> list = map.get(ci.pharmacyId);
            if (list == null) {
                list = new ArrayList<>();
                map.put(ci.pharmacyId, list);
            }
            list.add(ci);
        }
        return map;
    }

    public int getCartTotalCount() {
        int sum = 0;
        for (DemoModels.CartItem ci : cartItems) sum += ci.quantity;
        return sum;
    }

    public double getCartSubtotal() {
        double sum = 0;
        for (DemoModels.CartItem ci : cartItems) sum += ci.getLineTotal();
        return sum;
    }

    public double getCartDeliveryFee(boolean urgent) {
        int vendors = getCartGroupedByVendor().size();
        if (vendors == 0) return 0;
        return vendors * (platformSettings.expressDeliveryFee + (urgent ? 20.0 : 0.0));
    }

    public double getCartColdChainFee() {
        if (!platformSettings.coldChainRouting) return 0;
        for (DemoModels.CartItem ci : cartItems) {
            if (ci.medicine.isColdChain()) return platformSettings.coldChainSurcharge;
        }
        return 0;
    }

    public String getAppliedCouponCode() { return appliedCouponCode; }

    public boolean applyCoupon(@NonNull String code) {
        String clean = code.trim().toUpperCase(Locale.US);
        double sub = getCartSubtotal();
        for (DemoModels.CouponItem c : coupons) {
            if (c.active && c.code.equals(clean) && sub >= c.minOrder) {
                appliedCouponCode = c.code;
                notifyUpdated();
                return true;
            }
        }
        return false;
    }

    public void clearCoupon() {
        appliedCouponCode = "";
        notifyUpdated();
    }

    public double getCartDiscount() {
        if (appliedCouponCode.isEmpty()) return 0;
        double sub = getCartSubtotal();
        for (DemoModels.CouponItem c : coupons) {
            if (c.code.equals(appliedCouponCode)) {
                if (c.discountPercent > 0) return Math.round(sub * (c.discountPercent / 100.0));
                return c.flatDiscount;
            }
        }
        return 0;
    }

    public double getCartGrandTotal(boolean urgent) {
        return Math.max(0, getCartSubtotal() + getCartDeliveryFee(urgent) + getCartColdChainFee() - getCartDiscount());
    }

    @NonNull
    public Order placeDemoOrder(@NonNull String paymentMethod, boolean urgent, @NonNull String slotLabel, @NonNull String statusOverride) {
        Order o = new Order();
        String id = "GMB-" + (9483 + orders.size());
        o.setId(id);
        o.setUserId(currentCustomer.getId());
        o.setCustomerName(currentCustomer.getName());
        o.setCustomerArea(selectedArea);
        o.setCustomerPhone(currentCustomer.getPhone());

        boolean hasRx = false;
        boolean hasCold = false;
        String phId = "p1";
        String phName = "Lazz Pharma · Mirpur 10";
        if (!cartItems.isEmpty()) {
            phId = cartItems.get(0).pharmacyId;
            phName = cartItems.get(0).pharmacyName;
        }
        List<Order.OrderItem> items = new ArrayList<>();
        for (DemoModels.CartItem ci : cartItems) {
            if (ci.medicine.isRxRequired()) hasRx = true;
            if (ci.medicine.isColdChain()) hasCold = true;
            items.add(new Order.OrderItem(ci.medicine.getId(), ci.medicine.getName(), ci.packLabel, ci.quantity, ci.unitPrice));
        }

        o.setPharmacyId(phId);
        o.setPharmacyName(phName);
        o.setStatus(!statusOverride.isEmpty() ? statusOverride : (hasRx ? "Pending Rx" : "New Order"));
        o.setRxStatus(hasRx ? "Pending Review" : "Not Required");
        o.setColdChain(hasCold);
        o.setTempReading(hasCold ? "4.1°C" : "21.5°C");
        o.setPaymentMethod(paymentMethod);
        o.setOtp(String.valueOf(1000 + new Random().nextInt(9000)));
        o.setCreatedAt("Just now · " + slotLabel);
        o.setRiderName("Unassigned");
        o.setSubtotal(getCartSubtotal());
        o.setDeliveryFee(getCartDeliveryFee(urgent));
        o.setColdSurcharge(getCartColdChainFee());
        o.setDiscount(getCartDiscount());
        o.setTotal(getCartGrandTotal(urgent));
        o.setItems(items);

        orders.add(0, o);
        cartItems.clear();
        appliedCouponCode = "";
        SupabaseLiveSync.persistOrder(appContext, o);
        logAudit("Customer", currentCustomer.getName(), "Placed Order #" + id + " (৳" + Math.round(o.getTotal()) + " via " + paymentMethod + ")");
        notifications.add(0, new DemoModels.NotificationItem("n" + (notifications.size() + 1), "Pharmacy",
                "New Order #" + id, phName + " received a new order (৳" + Math.round(o.getTotal()) + ")", "Just now", false));
        notifyUpdated();
        return o;
    }

    // --- Cross-Portal Order Lifecycle & Rider Bridge ---
    public void updateOrderStatus(@NonNull String orderId, @NonNull String nextStatus, @NonNull String portalActor) {
        for (Order o : orders) {
            if (orderId.equals(o.getId())) {
                o.setStatus(nextStatus);
                if ("Ready for Rider".equals(nextStatus)) {
                    pushOrderToRiderQueue(o);
                } else if ("Delivered".equals(nextStatus)) {
                    o.setRiderName("Tanvir Ahmed (RIDER-713)");
                }
                SupabaseLiveSync.patchOrderStatus(appContext, orderId, nextStatus, o.getRiderName());
                logAudit("Pharmacy", portalActor, "Updated Order #" + orderId + " → " + nextStatus);
                notifications.add(0, new DemoModels.NotificationItem("n" + (notifications.size() + 1), "Customer",
                        "Order #" + orderId + " " + nextStatus, "Updated by " + portalActor, "Just now", false));
                notifyUpdated();
                return;
            }
        }
    }

    private void pushOrderToRiderQueue(@NonNull Order o) {
        RiderRepository riderRepo = RiderRepository.getInstance();
        for (Delivery existing : riderRepo.getAvailableRequests()) {
            if (o.getId().equals(existing.getOrderId())) return;
        }
        boolean cod = "COD".equalsIgnoreCase(o.getPaymentMethod());
        Delivery d = new Delivery(
                "DEL-" + o.getId().replace("GMB-", ""),
                o.getId(),
                o.getPharmacyName(),
                o.getCustomerName(),
                o.getCustomerArea(),
                o.getDeliveryFee() > 0 ? o.getDeliveryFee() : 50.0,
                cod ? o.getTotal() : 0.0,
                cod
        );
        d.setPharmacyAddress(o.getPharmacyName() + ", Dhaka");
        d.setPharmacyPhone("+880 1819-112233");
        d.setCustomerPhone(o.getCustomerPhone());
        d.setDistanceKm(2.1);
        d.setPickupOtp("3812");
        d.setDeliveryOtp(o.getOtp());
        d.setMedicinesSummary(o.getItems().size() + " verified items");
        riderRepo.getAvailableRequests().add(0, d);
        SupabaseLiveSync.upsertDelivery(appContext, d, o.getPharmacyId());
    }

    public void syncFromRiderStatus(@NonNull String orderId, @NonNull String customerOrderStatus) {
        for (Order o : orders) {
            if (orderId.equals(o.getId())) {
                o.setStatus(customerOrderStatus);
                o.setRiderName("Jhuma (RIDER-713)");
                SupabaseLiveSync.patchOrderStatus(appContext, orderId, customerOrderStatus, o.getRiderName());
                logAudit("Rider", "RIDER-713", "Order #" + orderId + " → " + customerOrderStatus);
                notifyUpdated();
                return;
            }
        }
    }

    // --- Prescription Flow ---
    @NonNull
    public DemoModels.DemoPrescription submitSimulatedPrescription(@NonNull String pharmacyId, @NonNull List<DemoModels.DetectedLine> selectedLines) {
        Pharmacy ph = getPharmacyById(pharmacyId);
        String phName = ph != null ? ph.getName() + " · " + ph.getBranch() : "Lazz Pharma";
        String rxId = "RX-" + (7045 + prescriptions.size());
        DemoModels.DemoPrescription rx = new DemoModels.DemoPrescription(
                rxId, null, currentCustomer.getName(), selectedArea, pharmacyId, phName,
                "Prof. Dr. Ashraf Hossain", "BMDC-A-39118", "Dhaka Medical College Hospital",
                "High", 96, "Pending Review", "Just now"
        );
        rx.lines.addAll(selectedLines);
        prescriptions.add(0, rx);
        SupabaseLiveSync.persistPrescription(appContext, rx);
        logAudit("Customer", currentCustomer.getName(), "Submitted Rx #" + rxId + " to " + phName);
        notifications.add(0, new DemoModels.NotificationItem("n" + (notifications.size() + 1), "Pharmacy",
                "New Rx #" + rxId, "Awaiting pharmacist availability check & quotation.", "Just now", false));
        notifyUpdated();
        return rx;
    }

    public void reviewPrescription(@NonNull String rxId, @NonNull String decision, @NonNull String notes) {
        for (DemoModels.DemoPrescription rx : prescriptions) {
            if (rxId.equals(rx.id)) {
                rx.status = decision;
                rx.clinicalNotes = notes;
                SupabaseLiveSync.patchPrescription(appContext, rxId, decision, notes);
                logAudit("Pharmacy", rx.pharmacyName, decision + " Prescription #" + rxId);
                notifications.add(0, new DemoModels.NotificationItem("n" + (notifications.size() + 1), "Customer",
                        "Prescription #" + rxId + " " + decision, "Open Prescription History to review.", "Just now", false));
                notifyUpdated();
                return;
            }
        }
    }

    // --- Pharmacy Inventory & Admin/SuperAdmin Mutations ---
    public void adjustMedicineStock(@NonNull String medId, int delta) {
        Medicine m = getMedicineById(medId);
        if (m != null) {
            int next = Math.max(0, m.getStock() + delta);
            m.setStock(next);
            SupabaseLiveSync.patchMedicineStock(appContext, medId, next);
            notifyUpdated();
        }
    }

    public void addDemoMedicineToCatalog(@NonNull String name, @NonNull String generic, @NonNull String strength,
                                         @NonNull String category, double price, int stock, @NonNull String batch) {
        Medicine m = buildMed(
                "m" + (medicines.size() + 1),
                name, strength, generic, "GetMediBD Partner", category, "Blister / Vial",
                false, false, 4.9, 1, "vial", "emerald", "New SKU", batch, "2028-10", stock, false,
                "Verified partner catalog SKU.", "Standard storage below 25°C.",
                Arrays.asList(new Medicine.PackOption("Standard Pack", 1.0)),
                Arrays.asList(new Medicine.VendorOffer(activePharmacyPortalId, price, "25 min", "Direct branch stock", stock > 0))
        );
        medicines.add(0, m);
        SupabaseLiveSync.persistMedicine(appContext, m);
        logAudit("Pharmacy", getActivePharmacy().getName(), "Added SKU " + name + " (৳" + Math.round(price) + ")");
        notifyUpdated();
    }

    public void approveOrRejectPharmacy(@NonNull Pharmacy p, boolean approve) {
        pendingPharmacies.remove(p);
        if (approve) {
            p.setVerified(true);
            p.setOpen(true);
            if (!pharmacies.contains(p)) pharmacies.add(p);
        }
        SupabaseLiveSync.patchPharmacy(appContext, p.getId(), approve, approve, approve ? "Verified" : "Rejected");
        logAudit("Admin", "Rezuan (Admin)", (approve ? "Approved KYC: " : "Rejected KYC: ") + p.getName());
        notifyUpdated();
    }

    public void setPharmacySuspended(@NonNull Pharmacy p, boolean suspend) {
        p.setOpen(!suspend);
        p.setVerified(!suspend);
        SupabaseLiveSync.patchPharmacy(appContext, p.getId(), !suspend, !suspend, suspend ? "Suspended" : "Verified");
        logAudit("Admin", "Rezuan (Admin)", (suspend ? "Suspended " : "Reinstated ") + p.getName());
        notifyUpdated();
    }

    public void updateRiderStatus(@NonNull DemoModels.RiderApplicant r, @NonNull String nextStatus) {
        r.status = nextStatus;
        SupabaseLiveSync.patchRiderStatus(appContext, r.id, nextStatus);
        logAudit("Admin", "Rezuan (Admin)", "Rider " + r.name + " → " + nextStatus);
        notifyUpdated();
    }

    public void resolveDispute(@NonNull DemoModels.DisputeTicket t, @NonNull String resolution) {
        t.status = resolution;
        SupabaseLiveSync.patchTicketStatus(appContext, t.id, resolution);
        logAudit("Admin", "Rezuan (Admin)", "Dispute #" + t.id + " → " + resolution);
        notifyUpdated();
    }

    public void addReview(@NonNull String targetId, double rating, @NonNull String comment) {
        DemoModels.ReviewItem item = new DemoModels.ReviewItem("rev_" + (System.currentTimeMillis() % 1000000L), targetId, currentCustomer.getName(), rating, comment, "Just now", "");
        reviews.add(0, item);
        SupabaseLiveSync.insertReview(appContext, item);
        notifyUpdated();
    }

    public void savePlatformSettingsChange() {
        SupabaseLiveSync.patchPlatformSettings(appContext, platformSettings);
        notifyUpdated();
    }

    public void notifyExternalChange() {
        notifyUpdated();
    }

    /**
     * Clears private user/cart/draft session state on logout or account switch
     * so no account inherits another account's private UI state.
     */
    public void clearPrivateSessionState(boolean preserveGuestCart) {
        appliedCouponCode = "";
        guestMode = false;
        if (!preserveGuestCart) {
            cartItems.clear();
            savedForLater.clear();
        }
        if (AppRuntimeConfig.isProductionMode()) {
            pendingPharmacies.clear();
            orders.clear();
            prescriptions.clear();
            addresses.clear();
            notifications.clear();
            disputes.clear();
            riders.clear();
            admins.clear();
            pharmacyStaff.clear();
            auditLogs.clear();
            customers.clear();
            com.getmedbd.portals.rider.data.RiderRepository.getInstance().clearForProductionSession();
        }
        refreshFromRemote(true);
        notifyUpdated();
    }
}
