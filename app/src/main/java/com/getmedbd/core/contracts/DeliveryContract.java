package com.getmedbd.core.contracts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.db.models.Delivery;
import java.util.List;

/**
 * Shared Delivery & Rider Dispatch Contract.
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

    void claimDeliveryAtomic(@NonNull String deliveryId, @NonNull ServiceResult.Listener<Delivery> listener);
    void completeDeliveryAtomic(@NonNull String deliveryId, @NonNull String deliveryOtp, @Nullable String proofStoragePath, @NonNull ServiceResult.Listener<Boolean> listener);
    void pushRiderLocation(@NonNull String riderId, @Nullable String deliveryId, double lat, double lng, @NonNull ServiceResult.Listener<Boolean> listener);
}
