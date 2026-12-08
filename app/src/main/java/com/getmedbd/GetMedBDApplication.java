package com.getmedbd;

import android.app.Application;
import com.getmedbd.core.theme.ThemeManager;

/**
 * Application entry point initializing the GetMediBD dual-theme engine
 * (Dark Botanical Glass default / Editorial Sage Light).
 */
public class GetMedBDApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.applySavedTheme(this);
    }
}
