package com.getmedbd.adb.ai.prescription;

import com.getmedbd.adb.ai.handwriting.HandwritingAIService;
import com.getmedbd.adb.ai.matcher.MedicineMatcher;
import com.getmedbd.adb.ai.ocr.tesseract.TesseractOCRService;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.PrescriptionMatchResult;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Orchestrator pipeline for Prescription Digitization and Medicine Matching:
 * 1. Executes on-device Tesseract OCR on the prescription image.
 * 2. Checks recognition confidence / handwriting detection.
 * 3. Falls back to Handwriting AI API if OCR fails or confidence is below threshold.
 * 4. Passes extracted text to MedicineMatcher to match against medicine database.
 */
public class PrescriptionProcessor {

    private final TesseractOCRService tesseractOCRService;
    private final HandwritingAIService handwritingAIService;
    private final MedicineMatcher medicineMatcher;

    public PrescriptionProcessor() {
        this.tesseractOCRService = new TesseractOCRService();
        this.handwritingAIService = new HandwritingAIService();
        this.medicineMatcher = new MedicineMatcher();
    }

    public PrescriptionMatchResult processPrescriptionImage(String imagePath, List<Medicine> catalog) {
        // Run OCR, fallback to AI if handwriting detected/confidence low, match medicines
        return null;
    }

    public PrescriptionMatchResult processPrescriptionImage(BufferedImage image, List<Medicine> catalog) {
        // Process BufferedImage through the hybrid OCR -> AI -> Matcher pipeline
        return null;
    }
}