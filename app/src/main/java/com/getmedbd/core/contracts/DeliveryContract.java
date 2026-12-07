package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import com.getmedbd.db.models.Delivery;
import java.util.List;

/**
 * Shared Delivery & Rider Dispatch Contract.
 * Integrates with RiderRepository (Jhuma) and backend dispatch.
 */
public interface DeliveryContract {
    interface Callback<T> {
        void onSuccess(@NonNull T data);
        void onError(@NonNull String message);
    }

    void fetchAvailableDeliveries(@NonNull Callback<List<Delivery>> callback);
    void acceptDelivery(@NonNull String deliveryId, @NonNull String riderId, @NonNull Callback<Delivery> callback);
    void verifyPickupOtp(@NonNull String deliveryId, @NonNull String otp, @NonNull Callback<Boolean> callback);
    void verifyDeliveryOtp(@NonNull String deliveryId, @NonNull String otp, @NonNull Callback<Boolean> callback);
}
