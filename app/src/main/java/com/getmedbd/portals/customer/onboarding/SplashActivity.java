package com.getmedbd.portals.customer.onboarding;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.dynamicanimation.animation.DynamicAnimation;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import com.getmedbd.core.auth.AuthResolution;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.databinding.ActivitySplashBinding;

/**
 * Brand Splash Screen restoring or silently refreshing valid Supabase session before
 * routing to either Welcome Role Entry or the user's backend-verified workspace.
 */
public class SplashActivity extends BaseActivity {

    private ActivitySplashBinding binding;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable navigateRunnable = () -> {
        if (isFinishing()) return;
        AuthSessionManager auth = AuthSessionManager.getInstance(this);
        CurrentSession existing = auth.restoreValidSession();
        if (existing != null && !existing.isGuest()) {
            NavigationCoordinator.routeForSession(this, existing);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
            return;
        }
        String refreshToken = auth.getSavedRefreshToken();
        if (refreshToken != null && !refreshToken.isEmpty()
                && com.getmedbd.core.auth.supabase.SupabaseAccessService.isConfigured()) {
            auth.refreshSavedSession(refreshToken, new AuthSessionManager.DetailedAuthCallback() {
                @Override
                public void onResolved(@NonNull AuthResolution resolution) {
                    if (isFinishing()) return;
                    NavigationCoordinator.routeForResolution(SplashActivity.this, resolution);
                    finish();
                }

                @Override
                public void onError(@NonNull String message) {
                    if (isFinishing()) return;
                    NavigationCoordinator.routeToWelcome(SplashActivity.this);
                    finish();
                }
            });
            return;
        }
        NavigationCoordinator.routeToWelcome(this);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        View emblem = binding.splashEmblemGroup;
        emblem.animate().alpha(1f).setDuration(480L).start();

        SpringForce spring = new SpringForce(1f)
                .setStiffness(SpringForce.STIFFNESS_LOW)
                .setDampingRatio(0.65f);
        new SpringAnimation(emblem, DynamicAnimation.SCALE_X, 1f).setSpring(spring).start();
        new SpringAnimation(emblem, DynamicAnimation.SCALE_Y, 1f).setSpring(spring).start();

        handler.postDelayed(navigateRunnable, 1100L);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(navigateRunnable);
        super.onDestroy();
    }
}
