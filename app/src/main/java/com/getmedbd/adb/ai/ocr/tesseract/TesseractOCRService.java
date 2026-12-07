package com.getmedbd.adb.ai.ocr.tesseract;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Tesseract OCR Service for optical character recognition on printed prescriptions.
 * Uses the system Tesseract CLI so no native JNI setup is needed.
 */
public class TesseractOCRService {

    private String dataPath;
    private String language = "eng";
    private float lastConfidence = 0.0f;
    private boolean initialized = false;

    public boolean initTesseract(String dataPath, String language) {
        this.dataPath = dataPath;
        if (language != null && !language.trim().isEmpty()) {
            this.language = language.trim();
        }
        this.initialized = isTesseractAvailable();
        return this.initialized;
    }

    public boolean isTesseractAvailable() {
        try {
            Process process = new ProcessBuilder("tesseract", "--version")
                    .redirectErrorStream(true)
                    .start();
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (IOException | InterruptedException e) {
            return false;
        }
    }

    public String extractTextFromImage(String imagePath) {
        lastConfidence = 0.0f;
        if (imagePath == null || imagePath.trim().isEmpty()) {
            return "";
        }

        File imageFile = new File(imagePath);
        if (!imageFile.exists()) {
            return "";
        }

        List<String> command = new ArrayList<>();
        command.add("tesseract");
        command.add(imageFile.getAbsolutePath());
        command.add("stdout");
        command.add("-l");
        command.add(language);
        if (dataPath != null && !dataPath.trim().isEmpty()) {
            command.add("--tessdata-dir");
            command.add(dataPath.trim());
        }

        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(false)
                    .start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (output.length() > 0) {
                        output.append("\n");
                    }
                    output.append(line);
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                return "";
            }

            String text = output.toString().trim();
            lastConfidence = estimateConfidence(text);
            return text;
        } catch (IOException | InterruptedException e) {
            return "";
        }
    }

    public String extractTextFromImage(File imageFile) {
        if (imageFile == null) {
            return "";
        }
        return extractTextFromImage(imageFile.getAbsolutePath());
    }

    public String extractTextFromImage(BufferedImage image) {
        if (image == null) {
            return "";
        }

        File tempFile = null;
        try {
            tempFile = File.createTempFile("getmedbd_ocr_", ".png");
            ImageIO.write(image, "png", tempFile);
            return extractTextFromImage(tempFile.getAbsolutePath());
        } catch (IOException e) {
            return "";
        } finally {
            if (tempFile != null && tempFile.exists()) {
                tempFile.delete();
            }
        }
    }

    /**
     * Estimates OCR confidence (0.0 to 1.0) based on readable alphanumeric ratio.
     */
    private float estimateConfidence(String text) {
        if (text == null || text.isEmpty()) {
            return 0.0f;
        }

        int total = 0;
        int readable = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isWhitespace(c)) {
                total++;
                if (Character.isLetterOrDigit(c) || c == '.' || c == '-' || c == '/') {
                    readable++;
                }
            }
        }

        if (total < 5) {
            return 0.2f;
        }
        return Math.min(1.0f, (float) readable / total);
    }

    public float getConfidenceScore() {
        return lastConfidence;
    }

    public void release() {
        initialized = false;
        lastConfidence = 0.0f;
    }
}
