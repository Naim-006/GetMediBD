package com.getmedbd.adb.ai.handwriting;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Loads Gemini API configuration from environment variables or local config file.
 */
public class GeminiConfig {

    private static final String DEFAULT_MODEL = "gemini-2.0-flash";
    private static final String ENV_KEY_NAME = "GEMINI_API_KEY";

    private String apiKey;
    private String modelName;

    public GeminiConfig() {
        this.modelName = DEFAULT_MODEL;
        this.apiKey = loadApiKey();
    }

    private String loadApiKey() {
        String envKey = System.getenv(ENV_KEY_NAME);
        if (envKey != null && !envKey.trim().isEmpty()) {
            return envKey.trim();
        }

        File localProps = new File("gemini.properties");
        if (localProps.exists()) {
            Properties props = new Properties();
            try (FileInputStream fis = new FileInputStream(localProps)) {
                props.load(fis);
                String fileKey = props.getProperty("api_key");
                if (fileKey != null && !fileKey.trim().isEmpty()) {
                    return fileKey.trim();
                }
            } catch (IOException ignored) {
            }
        }
        return "";
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        if (modelName != null && !modelName.trim().isEmpty()) {
            this.modelName = modelName.trim();
        }
    }

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isEmpty();
    }

    public String getGenerateContentUrl() {
        return "https://generativelanguage.googleapis.com/v1beta/models/"
                + modelName + ":generateContent?key=" + apiKey;
    }
}
