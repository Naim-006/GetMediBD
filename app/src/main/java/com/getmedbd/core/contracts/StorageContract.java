package com.getmedbd.core.contracts;

import android.net.Uri;
import androidx.annotation.NonNull;

/**
 * Private Supabase Storage Contract for KYC documents, prescriptions, delivery proofs & avatars.
 */
public interface StorageContract {

    String BUCKET_PRESCRIPTIONS = "customer-prescriptions";
    String BUCKET_PHARMACY_DOCS = "pharmacy-documents";
    String BUCKET_RIDER_DOCS = "rider-documents";
    String BUCKET_DELIVERY_PROOFS = "delivery-proofs";
    String BUCKET_PROFILE_IMAGES = "profile-images";

    long MAX_UPLOAD_BYTES = 10L * 1024L * 1024L;

    final class UploadedObject {
        @NonNull public final String bucketId;
        @NonNull public final String storagePath;
        @NonNull public final String mimeType;

        public UploadedObject(@NonNull String bucketId, @NonNull String storagePath, @NonNull String mimeType) {
            this.bucketId = bucketId;
            this.storagePath = storagePath;
            this.mimeType = mimeType;
        }
    }

    void uploadPrivateFile(
            @NonNull String bucketId,
            @NonNull String objectSubPath,
            @NonNull Uri contentUri,
            @NonNull ServiceResult.Listener<UploadedObject> listener
    );

    void createSignedDownloadUrl(
            @NonNull String bucketId,
            @NonNull String storagePath,
            int expiresInSeconds,
            @NonNull ServiceResult.Listener<String> listener
    );
}
