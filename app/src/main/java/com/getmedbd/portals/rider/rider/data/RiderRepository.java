package com.getmedbd.portals.rider.data;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.core.contracts.AppRuntimeConfig;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.Delivery;
import com.getmedbd.db.models.Rider;
import com.getmedbd.db.remote.supabase.SupabaseLiveSync;

import java.util.ArrayList;
import java.util.List;

/**
 * Repository providing simulated and remote data for the Rider & Delivery portal
 * Responsible: Jhuma (252-15-713)
 */
public class RiderRepository {
    private static RiderRepository instance;

    private Rider currentRider;
    private Delivery activeDelivery;
    private final List<Delivery> availableRequests = new ArrayList<>();
    private final List<Delivery> completedTrips = new ArrayList<>();
    @Nullable
    private Context appContext;

    public void attachContext(@Nullable Context context) {
        if (context != null) {
            this.appContext = context.getApplicationContext();
        }
    }

    public void applyRemoteDeliveries(@NonNull List<Delivery> remoteDeliveries, @Nullable String riderId) {
        availableRequests.clear();
        completedTrips.clear();
        activeDelivery = null;
        for (Delivery d : remoteDeliveries) {
            String st = d.getStatus();
            if ("AVAILABLE".equalsIgnoreCase(st)) {
                availableRequests.add(d);
            } else if (Delivery.STATUS_DELIVERED.equalsIgnoreCase(st)) {
                completedTrips.add(d);
            } else if (Delivery.STATUS_ASSIGNED.equalsIgnoreCase(st)
                    || Delivery.STATUS_PICKED_UP.equalsIgnoreCase(st)
                    || Delivery.STATUS_IN_TRANSIT.equalsIgnoreCase(st)) {
                if (activeDelivery == null || (riderId != null && riderId.equals(d.getRiderId()))) {
                    activeDelivery = d;
                }
            }
        }
    }

    public static synchronized RiderRepository getInstance() {
        if (instance == null) {
            instance = new RiderRepository();
        }
        return instance;
    }

    private RiderRepository() {
        currentRider = new Rider("", "Rider", "", "Motorbike", "");
        if (AppRuntimeConfig.isDemoMode()) {
            initDefaultRider();
            initSampleDeliveries();
        }
    }

    public synchronized void resetForDemoTest() {
        availableRequests.clear();
        completedTrips.clear();
        activeDelivery = null;
        initDefaultRider();
        initSampleDeliveries();
    }

    public synchronized void clearForProductionSession() {
        availableRequests.clear();
        completedTrips.clear();
        activeDelivery = null;
        currentRider = new Rider("", "Rider", "", "Motorbike", "");
    }

    public void bindAuthenticatedRider(@NonNull String riderId, @NonNull String name, @NonNull String phone) {
        if (currentRider == null) {
            currentRider = new Rider(riderId, name, phone, "Motorbike", "");
        } else {
            currentRider.setId(riderId);
            currentRider.setName(name);
            currentRider.setPhone(phone);
        }
    }

    private void initDefaultRider() {
        currentRider = new Rider("RIDER-713", "Jhuma", "+880 1712-345678", "Motorbike", "Dhaka Metro-Ha-45-7890");
        currentRider.setEmail("jhuma.rider@getmedbd.com");
        currentRider.setNidNumber("19982692015000713");
        currentRider.setDrivingLicenseNumber("DL-DH-2024-00812");
        currentRider.setVerificationStatus("VERIFIED");
        currentRider.setAvailable(true);
        currentRider.setRating(4.9);
        currentRider.setTotalDeliveries(142);
        currentRider.setTodayEarnings(480.00);
        currentRider.setTotalEarnings(18450.00);
        currentRider.setCodCashInHand(1420.00);
        currentRider.setCurrentLatitude(23.7508);
        currentRider.setCurrentLongitude(90.3934);
    }

    private void initSampleDeliveries() {
        // Active in-progress delivery
        activeDelivery = new Delivery(
                "DEL-8801",
                "ORD-90214",
                "Lazz Pharma (Farmgate)",
                "Rahim Chowdhury",
                "House 24, Road 5, Dhanmondi, Dhaka",
                60.00,
                420.00,
                true // COD
        );
        activeDelivery.setPharmacyPhone("+880 1819-112233");
        activeDelivery.setPharmacyAddress("Farmgate, Ananda Cinema Hall Road, Dhaka");
        activeDelivery.setPharmacyLatitude(23.7570);
        activeDelivery.setPharmacyLongitude(90.3890);
        activeDelivery.setCustomerPhone("+880 1711-998877");
        activeDelivery.setCustomerLatitude(23.7461);
        activeDelivery.setCustomerLongitude(90.3742);
        activeDelivery.setMedicinesSummary("Napa Extra 500mg (2 Strips), Seclo 20mg (1 Box)");
        activeDelivery.setDistanceKm(2.3);
        activeDelivery.setPickupOtp("3812");
        activeDelivery.setDeliveryOtp("7549");
        activeDelivery.setStatus(Delivery.STATUS_ASSIGNED);
        activeDelivery.setAssignedTime("10:15 AM");

        // Available new requests in the area
        Delivery req1 = new Delivery(
                "DEL-8802",
                "ORD-90218",
                "Tamanna Pharmacy (Dhanmondi)",
                "Nusrat Jahan",
                "Sector 4, Uttara, Dhaka",
                120.00,
                0.00,
                false // Pre-paid
        );
        req1.setDistanceKm(4.8);
        req1.setMedicinesSummary("Sergel 20mg, Fexo 120mg");
        availableRequests.add(req1);

        Delivery req2 = new Delivery(
                "DEL-8803",
                "ORD-90225",
                "Care Pharmacy (Panthapath)",
                "Kamrul Hasan",
                "Green Road, Dhaka",
                50.00,
                850.00,
                true // COD
        );
        req2.setDistanceKm(1.2);
        req2.setMedicinesSummary("Insulin Glargine, Accu-Chek Test Strips");
        availableRequests.add(req2);

        // Completed history trips
        Delivery past1 = new Delivery("DEL-8790", "ORD-90112", "Lazz Pharma (Farmgate)", "Tanvir Ahmed", "Tejgaon, Dhaka", 60.00, 310.00, true);
        past1.setStatus(Delivery.STATUS_DELIVERED);
        past1.setDeliveredTime("Yesterday, 04:30 PM");
        completedTrips.add(past1);

        Delivery past2 = new Delivery("DEL-8785", "ORD-90098", "Popular Medicine (Mirpur)", "Sharmin Akter", "Kallayanpur, Dhaka", 80.00, 0.00, false);
        past2.setStatus(Delivery.STATUS_DELIVERED);
        past2.setDeliveredTime("Yesterday, 01:15 PM");
        completedTrips.add(past2);

        Delivery past3 = new Delivery("DEL-8772", "ORD-89945", "Al-Madina Pharmacy", "Arif Hossain", "Mohammadpur, Dhaka", 70.00, 520.00, true);
        past3.setStatus(Delivery.STATUS_DELIVERED);
        past3.setDeliveredTime("Nov 10, 06:45 PM");
        completedTrips.add(past3);
    }

    public Rider getCurrentRider() {
        return currentRider;
    }

    public void setAvailability(boolean available) {
        if (currentRider != null) {
            currentRider.setAvailable(available);
        }
    }

    public Delivery getActiveDelivery() {
        return activeDelivery;
    }

    public void setActiveDelivery(Delivery delivery) {
        this.activeDelivery = delivery;
    }

    public List<Delivery> getAvailableRequests() {
        return availableRequests;
    }

    public List<Delivery> getCompletedTrips() {
        return completedTrips;
    }

    public boolean acceptRequest(Delivery delivery) {
        availableRequests.remove(delivery);
        if (currentRider != null && (delivery.getRiderId() == null || delivery.getRiderId().isEmpty())) {
            delivery.setRiderId(currentRider.getId());
        }
        delivery.setStatus(Delivery.STATUS_ASSIGNED);
        delivery.setAssignedTime("Just now");
        this.activeDelivery = delivery;
        SupabaseLiveSync.patchDeliveryState(appContext, delivery);
        DemoEcosystemRepository.getInstance().syncFromRiderStatus(delivery.getOrderId(), "Rider Assigned");
        return true;
    }

    public void rejectRequest(Delivery delivery) {
        availableRequests.remove(delivery);
    }

    public boolean verifyPickup(String inputOtp) {
        if (activeDelivery == null) return false;
        boolean matches = inputOtp != null && (inputOtp.equals(activeDelivery.getPickupOtp())
                || (AppRuntimeConfig.isDemoMode() && inputOtp.equals("1234")));
        if (matches) {
            activeDelivery.setStatus(Delivery.STATUS_PICKED_UP);
            activeDelivery.setPickedUpTime("Just now");
            SupabaseLiveSync.patchDeliveryState(appContext, activeDelivery);
            DemoEcosystemRepository.getInstance().syncFromRiderStatus(activeDelivery.getOrderId(), "Picked Up");
            return true;
        }
        return false;
    }

    public void startTransit() {
        if (activeDelivery != null) {
            activeDelivery.setStatus(Delivery.STATUS_IN_TRANSIT);
            SupabaseLiveSync.patchDeliveryState(appContext, activeDelivery);
            DemoEcosystemRepository.getInstance().syncFromRiderStatus(activeDelivery.getOrderId(), "Picked Up");
        }
    }

    public boolean completeDelivery(String inputDeliveryOtp, String photoUri) {
        if (activeDelivery == null) return false;
        boolean matches = inputDeliveryOtp != null && (inputDeliveryOtp.equals(activeDelivery.getDeliveryOtp())
                || (AppRuntimeConfig.isDemoMode() && inputDeliveryOtp.equals("1234")));
        if (matches) {
            activeDelivery.setStatus(Delivery.STATUS_DELIVERED);
            activeDelivery.setDeliveredTime("Just now");
            activeDelivery.setProofPhotoUri(photoUri);

            // Update financial earnings & COD
            currentRider.setTodayEarnings(currentRider.getTodayEarnings() + activeDelivery.getDeliveryFee());
            currentRider.setTotalEarnings(currentRider.getTotalEarnings() + activeDelivery.getDeliveryFee());
            currentRider.setTotalDeliveries(currentRider.getTotalDeliveries() + 1);
            if (activeDelivery.isCod()) {
                currentRider.setCodCashInHand(currentRider.getCodCashInHand() + activeDelivery.getCodAmount());
            }

            SupabaseLiveSync.patchDeliveryState(appContext, activeDelivery);

            // Move to completed trips
            String orderId = activeDelivery.getOrderId();
            completedTrips.add(0, activeDelivery);
            activeDelivery = null;
            DemoEcosystemRepository.getInstance().syncFromRiderStatus(orderId, "Delivered");
            return true;
        }
        return false;
    }
}
