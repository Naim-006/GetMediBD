package com.getmedbd.adb.ai.handwriting;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.time.Duration;
import java.util.Base64;
import javax.imageio.ImageIO;

/**
 * AI Vision API fallback service for complex or handwritten doctor prescriptions.
 * Used when traditional OCR (Tesseract) confidence is low or fails to extract text.
 */
public class HandwritingAIService {

    private final GeminiConfig config;
    private final HttpClient httpClient;

    public HandwritingAIService() {
        this(new GeminiConfig());
    }

    public HandwritingAIService(GeminiConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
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

    private static final String PRESCRIPTION_PROMPT =
            "Read this doctor prescription image and list only the medicine names, "
            + "strength (e.g. 500mg), and dosage instructions, one per line.";

    protected String sendGeminiRequest(String jsonPayload) {
        if (!config.hasApiKey()) {
            return "";
        }

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.getGenerateContentUrl()))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return extractTextFromResponse(response.body());
            }
        } catch (IOException | InterruptedException ignored) {
        }
        return "";
    }

    protected String extractTextFromResponse(String json) {
        if (json == null || json.isEmpty()) {
            return "";
        }
        String marker = "\"text\":";
        int idx = json.indexOf(marker);
        if (idx == -1) {
            return "";
        }
        int startQuote = json.indexOf('"', idx + marker.length());
        if (startQuote == -1) {
            return "";
        }

        StringBuilder result = new StringBuilder();
        boolean escaping = false;
        for (int i = startQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaping) {
                if (c == 'n') result.append('\n');
                else if (c == 't') result.append('\t');
                else if (c == 'r') result.append('\r');
                else result.append(c);
                escaping = false;
            } else if (c == '\\') {
                escaping = true;
            } else if (c == '"') {
                break;
            } else {
                result.append(c);
            }
        }
        return result.toString().trim();
    }

    public String analyzeHandwrittenPrescription(String imagePath) {
        try {
            String base64 = encodeFileToBase64(imagePath);
            if (base64.isEmpty()) return "";
            String mimeType = imagePath.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
            String payload = buildVisionRequestJson(PRESCRIPTION_PROMPT, mimeType, base64);
            return sendGeminiRequest(payload);
        } catch (IOException e) {
            return "";
        }
    }

    public String analyzeHandwrittenPrescription(BufferedImage image) {
        try {
            String base64 = encodeImageToBase64(image);
            if (base64.isEmpty()) return "";
            String payload = buildVisionRequestJson(PRESCRIPTION_PROMPT, "image/png", base64);
            return sendGeminiRequest(payload);
        } catch (IOException e) {
            return "";
        }
    }

    public String correctOcrWithAI(String rawOcrText) {
        if (rawOcrText == null || rawOcrText.trim().isEmpty()) {
            return "";
        }
        String prompt = "Fix any misspelled medicine names and dosages in this OCR text. "
                + "Return only the cleaned medicine lines:\n" + rawOcrText;
        String payload = buildTextRequestJson(prompt);
        String corrected = sendGeminiRequest(payload);
        return corrected.isEmpty() ? rawOcrText : corrected;
    }
}
