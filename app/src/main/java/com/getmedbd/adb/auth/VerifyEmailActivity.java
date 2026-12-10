package com.getmedbd.adb.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.auth.AuthResolution;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.databinding.ActivityVerifyEmailBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Mandatory Email Verification gate shown after signup or unconfirmed sign-in.
 * Enforces confirmation check via backend refresh/re-authentication before routing to workspaces.
 */
public class VerifyEmailActivity extends BaseActivity {

    public static final String EXTRA_EMAIL = "extra_email";
    public static final String EXTRA_PASSWORD = "extra_password";
    public static final String EXTRA_PORTAL_ROLE = "extra_portal_role";

    private ActivityVerifyEmailBinding binding;
    private String email = "";
    private String transientPassword = "";
    private PortalRole portalRole = PortalRole.CUSTOMER;
    private CountDownTimer resendTimer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVerifyEmailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        email = Validator.normalizeEmail(getIntent().getStringExtra(EXTRA_EMAIL));
        String p = getIntent().getStringExtra(EXTRA_PASSWORD);
        transientPassword = p != null ? p : "";
        String r = getIntent().getStringExtra(EXTRA_PORTAL_ROLE);
        if (r != null) {
            try { portalRole = PortalRole.valueOf(r); } catch (IllegalArgumentException ignored) {}
        }

        GlassMotionHelper.applyTopStatusInsets(binding.verifyEmailRoot, 8);
        GlassMotionHelper.attachSpringPress(binding.btnVerifyEmailBack);
        GlassMotionHelper.attachSpringPress(binding.btnIHaveVerified);
        GlassMotionHelper.attachSpringPress(binding.btnResendVerification);

        binding.tvVerifyEmailMessage.setText(
                "We sent a confirmation link to your email address. Tap the link in your inbox, then continue below."
        );
        binding.tvVerifyMaskedEmail.setText(Validator.maskEmail(email));

        binding.btnVerifyEmailBack.setOnClickListener(v -> finish());
        binding.btnVerifyUseDifferentAccount.setOnClickListener(v ->
                NavigationCoordinator.routeToRoleLogin(this, portalRole, true)
        );
        binding.btnResendVerification.setOnClickListener(v -> resendEmail());
        binding.btnIHaveVerified.setOnClickListener(v -> checkVerificationStatus());
    }

    private void resendEmail() {
        if (email.isEmpty()) {
            showFeedback("Return to Sign In to enter your email.", true);
            return;
        }
        binding.btnResendVerification.setEnabled(false);
        AuthSessionManager.getInstance(this).resendVerificationEmail(email, new AuthSessionManager.SimpleCallback() {
            @Override
            public void onSuccess(@NonNull String message) {
                showFeedback(message, false);
                startResendCooldown();
            }

            @Override
            public void onError(@NonNull String message) {
                binding.btnResendVerification.setEnabled(true);
                showFeedback(message, true);
            }
        });
    }

    private void startResendCooldown() {
        if (resendTimer != null) resendTimer.cancel();
        binding.btnResendVerification.setEnabled(false);
        resendTimer = new CountDownTimer(60_000L, 1_000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                binding.btnResendVerification.setText("Resend in " + (millisUntilFinished / 1000L) + "s");
            }

            @Override
            public void onFinish() {
                binding.btnResendVerification.setEnabled(true);
                binding.btnResendVerification.setText("Resend Verification Email");
            }
        }.start();
    }

    private void checkVerificationStatus() {
        AuthSessionManager auth = AuthSessionManager.getInstance(this);
        if (!email.isEmpty() && !transientPassword.isEmpty()) {
            binding.btnIHaveVerified.setEnabled(false);
            binding.btnIHaveVerified.setText("Checking...");
            auth.authenticateDetailed(email, transientPassword, portalRole, new AuthSessionManager.DetailedAuthCallback() {
                @Override
                public void onResolved(@NonNull AuthResolution resolution) {
                    binding.btnIHaveVerified.setEnabled(true);
                    binding.btnIHaveVerified.setText("I Have Verified Email");
                    if (resolution.outcome == AuthResolution.Outcome.EMAIL_UNVERIFIED) {
                        showFeedback("Email is not confirmed yet. Tap the confirmation link in your inbox first.", true);
                    } else {
                        NavigationCoordinator.routeForResolution(VerifyEmailActivity.this, resolution);
                    }
                }

                @Override
                public void onError(@NonNull String message) {
                    binding.btnIHaveVerified.setEnabled(true);
                    binding.btnIHaveVerified.setText("I Have Verified Email");
                    showFeedback(message, true);
                }
            });
            return;
        }
        NavigationCoordinator.routeToRoleLogin(this, portalRole, true);
    }

    private void showFeedback(@NonNull String text, boolean isError) {
        binding.tvVerifyEmailFeedback.setText(text);
        binding.tvVerifyEmailFeedback.setTextColor(ContextCompat.getColor(
                this, isError ? R.color.gm_error : R.color.gm_success));
        binding.tvVerifyEmailFeedback.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        if (resendTimer != null) resendTimer.cancel();
        super.onDestroy();
    }
}
