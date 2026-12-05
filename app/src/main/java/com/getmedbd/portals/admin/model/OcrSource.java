package com.getmedbd.portals.admin.model;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;

import com.getmedbd.R;

/**
 * Source pipeline that extracted text from a customer prescription upload.
 */
public enum OcrSource {
    TESSERACT_OCR(R.string.admin_ocr_tesseract, R.color.info),
    AI_VISION_FALLBACK(R.string.admin_ocr_ai_vision, R.color.accent),
    MANUAL_UPLOAD(R.string.admin_ocr_manual, R.color.text_secondary);

    @StringRes
    private final int labelRes;
    @ColorRes
    private final int badgeColorRes;

    OcrSource(@StringRes int labelRes, @ColorRes int badgeColorRes) {
        this.labelRes = labelRes;
        this.badgeColorRes = badgeColorRes;
    }

    @StringRes
    public int getLabelRes() {
        return labelRes;
    }

    @ColorRes
    public int getBadgeColorRes() {
        return badgeColorRes;
    }
}
