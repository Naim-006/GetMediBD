package com.getmedbd.portals.admin.data;

import androidx.annotation.NonNull;

/**
 * Singleton Service Locator providing shared Admin Portal repository instances across all 8 tabs.
 * Ensures in-session updates reflect immediately in {@code ReportsFragment} and allows swapping
 * to Supabase Retrofit implementations in one place.
 */
public final class AdminRepositoryProvider {

    private static volatile AdminRepositoryProvider instance;

    private final AdminOrderRepository orderRepository;
    private final AdminPharmacyRepository pharmacyRepository;
    private final AdminPrescriptionRepository prescriptionRepository;
    private final AdminUserRepository userRepository;
    private final AdminMedicineRepository medicineRepository;
    private final AdminCategoryRepository categoryRepository;
    private final AdminPaymentRepository paymentRepository;
    private final AdminComplaintRepository complaintRepository;

    private AdminRepositoryProvider() {
        this.orderRepository = new LocalAdminOrderRepository();
        this.pharmacyRepository = new LocalAdminPharmacyRepository();
        this.prescriptionRepository = new LocalAdminPrescriptionRepository();
        this.userRepository = new LocalAdminUserRepository();
        this.medicineRepository = new LocalAdminMedicineRepository();
        this.categoryRepository = new LocalAdminCategoryRepository();
        this.paymentRepository = new LocalAdminPaymentRepository();
        this.complaintRepository = new LocalAdminComplaintRepository();
    }

    @NonNull
    public static AdminRepositoryProvider getInstance() {
        if (instance == null) {
            synchronized (AdminRepositoryProvider.class) {
                if (instance == null) {
                    instance = new AdminRepositoryProvider();
                }
            }
        }
        return instance;
    }

    @NonNull
    public AdminOrderRepository getOrderRepository() {
        return orderRepository;
    }

    @NonNull
    public AdminPharmacyRepository getPharmacyRepository() {
        return pharmacyRepository;
    }

    @NonNull
    public AdminPrescriptionRepository getPrescriptionRepository() {
        return prescriptionRepository;
    }

    @NonNull
    public AdminUserRepository getUserRepository() {
        return userRepository;
    }

    @NonNull
    public AdminMedicineRepository getMedicineRepository() {
        return medicineRepository;
    }

    @NonNull
    public AdminCategoryRepository getCategoryRepository() {
        return categoryRepository;
    }

    @NonNull
    public AdminPaymentRepository getPaymentRepository() {
        return paymentRepository;
    }

    @NonNull
    public AdminComplaintRepository getComplaintRepository() {
        return complaintRepository;
    }
}
