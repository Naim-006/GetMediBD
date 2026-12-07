package com.getmedbd.db.models;

import java.io.Serializable;

/**
 * Model representing an extracted medicine candidate from OCR/AI
 */
public class ExtractedMedicineItem implements Serializable {
    private String rawScannedText;
    private String matchedMedicineId;
    private String matchedMedicineName;
    private String dosage;
    private double confidenceScore;

    public ExtractedMedicineItem() {}

    public ExtractedMedicineItem(String rawScannedText, String matchedMedicineId, String matchedMedicineName, String dosage, double confidenceScore) {
        this.rawScannedText = rawScannedText;
        this.matchedMedicineId = matchedMedicineId;
        this.matchedMedicineName = matchedMedicineName;
        this.dosage = dosage;
        this.confidenceScore = confidenceScore;
    }

    public String getRawScannedText() { return rawScannedText; }
    public void setRawScannedText(String rawScannedText) { this.rawScannedText = rawScannedText; }
    public String getMatchedMedicineId() { return matchedMedicineId; }
    public void setMatchedMedicineId(String matchedMedicineId) { this.matchedMedicineId = matchedMedicineId; }
    public String getMatchedMedicineName() { return matchedMedicineName; }
    public void setMatchedMedicineName(String matchedMedicineName) { this.matchedMedicineName = matchedMedicineName; }
    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }
    public double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(double confidenceScore) { this.confidenceScore = confidenceScore; }
}
