package com.getmedbd.db.remote.repository;

import android.content.Context;
import androidx.annotation.NonNull;
import com.getmedbd.core.contracts.CatalogContract;
import com.getmedbd.core.contracts.CartContract;
import com.getmedbd.core.contracts.DeliveryContract;
import com.getmedbd.core.contracts.GovernanceContract;
import com.getmedbd.core.contracts.OrderContract;
import com.getmedbd.core.contracts.PaymentContract;
import com.getmedbd.core.contracts.PrescriptionContract;
import com.getmedbd.core.contracts.StorageContract;

/**
 * Centralized Repository Provider returning real Supabase-backed contract implementations.
 * Keeps UI screens cleanly decoupled from transport details and separate from DemoEcosystemRepository.
 */
public final class RepositoryProvider {

    private RepositoryProvider() {}

    @NonNull
    public static CatalogContract catalog(@NonNull Context context) {
        return new SupabaseCatalogRepository(context);
    }

    @NonNull
    public static OrderContract orders(@NonNull Context context) {
        return new SupabaseOrderRepository(context);
    }

    @NonNull
    public static DeliveryContract deliveries(@NonNull Context context) {
        return new SupabaseDeliveryRepository(context);
    }

    @NonNull
    public static PrescriptionContract prescriptions(@NonNull Context context) {
        return new SupabasePrescriptionRepository(context);
    }

    @NonNull
    public static GovernanceContract governance(@NonNull Context context) {
        return new SupabaseGovernanceRepository(context);
    }

    @NonNull
    public static StorageContract storage(@NonNull Context context) {
        return new SupabaseStorageRepository(context);
    }

    @NonNull
    public static PaymentContract payments(@NonNull Context context) {
        return new SupabasePaymentRepository(context);
    }

    @NonNull
    public static CartContract cart(@NonNull Context context) {
        return new SupabaseCartRepository(context);
    }
}
