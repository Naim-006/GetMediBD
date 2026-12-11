package com.getmedbd.adb.ai;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import androidx.annotation.NonNull;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hybrid Prescription OCR Bridge combining on-device Tesseract OCR with Gemini Vision API fallback.
 * Pipeline:
 * 1) Run on-device Tesseract OCR (zero API cost, offline-capable).
 * 2) If Tesseract achieves high confidence (>= 70%) with catalog matches, return immediately.
 * 3) Otherwise bridge to GeminiOcrService, passing Tesseract's raw text as a context hint.
 * 4) All extracted lines remain subject to registered pharmacist verification before dispensing.
 */
public final class HybridOcrBridge {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    private HybridOcrBridge() {}

    public static boolean isOcrEnabled(@NonNull Context context) {
        boolean toggleOn = DemoEcosystemRepository.getInstance().getPlatformSettings().aiOcrSimulationEnabled;
        if (!toggleOn) return false;
        return GeminiOcrService.isOcrEnabled() || TesseractOcrEngine.isTrainedDataReady(context);
    }

    public static void extractPrescription(
            @NonNull Context context,
            @NonNull Uri imageUri,
            @NonNull GeminiOcrService.Callback callback
    ) {
        final Context appCtx = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            // Stage 1: On-device Tesseract OCR
            TesseractOcrEngine.RecognitionResult tess = TesseractOcrEngine.recognizeSync(appCtx, imageUri);
            if (tess.isHighConfidenceMatch()) {
                postSuccess(callback, new GeminiOcrService.OcrResult(
                        "On-Device Tesseract Scan",
                        "Pending Registered Pharmacist Check",
                        tess.meanConfidence,
                        tess.matchedLines
                ));
                return;
            }

            // Stage 2: Bridge to Gemini Vision API with Tesseract raw text hint (if configured)
            if (GeminiOcrService.isOcrEnabled()) {
                GeminiOcrService.extractPrescription(appCtx, imageUri, tess.rawText, new GeminiOcrService.Callback() {
                    @Override
                    public void onSuccess(@NonNull GeminiOcrService.OcrResult result) {
                        postSuccess(callback, result);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        // Graceful fallback to partial Tesseract matches if Gemini request fails
                        if (!tess.matchedLines.isEmpty()) {
                            postSuccess(callback, new GeminiOcrService.OcrResult(
                                    "Tesseract Fallback Scan",
                                    "Pending Registered Pharmacist Check",
                                    tess.meanConfidence,
                                    tess.matchedLines
                            ));
                        } else {
                            postError(callback, message);
                        }
                    }
                });
                return;
            }

            // Stage 3: Offline fallback when Gemini key is absent
            if (!tess.matchedLines.isEmpty()) {
                postSuccess(callback, new GeminiOcrService.OcrResult(
                        "Tesseract Local Scan",
                        "Pending Registered Pharmacist Check",
                        tess.meanConfidence,
                        tess.matchedLines
                ));
            } else {
                postError(callback, "OCR unavailable offline. Submitting prescription image directly to pharmacist.");
            }
        });
    }

    private static void postSuccess(@NonNull GeminiOcrService.Callback cb, @NonNull GeminiOcrService.OcrResult res) {
        Looper main = Looper.getMainLooper();
        if (main != null) {
            new Handler(main).post(() -> cb.onSuccess(res));
        } else {
            cb.onSuccess(res);
        }
    }

    private static void postError(@NonNull GeminiOcrService.Callback cb, @NonNull String msg) {
        Looper main = Looper.getMainLooper();
        if (main != null) {
            new Handler(main).post(() -> cb.onError(msg));
        } else {
            cb.onError(msg);
        }
    }
}
