package com.getmedbd.core.common;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getmedbd.core.theme.ThemeManager;

/**
 * Base activity enforcing full edge-to-edge transparent status & navigation bars
 * and adaptive light/dark system bar icon contrast.
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        configureEdgeToEdge(forceLightSystemBarIcons());
    }

    protected boolean forceLightSystemBarIcons() {
        return false;
    }

    protected void configureEdgeToEdge(boolean alwaysLightIcons) {
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        View decorView = getWindow().getDecorView();
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), decorView);
        if (controller != null) {
            boolean useDarkIcons = !alwaysLightIcons && !ThemeManager.isDarkBotanical(this);
            controller.setAppearanceLightStatusBars(useDarkIcons);
            controller.setAppearanceLightNavigationBars(useDarkIcons);
        }
    }

    protected void showLoading() {
        // Subclasses can override to drive GlassSkeletonLoader visibility
    }

    protected void hideLoading() {
        // Subclasses can override to drive GlassSkeletonLoader visibility
    }
}
