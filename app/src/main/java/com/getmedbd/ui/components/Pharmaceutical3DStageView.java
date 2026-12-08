package com.getmedbd.ui.components;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

/**
 * Pure native Android interactive 3D pharmaceutical product presentation view.
 * Uses high-resolution transparent studio renders with multi-angle presets (front, threeQuarter,
 * top, detail), smooth touch-drag perspective tilt with spring return, zero-gravity levitation,
 * and gentle accelerometer parallax — zero WebView overhead.
 */
public class Pharmaceutical3DStageView extends FrameLayout implements SensorEventListener {

    private final ImageView productImageView;
    private final SpringAnimation springRotY;
    private final SpringAnimation springRotX;

    private String currentId = "hero";
    private String currentModelType = "vial";
    private String currentName = "GetMediBD";
    private String currentStrength = "Verified Rx";
    private String currentBrand = "Dhaka Care";
    private String currentLabelTheme = "emerald";
    private String currentPreset = "front";

    private float lastX = 0f;
    private float lastY = 0f;
    private float targetRotY = 0f;
    private float targetRotX = 0f;
    private boolean isDragging = false;

    private ObjectAnimator levitationAnimator;
    private SensorManager sensorManager;
    private Sensor accelSensor;

    public Pharmaceutical3DStageView(@NonNull Context context) {
        this(context, null);
    }

    public Pharmaceutical3DStageView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    @SuppressLint("ClickableViewAccessibility")
    public Pharmaceutical3DStageView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        productImageView = new ImageView(context);
        productImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        float density = getResources().getDisplayMetrics().density;
        productImageView.setCameraDistance(8000f * density);
        int pad = Math.round(16 * density);
        productImageView.setPadding(pad, pad, pad, pad);
        addView(productImageView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, Gravity.CENTER));

        SpringForce spring = new SpringForce(0f)
                .setStiffness(SpringForce.STIFFNESS_LOW)
                .setDampingRatio(0.65f);
        springRotY = new SpringAnimation(productImageView, DynamicAnimation.ROTATION_Y, 0f).setSpring(spring);
        springRotX = new SpringAnimation(productImageView, DynamicAnimation.ROTATION_X, 0f).setSpring(spring);

        setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    isDragging = true;
                    springRotY.cancel();
                    springRotX.cancel();
                    lastX = event.getX();
                    lastY = event.getY();
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getX() - lastX;
                    float dy = event.getY() - lastY;
                    lastX = event.getX();
                    lastY = event.getY();
                    targetRotY = Math.max(-36f, Math.min(36f, targetRotY + dx * 0.25f));
                    targetRotX = Math.max(-22f, Math.min(22f, targetRotX - dy * 0.18f));
                    productImageView.setRotationY(targetRotY);
                    productImageView.setRotationX(targetRotX);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    isDragging = false;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                    targetRotY = presetBaseRotY(currentPreset);
                    targetRotX = presetBaseRotX(currentPreset);
                    springRotY.animateToFinalPosition(targetRotY);
                    springRotX.animateToFinalPosition(targetRotX);
                    return true;
            }
            return false;
        });
    }

    public void setProduct(
            @NonNull String id,
            @NonNull String modelType,
            @NonNull String name,
            @NonNull String strength,
            @NonNull String brand,
            @NonNull String labelTheme
    ) {
        this.currentId = id;
        this.currentModelType = modelType;
        this.currentName = name;
        this.currentStrength = strength;
        this.currentBrand = brand;
        this.currentLabelTheme = labelTheme;
        renderCurrentBitmap();
    }

    public void setCameraPreset(@NonNull String preset) {
        this.currentPreset = preset;
        targetRotY = presetBaseRotY(preset);
        targetRotX = presetBaseRotX(preset);
        float targetScale = "detail".equals(preset) ? 1.12f : ("top".equals(preset) ? 0.94f : 1.0f);

        productImageView.animate()
                .scaleX(targetScale)
                .scaleY(targetScale)
                .setDuration(260L)
                .start();
        springRotY.animateToFinalPosition(targetRotY);
        springRotX.animateToFinalPosition(targetRotX);
        renderCurrentBitmap();
    }

    private void renderCurrentBitmap() {
        Bitmap bmp = Product3DSnapshotCache.getRender(
                getContext(),
                currentId + "_" + currentPreset,
                currentModelType,
                currentName,
                currentStrength,
                currentLabelTheme
        );
        productImageView.setImageBitmap(bmp);
    }

    private static float presetBaseRotY(String preset) {
        switch (preset) {
            case "threeQuarter":
                return -18f;
            case "detail":
                return 14f;
            case "top":
                return 0f;
            case "front":
            default:
                return 0f;
        }
    }

    private static float presetBaseRotX(String preset) {
        switch (preset) {
            case "top":
                return 22f;
            case "threeQuarter":
                return 6f;
            case "detail":
                return -6f;
            case "front":
            default:
                return 0f;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        levitationAnimator = GlassMotionHelper.startLevitation(productImageView);
        sensorManager = (SensorManager) getContext().getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (accelSensor != null) {
                sensorManager.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (levitationAnimator != null) {
            levitationAnimator.cancel();
            levitationAnimator = null;
        }
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        super.onDetachedFromWindow();
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (isDragging || event == null || event.values == null || event.values.length < 2) return;
        float gyroY = Math.max(-8f, Math.min(8f, -event.values[0] * 0.9f));
        float gyroX = Math.max(-6f, Math.min(6f, (event.values[1] - 4.5f) * 0.7f));
        productImageView.setRotationY(presetBaseRotY(currentPreset) + gyroY);
        productImageView.setRotationX(presetBaseRotX(currentPreset) + gyroX);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
