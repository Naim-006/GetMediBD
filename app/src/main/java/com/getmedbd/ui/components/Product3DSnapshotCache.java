package com.getmedbd.ui.components;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import com.getmedbd.R;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-FPS 3D studio-lit pharmaceutical product render generator and memory cache.
 * Produces crisp transparent 3D product artwork with grounded oval contact shadows
 * so RecyclerView bento cards and cart rows lock at 60fps with zero WebGL overhead.
 */
public final class Product3DSnapshotCache {

    private static final Map<String, Bitmap> CACHE = new ConcurrentHashMap<>();

    private Product3DSnapshotCache() {}

    @NonNull
    public static Bitmap getRender(
            @NonNull Context context,
            @NonNull String id,
            @NonNull String modelType,
            @NonNull String title,
            @NonNull String strength,
            @NonNull String labelTheme
    ) {
        String key = id + "_" + modelType + "_" + labelTheme;
        Bitmap existing = CACHE.get(key);
        if (existing != null && !existing.isRecycled()) {
            return existing;
        }
        Bitmap bmp = renderProductBitmap(context, modelType, title, strength, labelTheme);
        CACHE.put(key, bmp);
        return bmp;
    }

    @NonNull
    private static Bitmap renderProductBitmap(
            @NonNull Context context,
            @NonNull String type,
            @NonNull String title,
            @NonNull String strength,
            @NonNull String labelTheme
    ) {
        int size = 360;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);

        // Grounded oval contact shadow
        Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        shadowPaint.setShader(new RadialGradient(
                size * 0.5f, size * 0.87f, size * 0.28f,
                new int[]{0x66000000, 0x22000000, 0x00000000},
                new float[]{0f, 0.55f, 1f},
                Shader.TileMode.CLAMP
        ));
        c.save();
        c.scale(1.0f, 0.28f, size * 0.5f, size * 0.87f);
        c.drawCircle(size * 0.5f, size * 0.87f, size * 0.28f, shadowPaint);
        c.restore();

        Typeface serif = ResourcesCompat.getFont(context, R.font.cormorant_garamond_bold);
        Typeface sans = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_semibold);

        switch (type) {
            case "jar":
                drawJar(c, size, title, strength, labelTheme, serif, sans);
                break;
            case "blister":
                drawBlister(c, size, title, strength, serif, sans);
                break;
            case "dropper":
                drawDropper(c, size, title, strength, serif, sans);
                break;
            case "inhaler":
                drawInhaler(c, size);
                break;
            case "vial":
            default:
                drawVial(c, size, title, strength, labelTheme, serif, sans);
                break;
        }
        return bmp;
    }

    private static void drawVial(Canvas c, int s, String title, String strength, String labelTheme, Typeface serif, Typeface sans) {
        c.save();
        c.rotate(-7f, s * 0.5f, s * 0.5f);

        // Brushed chrome cap
        RectF cap = new RectF(s * 0.37f, s * 0.14f, s * 0.63f, s * 0.25f);
        Paint capPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        capPaint.setShader(new LinearGradient(cap.left, 0, cap.right, 0,
                new int[]{0xFFB2C2B9, 0xFFF3F8F5, 0xFF9EB0A6}, new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(cap, 12f, 12f, capPaint);

        // Neck collar
        RectF neck = new RectF(s * 0.40f, s * 0.24f, s * 0.60f, s * 0.31f);
        Paint neckPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        neckPaint.setShader(new LinearGradient(neck.left, 0, neck.right, 0, 0xFF0A3D2C, 0xFF1A7A58, Shader.TileMode.CLAMP));
        c.drawRect(neck, neckPaint);

        // Emerald Glass Body
        RectF body = new RectF(s * 0.30f, s * 0.30f, s * 0.70f, s * 0.82f);
        Paint glassPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glassPaint.setShader(new LinearGradient(body.left, body.top, body.right, body.bottom,
                new int[]{0xFF0E5C43, 0xFF178762, 0xFF062A1E}, new float[]{0f, 0.38f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(body, 28f, 28f, glassPaint);

        // Specular vertical studio highlight
        Paint specPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        specPaint.setShader(new LinearGradient(s * 0.34f, 0, s * 0.41f, 0,
                new int[]{0x00FFFFFF, 0x66FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(s * 0.34f, s * 0.33f, s * 0.41f, s * 0.78f), 10f, 10f, specPaint);

        // Clinical Label
        drawLabelBand(c, new RectF(s * 0.31f, s * 0.42f, s * 0.69f, s * 0.70f), title, strength, labelTheme, serif, sans);

        // Floating orbiting capsules
        drawCapsule(c, s * 0.78f, s * 0.33f, 22f, -32f);
        drawCapsule(c, s * 0.22f, s * 0.65f, 19f, 38f);
        drawCapsule(c, s * 0.74f, s * 0.74f, 17f, 20f);
        c.restore();
    }

    private static void drawJar(Canvas c, int s, String title, String strength, String labelTheme, Typeface serif, Typeface sans) {
        // Brushed Titanium Lid
        RectF lid = new RectF(s * 0.28f, s * 0.19f, s * 0.72f, s * 0.31f);
        Paint lidPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        lidPaint.setShader(new LinearGradient(lid.left, 0, lid.right, 0,
                new int[]{0xFFABBBA0, 0xFFEAF2ED, 0xFF8CA096}, new float[]{0f, 0.35f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(lid, 16f, 16f, lidPaint);

        // Frosted Jar Body
        RectF body = new RectF(s * 0.24f, s * 0.30f, s * 0.76f, s * 0.80f);
        Paint jarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        jarPaint.setShader(new LinearGradient(body.left, body.top, body.right, body.bottom,
                new int[]{0xFF1A5E47, 0xFF287D5F, 0xFF0A2E22}, new float[]{0f, 0.38f, 1f}, Shader.TileMode.CLAMP));
        c.drawRoundRect(body, 32f, 32f, jarPaint);

        drawLabelBand(c, new RectF(s * 0.25f, s * 0.42f, s * 0.75f, s * 0.69f), title, strength, labelTheme, serif, sans);

        // Floating Softgels
        Paint gelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        gelPaint.setShader(new RadialGradient(s * 0.80f, s * 0.34f, 22f, 0xFFAEE8CB, 0xFF1F7A57, Shader.TileMode.CLAMP));
        c.save();
        c.rotate(24f, s * 0.80f, s * 0.34f);
        c.drawOval(new RectF(s * 0.74f, s * 0.30f, s * 0.86f, s * 0.38f), gelPaint);
        c.restore();

        c.save();
        c.rotate(-22f, s * 0.20f, s * 0.64f);
        c.drawOval(new RectF(s * 0.14f, s * 0.60f, s * 0.26f, s * 0.68f), gelPaint);
        c.restore();
    }

    private static void drawBlister(Canvas c, int s, String title, String strength, Typeface serif, Typeface sans) {
        // Carton Box
        c.save();
        c.rotate(-6f, s * 0.42f, s * 0.50f);
        RectF box = new RectF(s * 0.22f, s * 0.20f, s * 0.60f, s * 0.78f);
        Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        boxPaint.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom, 0xFFF3F8F5, 0xFFD9E6DE, Shader.TileMode.CLAMP));
        c.drawRoundRect(box, 18f, 18f, boxPaint);
        drawLabelBand(c, new RectF(s * 0.24f, s * 0.28f, s * 0.58f, s * 0.68f), title, strength, "ivory", serif, sans);
        c.restore();

        // Foil Blister Strip
        c.save();
        c.rotate(10f, s * 0.64f, s * 0.56f);
        RectF foil = new RectF(s * 0.48f, s * 0.31f, s * 0.80f, s * 0.81f);
        Paint foilPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        foilPaint.setShader(new LinearGradient(foil.left, foil.top, foil.right, foil.bottom, 0xFFE3ECE7, 0xFFB0C0B7, Shader.TileMode.CLAMP));
        c.drawRoundRect(foil, 14f, 14f, foilPaint);
        for (int r = 0; r < 3; r++) {
            for (int col = 0; col < 2; col++) {
                float cx = s * (0.57f + col * 0.14f);
                float cy = s * (0.41f + r * 0.14f);
                drawCapsule(c, cx, cy, 13f, 0f);
            }
        }
        c.restore();
    }

    private static void drawDropper(Canvas c, int s, String title, String strength, Typeface serif, Typeface sans) {
        c.save();
        c.rotate(5f, s * 0.5f, s * 0.5f);
        // Rubber Bulb
        Paint bulb = new Paint(Paint.ANTI_ALIAS_FLAG);
        bulb.setColor(0xFF152921);
        c.drawRoundRect(new RectF(s * 0.44f, s * 0.10f, s * 0.56f, s * 0.28f), 20f, 20f, bulb);

        // Chrome Collar
        Paint collar = new Paint(Paint.ANTI_ALIAS_FLAG);
        collar.setShader(new LinearGradient(s * 0.40f, 0, s * 0.60f, 0, 0xFFBAC9C0, 0xFFF4FAF6, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(s * 0.40f, s * 0.25f, s * 0.60f, s * 0.34f), 8f, 8f, collar);

        // Bottle
        RectF body = new RectF(s * 0.31f, s * 0.33f, s * 0.69f, s * 0.81f);
        Paint glass = new Paint(Paint.ANTI_ALIAS_FLAG);
        glass.setShader(new LinearGradient(body.left, body.top, body.right, body.bottom, 0xFF0E5E44, 0xFF072B1F, Shader.TileMode.CLAMP));
        c.drawRoundRect(body, 28f, 28f, glass);
        drawLabelBand(c, new RectF(s * 0.32f, s * 0.45f, s * 0.68f, s * 0.70f), title, strength, "emerald", serif, sans);

        // Mint droplets
        Paint drop = new Paint(Paint.ANTI_ALIAS_FLAG);
        drop.setColor(0xCC86D5B1);
        c.drawCircle(s * 0.77f, s * 0.36f, 12f, drop);
        c.drawCircle(s * 0.23f, s * 0.62f, 10f, drop);
        c.restore();
    }

    private static void drawInhaler(Canvas c, int s) {
        c.save();
        c.rotate(-6f, s * 0.5f, s * 0.5f);

        // Chrome Canister
        Paint can = new Paint(Paint.ANTI_ALIAS_FLAG);
        can.setShader(new LinearGradient(s * 0.36f, 0, s * 0.54f, 0, 0xFFAEBEB5, 0xFFF5FAF7, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(s * 0.36f, s * 0.14f, s * 0.54f, s * 0.38f), 14f, 14f, can);

        // Pearl Actuator Sleeve
        Paint sleeve = new Paint(Paint.ANTI_ALIAS_FLAG);
        sleeve.setShader(new LinearGradient(s * 0.33f, 0, s * 0.57f, 0, 0xFFEBF2EE, 0xFFD0DDD6, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(s * 0.33f, s * 0.32f, s * 0.57f, s * 0.78f), 22f, 22f, sleeve);

        // Emerald Mouthpiece Arm
        Paint arm = new Paint(Paint.ANTI_ALIAS_FLAG);
        arm.setShader(new LinearGradient(s * 0.38f, s * 0.60f, s * 0.75f, s * 0.78f, 0xFF0A3828, 0xFF147252, Shader.TileMode.CLAMP));
        c.drawRoundRect(new RectF(s * 0.36f, s * 0.60f, s * 0.75f, s * 0.78f), 18f, 18f, arm);

        // Band
        c.drawRoundRect(new RectF(s * 0.33f, s * 0.41f, s * 0.57f, s * 0.48f), 4f, 4f, arm);

        // Mist particles
        Paint mist = new Paint(Paint.ANTI_ALIAS_FLAG);
        mist.setColor(0xAA86D5B1);
        c.drawCircle(s * 0.81f, s * 0.66f, 8f, mist);
        c.drawCircle(s * 0.86f, s * 0.60f, 6f, mist);
        c.drawCircle(s * 0.84f, s * 0.73f, 5f, mist);
        c.restore();
    }

    private static void drawLabelBand(Canvas c, RectF r, String title, String strength, String variant, Typeface serif, Typeface sans) {
        boolean dark = !"ivory".equalsIgnoreCase(variant);
        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(dark ? 0xFF092219 : 0xFFF3F8F5);
        c.drawRoundRect(r, 10f, 10f, bg);

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(1.5f);
        border.setColor(dark ? 0x55D7ECE0 : 0x4409523D);
        c.drawRoundRect(r, 10f, 10f, border);

        Paint header = new Paint(Paint.ANTI_ALIAS_FLAG);
        header.setColor(dark ? 0x268FC4A3 : 0xFF0D6E52);
        c.drawRect(r.left, r.top, r.right, r.top + 16f, header);

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setColor(dark ? 0xFFF3F7F4 : 0xFF13231D);
        tp.setTextSize(17f);
        if (serif != null) tp.setTypeface(serif);
        String shortTitle = title.length() > 14 ? title.substring(0, 14) : title;
        c.drawText(shortTitle, r.centerX(), r.centerY() - 2f, tp);

        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        sp.setTextAlign(Paint.Align.CENTER);
        sp.setColor(dark ? 0xFFA8C9A5 : 0xFF1F4D3A);
        sp.setTextSize(10f);
        if (sans != null) sp.setTypeface(sans);
        String shortStrength = strength.length() > 18 ? strength.substring(0, 18) : strength;
        c.drawText(shortStrength, r.centerX(), r.centerY() + 16f, sp);
    }

    private static void drawCapsule(Canvas c, float cx, float cy, float size, float angle) {
        c.save();
        c.rotate(angle, cx, cy);
        Paint pTop = new Paint(Paint.ANTI_ALIAS_FLAG);
        pTop.setColor(0xFF0A3A2A);
        Paint pBot = new Paint(Paint.ANTI_ALIAS_FLAG);
        pBot.setColor(0xFF86D5B1);

        c.drawRoundRect(new RectF(cx - size * 0.42f, cy - size, cx + size * 0.42f, cy + 2f), size * 0.42f, size * 0.42f, pTop);
        c.drawRoundRect(new RectF(cx - size * 0.40f, cy - 2f, cx + size * 0.40f, cy + size), size * 0.40f, size * 0.40f, pBot);
        c.restore();
    }
}
