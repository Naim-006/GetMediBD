package com.getmedbd.adb.ai.matcher;

import com.getmedbd.db.models.ExtractedMedicineItem;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.PrescriptionMatchResult;
import java.util.List;

/**
 * Medicine Matcher Engine
 * Parses raw text extracted via Tesseract OCR or Handwriting AI,
 * performs fuzzy matching and catalog lookup against verified marketplace medicines
 */
public class MedicineMatcher {

    public List<ExtractedMedicineItem> parsePrescriptionLines(String rawExtractedText) {
        // Parse raw text into structured medicine tokens (name, dosage, frequency, duration)
        return null;
    }

    public PrescriptionMatchResult matchAgainstCatalog(String extractedText, List<Medicine> catalog) {
        // Match extracted medicine candidates with medicines in the database using fuzzy string matching (Levenshtein / Jaro-Winkler)
        return null;
    }

    public Medicine findBestMatch(String queryMedicineName, List<Medicine> catalog, double similarityThreshold) {
        // Find best matching medicine product from catalog
        return null;
    }

    public double calculateSimilarity(String s1, String s2) {
        if (s1 == null || s2 == null) {
            return 0.0;
        }
        String a = s1.trim().toLowerCase();
        String b = s2.trim().toLowerCase();
        if (a.isEmpty() && b.isEmpty()) {
            return 1.0;
        }
        if (a.isEmpty() || b.isEmpty()) {
            return 0.0;
        }
        int maxLen = Math.max(a.length(), b.length());
        int dist = levenshteinDistance(a, b);
        return 1.0 - ((double) dist / maxLen);
    }

    private int levenshteinDistance(String a, String b) {
        int[][] dp = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            dp[i][0] = i;
        }
        for (int j = 0; j <= b.length(); j++) {
            dp[0][j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int cost = (a.charAt(i - 1) == b.charAt(j - 1)) ? 0 : 1;
                dp[i][j] = Math.min(
                        Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1),
                        dp[i - 1][j - 1] + cost
                );
            }
        }
        return dp[a.length()][b.length()];
    }
}