package com.getmedbd.adb.ai.matcher;

import com.getmedbd.db.models.ExtractedMedicineItem;
import com.getmedbd.db.models.Medicine;
import com.getmedbd.db.models.PrescriptionMatchResult;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Medicine Matcher Engine
 * Parses raw text extracted via Tesseract OCR or Handwriting AI,
 * performs fuzzy matching and catalog lookup against verified marketplace medicines
 */
public class MedicineMatcher {

    private static final Pattern DOSAGE_PATTERN =
            Pattern.compile("(\\d+\\s*(?:mg|ml|mcg|g)|\\d\\+\\d\\+\\d)", Pattern.CASE_INSENSITIVE);

    public List<ExtractedMedicineItem> parsePrescriptionLines(String rawExtractedText) {
        List<ExtractedMedicineItem> items = new ArrayList<>();
        if (rawExtractedText == null || rawExtractedText.trim().isEmpty()) {
            return items;
        }

        String[] lines = rawExtractedText.split("\\r?\\n");
        for (String line : lines) {
            String cleaned = line.trim().replaceFirst("^[-*•\\d.)\\s]+", "");
            if (cleaned.length() < 2) {
                continue;
            }
            ExtractedMedicineItem item = new ExtractedMedicineItem();
            item.setRawScannedText(cleaned);
            item.setDosage(extractDosageHint(cleaned));
            items.add(item);
        }
        return items;
    }

    private String extractDosageHint(String line) {
        Matcher matcher = DOSAGE_PATTERN.matcher(line);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return "";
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