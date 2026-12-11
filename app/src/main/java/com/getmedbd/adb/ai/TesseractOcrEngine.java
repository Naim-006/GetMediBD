package com.getmedbd.adb.ai;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.demo.DemoModels;
import com.getmedbd.db.models.Medicine;
import com.googlecode.tesseract.android.TessBaseAPI;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * On-device Tesseract OCR engine for fast local prescription text extraction.
 * Works offline when tessdata/eng.traineddata is bundled in assets or app filesDir;
 * gracefully reports unavailable/low-confidence results so HybridOcrBridge can fall back to Gemini Vision.
 */
public final class TesseractOcrEngine {

    private static final String TESS_LANG = "eng";
    private static final String TRAINED_DATA_FILE = "eng.traineddata";
    public static final int HIGH_CONFIDENCE_THRESHOLD = 70;

    public static final class RecognitionResult {
        public final boolean engineAvailable;
        @NonNull public final String rawText;
        public final int meanConfidence;
        @NonNull public final List<DemoModels.DetectedLine> matchedLines;

        public RecognitionResult(
                boolean engineAvailable,
                @NonNull String rawText,
                int meanConfidence,
                @NonNull List<DemoModels.DetectedLine> matchedLines
        ) {
            this.engineAvailable = engineAvailable;
            this.rawText = rawText;
            this.meanConfidence = meanConfidence;
            this.matchedLines = matchedLines;
        }

        public boolean isHighConfidenceMatch() {
            return engineAvailable
                    && meanConfidence >= HIGH_CONFIDENCE_THRESHOLD
                    && !matchedLines.isEmpty();
        }
    }

    private TesseractOcrEngine() {}

    /**
     * Checks if traineddata is present in app filesDir or assets/tessdata/.
     */
    public static boolean isTrainedDataReady(@NonNull Context context) {
        File dataDir = new File(context.getFilesDir(), "tesseract");
        File trainedFile = new File(new File(dataDir, "tessdata"), TRAINED_DATA_FILE);
        if (trainedFile.exists() && trainedFile.length() > 0) {
            return true;
        }
        return assetExists(context.getAssets(), "tessdata/" + TRAINED_DATA_FILE);
    }

    /**
     * Runs Tesseract OCR synchronously (call from a background thread).
     */
    @NonNull
    public static RecognitionResult recognizeSync(@NonNull Context context, @NonNull Uri imageUri) {
        Context appCtx = context.getApplicationContext();
        File dataDir = ensureTessData(appCtx);
        if (dataDir == null) {
            return new RecognitionResult(false, "", 0, new ArrayList<>());
        }

        Bitmap bitmap = decodeScaledBitmap(appCtx, imageUri);
        if (bitmap == null) {
            return new RecognitionResult(true, "", 0, new ArrayList<>());
        }

        TessBaseAPI tess = new TessBaseAPI();
        try {
            boolean initialized = tess.init(dataDir.getAbsolutePath(), TESS_LANG);
            if (!initialized) {
                return new RecognitionResult(false, "", 0, new ArrayList<>());
            }
            tess.setImage(bitmap);
            String rawText = tess.getUTF8Text();
            int confidence = tess.meanConfidence();
            String safeText = rawText != null ? rawText.trim() : "";
            List<DemoModels.DetectedLine> matched = matchCatalogLines(safeText);
            return new RecognitionResult(true, safeText, Math.max(0, Math.min(100, confidence)), matched);
        } catch (Throwable ignored) {
            return new RecognitionResult(false, "", 0, new ArrayList<>());
        } finally {
            try {
                tess.recycle();
            } catch (Throwable ignored) {
            }
            if (!bitmap.isRecycled()) {
                bitmap.recycle();
            }
        }
    }

    @NonNull
    static List<DemoModels.DetectedLine> matchCatalogLines(@NonNull String rawText) {
        List<DemoModels.DetectedLine> out = new ArrayList<>();
        if (rawText.isEmpty()) return out;

        List<Medicine> catalog = DemoEcosystemRepository.getInstance().getMedicines();
        String[] lines = rawText.split("\\r?\\n");
        for (String line : lines) {
            String clean = line.trim();
            if (clean.length() < 3) continue;
            String lower = clean.toLowerCase(Locale.US);
            for (Medicine cat : catalog) {
                String catName = cat.getName().toLowerCase(Locale.US);
                String generic = cat.getGenericName() != null ? cat.getGenericName().toLowerCase(Locale.US) : "";
                if (lower.contains(catName) || (!generic.isEmpty() && lower.contains(generic))) {
                    boolean alreadyAdded = false;
                    for (DemoModels.DetectedLine existing : out) {
                        if (existing.medicineId.equals(cat.getId())) {
                            alreadyAdded = true;
                            break;
                        }
                    }
                    if (!alreadyAdded) {
                        out.add(new DemoModels.DetectedLine(
                                cat.getId(),
                                cat.getName() + " " + cat.getStrength(),
                                "Verify dosage with pharmacist",
                                1,
                                true,
                                cat.getPrice()
                        ));
                    }
                    break;
                }
            }
        }
        return out;
    }

    @Nullable
    private static File ensureTessData(@NonNull Context context) {
        File baseDir = new File(context.getFilesDir(), "tesseract");
        File tessDir = new File(baseDir, "tessdata");
        File target = new File(tessDir, TRAINED_DATA_FILE);
        if (target.exists() && target.length() > 0) {
            return baseDir;
        }
        if (!assetExists(context.getAssets(), "tessdata/" + TRAINED_DATA_FILE)) {
            return null;
        }
        if (!tessDir.exists() && !tessDir.mkdirs()) {
            return null;
        }
        try (InputStream in = context.getAssets().open("tessdata/" + TRAINED_DATA_FILE);
             FileOutputStream out = new FileOutputStream(target)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) {
                out.write(buf, 0, len);
            }
            out.flush();
            return baseDir;
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean assetExists(@NonNull AssetManager assets, @NonNull String path) {
        try (InputStream ignored = assets.open(path)) {
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Nullable
    private static Bitmap decodeScaledBitmap(@NonNull Context ctx, @NonNull Uri uri) {
        try (InputStream is = ctx.getContentResolver().openInputStream(uri)) {
            if (is == null) return null;
            Bitmap raw = BitmapFactory.decodeStream(is);
            if (raw == null) return null;
            int maxDim = 1600;
            int w = raw.getWidth();
            int h = raw.getHeight();
            if (w <= maxDim && h <= maxDim) return raw;
            float ratio = Math.min((float) maxDim / w, (float) maxDim / h);
            Bitmap scaled = Bitmap.createScaledBitmap(raw, Math.round(w * ratio), Math.round(h * ratio), true);
            if (scaled != raw) raw.recycle();
            return scaled;
        } catch (Exception e) {
            return null;
        }
    }
}
