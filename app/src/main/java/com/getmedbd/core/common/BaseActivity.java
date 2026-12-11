package com.getmedbd.core.common;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.notifications.PushTokens;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.theme.ThemeManager;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.remote.supabase.SupabaseRealtimeClient;
import com.getmedbd.portals.rider.data.RiderRepository;

/**
 * Base activity enforcing:
 * 1) Role & session access control before portal UI renders
 * 2) Edge-to-edge transparent status & navigation bars with light-first icon contrast.
 */
public abstract class BaseActivity extends AppCompatActivity {

    private boolean portalAccessGranted = true;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DemoEcosystemRepository.getInstance().attachContext(this);
        RiderRepository.getInstance().attachContext(this);
        portalAccessGranted = NavigationCoordinator.enforceAccessOrRedirect(
                this, requiredPortalRole(), allowGuestAccess()
        );
        if (!portalAccessGranted) {
            finish();
            return;
        }
        configureEdgeToEdge(forceLightSystemBarIcons());
        DemoEcosystemRepository.getInstance().refreshFromRemote(false);
        if (requiredPortalRole() != null) {
            SupabaseRealtimeClient.getInstance().connect(this);
        }
    }

    /**
     * Subclasses for protected portals return their required PortalRole.
     * Null means public entry/onboarding/auth screen.
     */
    @Nullable
    protected PortalRole requiredPortalRole() {
        return null;
    }

    /**
     * Only public Customer browsing screens override this to true.
     */
    protected boolean allowGuestAccess() {
        return false;
    }

    @Override
    protected void onStart() {
        super.onStart();
        PushTokens.sync(this);
    }

    protected boolean isPortalAccessGranted() {
        return portalAccessGranted && !isFinishing();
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

    protected void showLoading() {}

    protected void hideLoading() {}
}
