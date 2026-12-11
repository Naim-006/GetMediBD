package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.databinding.ActivityForgotPasswordBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Forgot Password & Password Reset UI Activity.
 */
public class ForgotPasswordActivity extends BaseActivity {

    public static final String EXTRA_SHOW_RESET_FORM = "extra_show_reset_form";
    public static final String EXTRA_RECOVERY_TOKEN = "extra_recovery_token";

    private ActivityForgotPasswordBinding binding;
    private String recoveryAccessToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityForgotPasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.forgotContainer, 6);
        GlassMotionHelper.setupBlur(binding.forgotGlassPanel, binding.forgotBlurTarget, this, 22f);
        GlassMotionHelper.attachSpringPress(binding.btnForgotBack);
        GlassMotionHelper.attachSpringPress(binding.btnForgotSend);
        GlassMotionHelper.attachSpringPress(binding.btnResetSave);

        binding.btnForgotBack.setOnClickListener(v -> finish());

        recoveryAccessToken = getIntent().getStringExtra(EXTRA_RECOVERY_TOKEN);
        boolean resetMode = getIntent().getBooleanExtra(EXTRA_SHOW_RESET_FORM, false);
        if (resetMode) {
            binding.tvForgotTitle.setText("Set New Password");
            binding.tvForgotSub.setText("Choose a strong password for your GetMediBD account");
            binding.layoutForgotStep1.setVisibility(View.GONE);
            binding.layoutForgotReset.setVisibility(View.VISIBLE);
        }

        binding.btnForgotSend.setOnClickListener(v -> {
            String contact = binding.etForgotContact.getText() != null ? binding.etForgotContact.getText().toString().trim() : "";
            if (!Validator.isValidEmail(contact)) {
                binding.tvForgotFeedback.setText("Enter your registered email address for password recovery.");
                binding.tvForgotFeedback.setTextColor(ContextCompat.getColor(this, R.color.gm_error));
                binding.tvForgotFeedback.setVisibility(View.VISIBLE);
                return;
            }
            binding.btnForgotSend.setEnabled(false);
            com.getmedbd.core.auth.AuthSessionManager.getInstance(this).sendPasswordRecoveryEmail(
                    contact,
                    new com.getmedbd.core.auth.AuthSessionManager.SimpleCallback() {
                        @Override
                        public void onSuccess(String message) {
                            binding.btnForgotSend.setEnabled(true);
                            binding.tvForgotFeedback.setText(message);
                            binding.tvForgotFeedback.setTextColor(ContextCompat.getColor(ForgotPasswordActivity.this, R.color.gm_success));
                            binding.tvForgotFeedback.setVisibility(View.VISIBLE);
                        }

                        @Override
                        public void onError(String message) {
                            binding.btnForgotSend.setEnabled(true);
                            binding.tvForgotFeedback.setText(message);
                            binding.tvForgotFeedback.setTextColor(ContextCompat.getColor(ForgotPasswordActivity.this, R.color.gm_error));
                            binding.tvForgotFeedback.setVisibility(View.VISIBLE);
                        }
                    }
            );
        });

        binding.btnResetSave.setOnClickListener(v -> {
            String p1 = binding.etResetNewPass.getText() != null ? binding.etResetNewPass.getText().toString().trim() : "";
            String p2 = binding.etResetConfirmPass.getText() != null ? binding.etResetConfirmPass.getText().toString().trim() : "";
            if (!Validator.isStrongPassword(p1) || !p1.equals(p2)) {
                binding.tvForgotFeedback.setText("Passwords must match and contain 8+ characters with letters and numbers.");
                binding.tvForgotFeedback.setTextColor(ContextCompat.getColor(this, R.color.gm_error));
                binding.tvForgotFeedback.setVisibility(View.VISIBLE);
                return;
            }
            if (recoveryAccessToken != null && !recoveryAccessToken.isEmpty()) {
                binding.btnResetSave.setEnabled(false);
                com.getmedbd.core.auth.AuthSessionManager.getInstance(this).updateRecoveryPassword(
                        recoveryAccessToken, p1,
                        new com.getmedbd.core.auth.AuthSessionManager.SimpleCallback() {
                            @Override
                            public void onSuccess(String message) {
                                Toast.makeText(ForgotPasswordActivity.this, "Password updated. Sign in with your new password.", Toast.LENGTH_LONG).show();
                                com.getmedbd.core.navigation.NavigationCoordinator.routeToWelcome(ForgotPasswordActivity.this);
                                finish();
                            }

                            @Override
                            public void onError(String message) {
                                binding.btnResetSave.setEnabled(true);
                                binding.tvForgotFeedback.setText(message);
                                binding.tvForgotFeedback.setTextColor(ContextCompat.getColor(ForgotPasswordActivity.this, R.color.gm_error));
                                binding.tvForgotFeedback.setVisibility(View.VISIBLE);
                            }
                        }
                );
            } else {
                Toast.makeText(this, "Open the password reset link from your email first.", Toast.LENGTH_LONG).show();
            }
        });
    }
}
