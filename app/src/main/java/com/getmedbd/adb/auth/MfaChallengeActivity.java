package com.getmedbd.adb.auth;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import com.getmedbd.core.auth.AuthResolution;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.databinding.ActivityMfaChallengeBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * TOTP MFA challenge screen required for Admin & SuperAdmin sessions with enrolled MFA factors.
 */
public class MfaChallengeActivity extends BaseActivity {

    public static final String EXTRA_FACTOR_ID = "extra_factor_id";
    public static final String EXTRA_PENDING_SESSION = "extra_pending_session";

    private ActivityMfaChallengeBinding binding;
    private String factorId = "";
    private CurrentSession pendingSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMfaChallengeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        factorId = getIntent().getStringExtra(EXTRA_FACTOR_ID);
        pendingSession = (CurrentSession) getIntent().getSerializableExtra(EXTRA_PENDING_SESSION);

        GlassMotionHelper.applyTopStatusInsets(binding.mfaChallengeRoot, 8);
        GlassMotionHelper.attachSpringPress(binding.btnMfaBack);
        GlassMotionHelper.attachSpringPress(binding.btnMfaVerify);

        binding.btnMfaBack.setOnClickListener(v -> finish());
        binding.btnMfaVerify.setOnClickListener(v -> submitCode());
    }

    private void submitCode() {
        String code = binding.etMfaCode.getText() != null ? binding.etMfaCode.getText().toString().trim() : "";
        if (code.length() < 6 || pendingSession == null || factorId == null || factorId.isEmpty()) {
            binding.tvMfaError.setText("Enter the 6-digit code from your authenticator app.");
            binding.tvMfaError.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvMfaError.setVisibility(View.GONE);
        binding.btnMfaVerify.setEnabled(false);
        binding.btnMfaVerify.setText("Verifying...");

        AuthSessionManager.getInstance(this).verifyAdminMfaChallenge(
                pendingSession, factorId, code,
                new AuthSessionManager.DetailedAuthCallback() {
                    @Override
                    public void onResolved(@NonNull AuthResolution resolution) {
                        binding.btnMfaVerify.setEnabled(true);
                        binding.btnMfaVerify.setText("Verify & Continue");
                        NavigationCoordinator.routeForResolution(MfaChallengeActivity.this, resolution);
                    }

                    @Override
                    public void onError(@NonNull String message) {
                        binding.btnMfaVerify.setEnabled(true);
                        binding.btnMfaVerify.setText("Verify & Continue");
                        binding.tvMfaError.setText(message);
                        binding.tvMfaError.setVisibility(View.VISIBLE);
                    }
                }
        );
    }
}
