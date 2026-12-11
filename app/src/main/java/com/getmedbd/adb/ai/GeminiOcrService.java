package com.getmedbd.adb.ai;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.BuildConfig;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Real Gemini Vision OCR client for extracting candidate medicine lines from prescription images.
 * Uses SuperAdmin-configurable model and API key overrides (falling back to BuildConfig.GEMINI_API_KEY).
 * Extracted lines always remain subject to licensed pharmacist review before dispensing.
 */
public final class GeminiOcrService {

    public static final class OcrResult {
        @NonNull public final String doctorName;
        @NonNull public final String hospital;
        public final int confidencePct;
        @NonNull public final List<DemoModels.DetectedLine> lines;

        public OcrResult(
                @NonNull String doctorName,
                @NonNull String hospital,
                int confidencePct,
                @NonNull List<DemoModels.DetectedLine> lines
        ) {
            this.doctorName = doctorName;
            this.hospital = hospital;
            this.confidencePct = confidencePct;
            this.lines = lines;
        }
    }

    public interface Callback {
        void onSuccess(@NonNull OcrResult result);
        void onError(@NonNull String message);
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build();
    private static final Gson GSON = new Gson();
    private static final MediaType JSON_TYPE = MediaType.parse("application/json; charset=utf-8");

    /**
     * Vision model that the current Gemini API keys can call.
     * Older 2.5 models are closed to new keys and answer HTTP 404.
     */
    public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";

    private GeminiOcrService() {}

    @NonNull
    public static String resolveEffectiveApiKey() {
        return BuildConfig.GEMINI_API_KEY != null ? BuildConfig.GEMINI_API_KEY.trim() : "";
    }

    @NonNull
    public static String resolveEffectiveModel() {
        DemoModels.PlatformSettings ps = DemoEcosystemRepository.getInstance().getPlatformSettings();
        if (ps.ocrModel != null && !ps.ocrModel.trim().isEmpty()) {
            return ps.ocrModel.trim();
        }
        return DEFAULT_MODEL;
    }

    public static boolean isOcrEnabled() {
        return DemoEcosystemRepository.getInstance().getPlatformSettings().aiOcrSimulationEnabled
                && !resolveEffectiveApiKey().isEmpty();
    }

    public static void extractPrescription(
            @NonNull Context context,
            @NonNull Uri imageUri,
            @NonNull Callback callback
    ) {
        extractPrescription(context, imageUri, "", callback);
    }

    public static void extractPrescription(
            @NonNull Context context,
            @NonNull Uri imageUri,
            @Nullable String ocrHintText,
            @NonNull Callback callback
    ) {
        final Context appCtx = context.getApplicationContext();
        final String apiKey = resolveEffectiveApiKey();
        final String model = resolveEffectiveModel();
        if (apiKey.isEmpty()) {
            postError(callback, "Gemini API key not configured. Add GEMINI_API_KEY in local.properties.");
            return;
        }

        EXECUTOR.execute(() -> {
            try {
                byte[] jpegBytes = loadCompressedJpeg(appCtx, imageUri);
                if (jpegBytes == null || jpegBytes.length == 0) {
                    postError(callback, "Unable to read selected prescription image.");
                    return;
                }
                String base64Img = Base64.encodeToString(jpegBytes, Base64.NO_WRAP);

                String hintBlock = (ocrHintText != null && !ocrHintText.trim().isEmpty())
                        ? " On-device Tesseract pre-scan extracted this rough text (use as a hint only, verify against the image): ["
                        + ocrHintText.trim().replace("\"", "'") + "]."
                        : "";

                String prompt = "You are a pharmaceutical OCR assistant. Read this medical prescription image carefully and return ONLY valid JSON (no markdown) with this exact shape: "
                        + "{\"doctorName\":\"string\",\"hospital\":\"string\",\"confidence\":90,"
                        + "\"medicines\":[{\"name\":\"Medicine Name + Strength\",\"dosage\":\"Dosage instruction\",\"quantity\":1}]}. "
                        + "Only include medicines actually visible on the prescription. Do not invent items."
                        + hintBlock;

                JsonObject inlineData = new JsonObject();
                inlineData.addProperty("mime_type", "image/jpeg");
                inlineData.addProperty("data", base64Img);

                JsonObject imgPart = new JsonObject();
                imgPart.add("inline_data", inlineData);

                JsonObject textPart = new JsonObject();
                textPart.addProperty("text", prompt);

                JsonArray parts = new JsonArray();
                parts.add(textPart);
                parts.add(imgPart);

                JsonObject content = new JsonObject();
                content.add("parts", parts);

                JsonArray contents = new JsonArray();
                contents.add(content);

                JsonObject genConfig = new JsonObject();
                genConfig.addProperty("responseMimeType", "application/json");

                JsonObject payload = new JsonObject();
                payload.add("contents", contents);
                payload.add("generationConfig", genConfig);

                // Try the configured model first, then the current default model.
                List<String> models = new ArrayList<>();
                models.add(model);
                if (!DEFAULT_MODEL.equals(model)) models.add(DEFAULT_MODEL);

                String rawBody = "";
                boolean success = false;
                for (String candidate : models) {
                    String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                            + candidate + ":generateContent?key=" + apiKey;
                    Request req = new Request.Builder()
                            .url(url)
                            .post(RequestBody.create(JSON_TYPE, GSON.toJson(payload)))
                            .build();
                    try (Response resp = HTTP.newCall(req).execute()) {
                        rawBody = resp.body() != null ? resp.body().string() : "";
                        if (resp.isSuccessful()) {
                            success = true;
                            break;
                        }
                        boolean modelMissing = resp.code() == 404
                                || rawBody.contains("no longer available")
                                || rawBody.contains("NOT_FOUND");
                        if (!modelMissing) {
                            postError(callback, "Gemini OCR HTTP " + resp.code() + ": " + extractApiError(rawBody));
                            return;
                        }
                    }
                }

                if (!success) {
                    postError(callback, "Gemini OCR: " + extractApiError(rawBody));
                    return;
                }

                OcrResult parsed = parseGeminiResponse(rawBody);
                if (parsed.lines.isEmpty()) {
                    postError(callback, "No legible medicines detected. Submitting image directly to pharmacist.");
                    return;
                }
                postSuccess(callback, parsed);
            } catch (Exception e) {
                postError(callback, e.getMessage() != null ? e.getMessage() : "OCR processing error");
            }
        });
    }

    @NonNull
    public static OcrResult parseGeminiResponse(@NonNull String rawBody) {
        JsonObject root = JsonParser.parseString(rawBody).getAsJsonObject();
        JsonArray candidates = root.getAsJsonArray("candidates");
        if (candidates == null || candidates.size() == 0) {
            return new OcrResult("Uploaded Prescription", "Pharmacist Review", 0, new ArrayList<>());
        }
        JsonObject cand0 = candidates.get(0).getAsJsonObject();
        JsonObject content = cand0.getAsJsonObject("content");
        JsonArray parts = content != null ? content.getAsJsonArray("parts") : null;
        if (parts == null || parts.size() == 0) {
            return new OcrResult("Uploaded Prescription", "Pharmacist Review", 0, new ArrayList<>());
        }

        String text = parts.get(0).getAsJsonObject().get("text").getAsString().trim();
        if (text.startsWith("```")) {
            int firstNl = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstNl > 0 && lastFence > firstNl) {
                text = text.substring(firstNl + 1, lastFence).trim();
            }
        }

        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        String doctor = json.has("doctorName") && !json.get("doctorName").isJsonNull()
                ? json.get("doctorName").getAsString().trim() : "Uploaded Prescription";
        if (doctor.isEmpty()) doctor = "Uploaded Prescription";
        String hospital = json.has("hospital") && !json.get("hospital").isJsonNull()
                ? json.get("hospital").getAsString().trim() : "Pending Registered Pharmacist Check";
        if (hospital.isEmpty()) hospital = "Pending Registered Pharmacist Check";
        int conf = json.has("confidence") && !json.get("confidence").isJsonNull()
                ? Math.max(0, Math.min(100, json.get("confidence").getAsInt())) : 88;

        List<DemoModels.DetectedLine> lines = new ArrayList<>();
        JsonArray meds = json.getAsJsonArray("medicines");
        if (meds != null) {
            List<Medicine> catalog = DemoEcosystemRepository.getInstance().getMedicines();
            for (JsonElement el : meds) {
                if (!el.isJsonObject()) continue;
                JsonObject m = el.getAsJsonObject();
                String name = m.has("name") && !m.get("name").isJsonNull() ? m.get("name").getAsString().trim() : "";
                if (name.isEmpty()) continue;
                String dosage = m.has("dosage") && !m.get("dosage").isJsonNull()
                        ? m.get("dosage").getAsString().trim() : "Verify with pharmacist";
                int qty = m.has("quantity") && !m.get("quantity").isJsonNull()
                        ? Math.max(1, m.get("quantity").getAsInt()) : 1;

                String matchedId = "ocr_" + (lines.size() + 1);
                double matchedPrice = 0.0;
                String lowerName = name.toLowerCase(Locale.US);
                for (Medicine cat : catalog) {
                    String catLower = cat.getName().toLowerCase(Locale.US);
                    String genLower = cat.getGenericName() != null ? cat.getGenericName().toLowerCase(Locale.US) : "";
                    if (lowerName.contains(catLower) || catLower.contains(lowerName)
                            || (!genLower.isEmpty() && lowerName.contains(genLower))) {
                        matchedId = cat.getId();
                        matchedPrice = cat.getPrice();
                        break;
                    }
                }
                lines.add(new DemoModels.DetectedLine(matchedId, name, dosage, qty, true, matchedPrice));
            }
        }
        return new OcrResult(doctor, hospital, conf, lines);
    }

    @Nullable
    private static byte[] loadCompressedJpeg(@NonNull Context ctx, @NonNull Uri uri) {
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            Bitmap raw = BitmapFactory.decodeStream(is);
            if (raw == null) return null;
            int maxDim = 1280;
            int w = raw.getWidth();
            int h = raw.getHeight();
            Bitmap scaled = raw;
            if (w > maxDim || h > maxDim) {
                float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
                scaled = Bitmap.createScaledBitmap(raw, Math.round(w * ratio), Math.round(h * ratio), true);
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            scaled.compress(Bitmap.CompressFormat.JPEG, 82, baos);
            if (scaled != raw) scaled.recycle();
            raw.recycle();
            return baos.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    @NonNull
    private static String extractApiError(@NonNull String raw) {
        try {
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            if (obj.has("error") && obj.get("error").isJsonObject()) {
                JsonObject err = obj.getAsJsonObject("error");
                if (err.has("message")) return err.get("message").getAsString();
            }
        } catch (Exception ignored) {
        }
        return "Request rejected";
    }

    private static void postSuccess(@NonNull Callback cb, @NonNull OcrResult res) {
        try {
            Looper main = Looper.getMainLooper();
            if (main != null) {
                new Handler(main).post(() -> cb.onSuccess(res));
                return;
            }
        } catch (RuntimeException ignored) {
        }
        cb.onSuccess(res);
    }

    private static void postError(@NonNull Callback cb, @NonNull String msg) {
        try {
            Looper main = Looper.getMainLooper();
            if (main != null) {
                new Handler(main).post(() -> cb.onError(msg));
                return;
            }
        } catch (RuntimeException ignored) {
        }
        cb.onError(msg);
    }
}
