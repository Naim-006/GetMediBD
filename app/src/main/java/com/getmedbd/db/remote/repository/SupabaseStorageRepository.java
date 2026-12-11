package com.getmedbd.db.remote.repository;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;
import androidx.annotation.NonNull;
import com.getmedbd.BuildConfig;
import com.getmedbd.core.contracts.ServiceResult;
import com.getmedbd.core.contracts.StorageContract;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.SignedUrlRequest;
import com.getmedbd.db.remote.supabase.SupabaseDataModels.SignedUrlResponse;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import okhttp3.MediaType;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Response;

/**
 * Production private Supabase Storage repository enforcing MIME & size validation
 * and strict <uid>/<objectSubPath> folder scoping for bucket RLS policies.
 */
public final class SupabaseStorageRepository implements StorageContract {

    private static final Set<String> ALLOWED_MIME = new HashSet<>(Arrays.asList(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "application/pdf"
    ));

    private final Context appContext;

    public SupabaseStorageRepository(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void uploadPrivateFile(
            @NonNull String bucketId,
            @NonNull String objectSubPath,
            @NonNull Uri contentUri,
            @NonNull ServiceResult.Listener<UploadedObject> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener, true);
                if (auth == null) return;

                ContentResolver cr = appContext.getContentResolver();
                String mime = cr.getType(contentUri);
                if (mime == null || mime.trim().isEmpty()) {
                    mime = "image/jpeg";
                }
                if (!ALLOWED_MIME.contains(mime.toLowerCase(java.util.Locale.US))) {
                    SupabaseRepoSupport.postResult(listener,
                            ServiceResult.error("Unsupported file format. Allowed: JPG, PNG, WebP, or PDF.", 415));
                    return;
                }

                byte[] bytes;
                try (InputStream is = cr.openInputStream(contentUri)) {
                    if (is == null) {
                        SupabaseRepoSupport.postResult(listener,
                                ServiceResult.error("Unable to read the selected file.", 400));
                        return;
                    }
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int read;
                    long total = 0;
                    while ((read = is.read(buf)) != -1) {
                        total += read;
                        if (total > MAX_UPLOAD_BYTES) {
                            SupabaseRepoSupport.postResult(listener,
                                    ServiceResult.error("File exceeds 10 MB upload limit.", 413));
                            return;
                        }
                        bos.write(buf, 0, read);
                    }
                    bytes = bos.toByteArray();
                }

                if (bytes.length == 0) {
                    SupabaseRepoSupport.postResult(listener,
                            ServiceResult.error("Selected file is empty.", 400));
                    return;
                }

                String cleanSub = objectSubPath.replaceAll("^/+", "");
                String scopedPath = auth.userId + "/" + cleanSub;
                RequestBody body = RequestBody.create(MediaType.parse(mime), bytes);

                Response<ResponseBody> resp = SupabaseRepoSupport.dataApi()
                        .uploadStorageObject(auth.bearer, mime, "true", bucketId, scopedPath, body)
                        .execute();

                if (!resp.isSuccessful()) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }
                SupabaseRepoSupport.postResult(listener,
                        ServiceResult.success(new UploadedObject(bucketId, scopedPath, mime)));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }

    @Override
    public void createSignedDownloadUrl(
            @NonNull String bucketId,
            @NonNull String storagePath,
            int expiresInSeconds,
            @NonNull ServiceResult.Listener<String> listener
    ) {
        SupabaseRepoSupport.postLoading(listener);
        SupabaseRepoSupport.EXECUTOR.execute(() -> {
            try {
                SupabaseRepoSupport.AuthContext auth = SupabaseRepoSupport.requireAuth(appContext, listener, true);
                if (auth == null) return;

                String cleanPath = storagePath.replaceAll("^/+", "");
                Response<SignedUrlResponse> resp = SupabaseRepoSupport.dataApi()
                        .signStorageObject(auth.bearer, bucketId, cleanPath, new SignedUrlRequest(Math.max(60, expiresInSeconds)))
                        .execute();

                if (!resp.isSuccessful() || resp.body() == null || resp.body().signedUrl == null) {
                    SupabaseRepoSupport.postHttpError(listener, resp);
                    return;
                }
                String base = BuildConfig.SUPABASE_URL.endsWith("/")
                        ? BuildConfig.SUPABASE_URL.substring(0, BuildConfig.SUPABASE_URL.length() - 1)
                        : BuildConfig.SUPABASE_URL;
                String rel = resp.body().signedUrl.startsWith("/") ? resp.body().signedUrl : ("/" + resp.body().signedUrl);
                String fullUrl = rel.startsWith("/storage/v1") ? (base + rel) : (base + "/storage/v1" + rel);
                SupabaseRepoSupport.postResult(listener, ServiceResult.success(fullUrl));
            } catch (Exception e) {
                SupabaseRepoSupport.postNetworkFailure(listener, e);
            }
        });
    }
}
