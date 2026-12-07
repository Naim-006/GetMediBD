package com.getmedbd.adb.ai.handwriting;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;
import javax.imageio.ImageIO;

/**
 * AI Vision API fallback service for complex or handwritten doctor prescriptions.
 * Used when traditional OCR (Tesseract) confidence is low or fails to extract text.
 */
public class HandwritingAIService {

    private final GeminiConfig config;

    public HandwritingAIService() {
        this.config = new GeminiConfig();
    }

    public HandwritingAIService(GeminiConfig config) {
        this.config = config;
    }

    public GeminiConfig getConfig() {
        return config;
    }

    protected String encodeImageToBase64(BufferedImage image) throws IOException {
        if (image == null) {
            return "";
        }
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return Base64.getEncoder().encodeToString(baos.toByteArray());
    }

    protected String encodeFileToBase64(String imagePath) throws IOException {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            return "";
        }
        File file = new File(imagePath);
        if (!file.exists()) {
            return "";
        }
        byte[] bytes = Files.readAllBytes(file.toPath());
        return Base64.getEncoder().encodeToString(bytes);
    }

    protected String buildVisionRequestJson(String prompt, String mimeType, String base64Image) {
        String safePrompt = escapeJson(prompt);
        return "{"
                + "\"contents\":[{"
                + "\"parts\":["
                + "{\"text\":\"" + safePrompt + "\"},"
                + "{\"inline_data\":{\"mime_type\":\"" + mimeType + "\",\"data\":\"" + base64Image + "\"}}"
                + "]"
                + "}]"
                + "}";
    }

    protected String buildTextRequestJson(String prompt) {
        return "{"
                + "\"contents\":[{"
                + "\"parts\":[{\"text\":\"" + escapeJson(prompt) + "\"}]"
                + "}]"
                + "}";
    }

    protected String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    public String analyzeHandwrittenPrescription(String imagePath) {
        return null;
    }

    public String analyzeHandwrittenPrescription(BufferedImage image) {
        return null;
    }

    public String correctOcrWithAI(String rawOcrText) {
        return null;
    }
}
