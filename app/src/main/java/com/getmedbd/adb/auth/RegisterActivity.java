package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.databinding.ActivityRegisterBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.db.models.User;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Customer Registration Activity with full form validation and OTP handoff.
 */
public class RegisterActivity extends BaseActivity {

    public static final String EXTRA_SIGNUP_PORTAL = "extra_signup_portal";

    private ActivityRegisterBinding binding;
    private boolean passwordVisible = false;
    private com.getmedbd.core.session.PortalRole signupPortal = com.getmedbd.core.session.PortalRole.CUSTOMER;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String portalExtra = getIntent().getStringExtra(EXTRA_SIGNUP_PORTAL);
        if (portalExtra != null) {
            try {
                com.getmedbd.core.session.PortalRole parsed = com.getmedbd.core.session.PortalRole.valueOf(portalExtra);
                if (parsed == com.getmedbd.core.session.PortalRole.PHARMACY || parsed == com.getmedbd.core.session.PortalRole.RIDER) {
                    signupPortal = parsed;
                }
            } catch (IllegalArgumentException ignored) {}
        }

        GlassMotionHelper.applyTopStatusInsets(binding.registerContainer, 6);
        GlassMotionHelper.setupBlur(binding.registerGlassPanel, binding.registerBlurTarget, this, 22f);
        GlassMotionHelper.attachSpringPress(binding.btnRegisterBack);
        GlassMotionHelper.attachSpringPress(binding.btnRegContinue);

        binding.btnRegisterBack.setOnClickListener(v -> finish());
        binding.btnToggleRegPassword.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            binding.etRegPassword.setTransformationMethod(passwordVisible
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            binding.etRegPassword.setSelection(binding.etRegPassword.getText().length());
            binding.btnToggleRegPassword.setImageResource(passwordVisible
                    ? R.drawable.ic_gm_eye_off
                    : R.drawable.ic_gm_eye);
            binding.btnToggleRegPassword.setContentDescription(passwordVisible ? "Hide password" : "Show password");
        });

        binding.btnRegContinue.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        String name = binding.etRegName.getText() != null ? binding.etRegName.getText().toString().trim() : "";
        String phone = binding.etRegPhone.getText() != null ? binding.etRegPhone.getText().toString().trim() : "";
        String email = binding.etRegEmail.getText() != null ? binding.etRegEmail.getText().toString().trim() : "";
        String pass = binding.etRegPassword.getText() != null ? binding.etRegPassword.getText().toString().trim() : "";
        String confirmPass = binding.etRegConfirmPassword.getText() != null ? binding.etRegConfirmPassword.getText().toString().trim() : "";

        if (name.length() < 2) {
            showError("Please enter your full name.");
            return;
        }
        String e164Phone = Validator.normalizeBangladeshE164(phone);
        if (e164Phone == null) {
            showError("Enter a valid Bangladesh 01X mobile number.");
            return;
        }
        String normalizedEmail = Validator.normalizeEmail(email);
        if (!Validator.isValidEmail(normalizedEmail)) {
            showError("Enter a valid email address.");
            return;
        }
        if (!Validator.isStrongPassword(pass)) {
            showError("Password must be at least 8 characters and include letters and numbers.");
            return;
        }
        if (!pass.equals(confirmPass)) {
            showError("Passwords do not match.");
            return;
        }

        binding.tvRegError.setVisibility(View.GONE);
        binding.btnRegContinue.setEnabled(false);
        binding.btnRegContinue.setText("Creating account…");

        com.getmedbd.core.auth.AuthSessionManager.getInstance(this).registerAccount(
                name, e164Phone, normalizedEmail, pass, signupPortal,
                new com.getmedbd.core.auth.AuthSessionManager.DetailedAuthCallback() {
                    @Override
                    public void onResolved(com.getmedbd.core.auth.AuthResolution resolution) {
                        binding.btnRegContinue.setEnabled(true);
                        binding.btnRegContinue.setText("Create account");
                        if (resolution.outcome == com.getmedbd.core.auth.AuthResolution.Outcome.EMAIL_UNVERIFIED) {
                            Intent verify = new Intent(RegisterActivity.this, VerifyEmailActivity.class);
                            verify.putExtra(VerifyEmailActivity.EXTRA_EMAIL, normalizedEmail);
                            verify.putExtra(VerifyEmailActivity.EXTRA_PASSWORD, pass);
                            verify.putExtra(VerifyEmailActivity.EXTRA_PORTAL_ROLE, signupPortal.name());
                            startActivity(verify);
                            finish();
                        } else {
                            com.getmedbd.core.navigation.NavigationCoordinator.routeForResolution(
                                    RegisterActivity.this, resolution);
                            finish();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        binding.btnRegContinue.setEnabled(true);
                        binding.btnRegContinue.setText("Create account");
                        showError(message);
                    }
                });
    }

    private void showError(String msg) {
        binding.tvRegError.setText(msg);
        binding.tvRegError.setVisibility(View.VISIBLE);
    }
}
