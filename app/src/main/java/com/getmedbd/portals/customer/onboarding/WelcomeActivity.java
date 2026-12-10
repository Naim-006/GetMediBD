package com.getmedbd.portals.customer.onboarding;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import com.getmedbd.R;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.theme.ThemeManager;
import com.getmedbd.databinding.ActivityWelcomeBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Unified Welcome & Role Selection Entry Screen:
 * - Exactly 4 visible entry cards: Customer, Explore as Guest, Pharmacy, Rider
 * - Hidden 5-consecutive-tap reveal on brand emblem for Admin Login & Super Admin Login.
 */
public class WelcomeActivity extends BaseActivity {

    private static final int REQUIRED_ADMIN_TAPS = 5;
    private static final long TAP_RESET_WINDOW_MS = 2200L;

    private ActivityWelcomeBinding binding;
    private int logoTapCount = 0;
    private long lastTapTimeMs = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWelcomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.welcomeRootContainer, 10);
        GlassMotionHelper.attachSpringPress(binding.btnWelcomeThemeToggle);
        GlassMotionHelper.attachSpringPress(binding.ivWelcomeBrandLogo);
        GlassMotionHelper.attachSpringPress(binding.cardRoleCustomer);
        GlassMotionHelper.attachSpringPress(binding.cardRoleGuest);
        GlassMotionHelper.attachSpringPress(binding.cardRolePharmacy);
        GlassMotionHelper.attachSpringPress(binding.cardRoleRider);
        GlassMotionHelper.attachSpringPress(binding.btnHiddenAdminLogin);
        GlassMotionHelper.attachSpringPress(binding.btnHiddenSuperAdminLogin);
        GlassMotionHelper.staggerChildren(binding.welcomeRootContainer);

        updateThemeButtonUi();
        binding.btnWelcomeThemeToggle.setOnClickListener(v -> {
            ThemeManager.toggleTheme(this);
            recreate();
        });

        binding.cardRoleCustomer.setOnClickListener(v ->
                NavigationCoordinator.routeToRoleLogin(this, PortalRole.CUSTOMER, false)
        );

        binding.cardRoleGuest.setOnClickListener(v -> {
            CurrentSession guest = AuthSessionManager.getInstance(this).startGuestSession();
            NavigationCoordinator.routeForSession(this, guest);
        });

        binding.cardRolePharmacy.setOnClickListener(v ->
                NavigationCoordinator.routeToRoleLogin(this, PortalRole.PHARMACY, false)
        );

        binding.cardRoleRider.setOnClickListener(v ->
                NavigationCoordinator.routeToRoleLogin(this, PortalRole.RIDER, false)
        );

        // Hidden 5 consecutive taps on brand logo reveal Admin & Super Admin options
        binding.ivWelcomeBrandLogo.setOnClickListener(v -> handleHiddenAdminGesture());

        binding.btnHiddenAdminLogin.setOnClickListener(v ->
                NavigationCoordinator.routeToRoleLogin(this, PortalRole.ADMIN, false)
        );

        binding.btnHiddenSuperAdminLogin.setOnClickListener(v ->
                NavigationCoordinator.routeToRoleLogin(this, PortalRole.SUPER_ADMIN, false)
        );
    }

    private void updateThemeButtonUi() {
        boolean dark = ThemeManager.isDarkBotanical(this);
        binding.ivWelcomeThemeIcon.setImageResource(dark ? R.drawable.ic_gm_sun : R.drawable.ic_gm_moon);
        binding.tvWelcomeThemeLabel.setText(dark ? "Light Glass" : "Dark Glass");
    }

    private void handleHiddenAdminGesture() {
        long now = System.currentTimeMillis();
        if (now - lastTapTimeMs > TAP_RESET_WINDOW_MS) {
            logoTapCount = 0;
        }
        lastTapTimeMs = now;
        logoTapCount++;

        updateTapPips(logoTapCount);

        if (logoTapCount >= REQUIRED_ADMIN_TAPS) {
            logoTapCount = 0;
            binding.layoutWelcomeTapPips.setVisibility(View.INVISIBLE);
            boolean currentlyHidden = binding.layoutHiddenAdminAccess.getVisibility() != View.VISIBLE;
            binding.layoutHiddenAdminAccess.setVisibility(currentlyHidden ? View.VISIBLE : View.GONE);
            if (currentlyHidden) {
                GlassMotionHelper.animateEntrance(binding.layoutHiddenAdminAccess, 0);
                Toast.makeText(this, "Administrative sign-in options unlocked.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateTapPips(int count) {
        if (count <= 0) {
            binding.layoutWelcomeTapPips.setVisibility(View.INVISIBLE);
            return;
        }
        binding.layoutWelcomeTapPips.setVisibility(View.VISIBLE);
        View[] pips = new View[]{binding.pipTap1, binding.pipTap2, binding.pipTap3, binding.pipTap4, binding.pipTap5};
        for (int i = 0; i < pips.length; i++) {
            pips[i].setBackgroundResource(i < count ? R.drawable.bg_pill_primary : R.drawable.bg_pill_glass);
        }
    }
}
