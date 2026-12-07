package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.dev.PortalSelectorActivity;
import com.getmedbd.core.navigation.PortalRouter;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.databinding.ActivityLoginBinding;
import com.getmedbd.db.demo.DemoEcosystemRepository;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Customer Login & Demo Role Entry Activity with inline validation,
 * password visibility toggle, Guest Browse, and 5-Portal Role Selector.
 */
public class LoginActivity extends BaseActivity {

    private ActivityLoginBinding binding;
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.loginContentContainer, 8);
        GlassMotionHelper.setupBlur(binding.loginGlassPanel, binding.loginBlurTarget, this, 22f);
        GlassMotionHelper.attachSpringPress(binding.loginButton);
        GlassMotionHelper.attachSpringPress(binding.btnGuestBrowse);
        GlassMotionHelper.attachSpringPress(binding.btnPreview3DShowcase);
        GlassMotionHelper.attachSpringPress(binding.btnLoginDevPortalSelector);

        binding.btnLoginDevPortalSelector.setOnClickListener(v ->
                startActivity(new Intent(this, PortalSelectorActivity.class))
        );

        binding.btnToggleLoginPassword.setOnClickListener(v -> {
            passwordVisible = !passwordVisible;
            binding.passwordEditText.setTransformationMethod(passwordVisible
                    ? HideReturnsTransformationMethod.getInstance()
                    : PasswordTransformationMethod.getInstance());
            binding.passwordEditText.setSelection(binding.passwordEditText.getText().length());
            binding.btnToggleLoginPassword.setText(passwordVisible ? "Hide" : "Show");
        });

        binding.loginButton.setOnClickListener(v -> attemptLogin());
        binding.btnGuestBrowse.setOnClickListener(v -> {
            DemoEcosystemRepository.getInstance().setGuestMode(true);
            PortalRouter.openCustomerPortal(this);
        });
        binding.btnPreview3DShowcase.setOnClickListener(v -> PortalRouter.open3DShowcasePreview(this));
        binding.btnForgotPassword.setOnClickListener(v -> startActivity(new Intent(this, ForgotPasswordActivity.class)));
        binding.btnGoToRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String contact = binding.emailEditText.getText() != null ? binding.emailEditText.getText().toString().trim() : "";
        String pass = binding.passwordEditText.getText() != null ? binding.passwordEditText.getText().toString().trim() : "";

        boolean ok = true;
        if (!Validator.isValidPhoneOrEmail(contact)) {
            binding.tvLoginPhoneError.setVisibility(View.VISIBLE);
            binding.tvLoginPhoneError.setText("Enter a valid +880 mobile number or email");
            ok = false;
        } else {
            binding.tvLoginPhoneError.setVisibility(View.GONE);
        }

        if (!Validator.isValidPassword(pass)) {
            binding.tvLoginPasswordError.setVisibility(View.VISIBLE);
            binding.tvLoginPasswordError.setText("Password must be at least 6 characters");
            ok = false;
        } else {
            binding.tvLoginPasswordError.setVisibility(View.GONE);
        }

        if (!ok) return;

        DemoEcosystemRepository.getInstance().setGuestMode(false);
        Intent otpIntent = new Intent(this, OtpVerificationActivity.class);
        otpIntent.putExtra(OtpVerificationActivity.EXTRA_CONTACT, contact);
        otpIntent.putExtra(OtpVerificationActivity.EXTRA_MODE, OtpVerificationActivity.MODE_LOGIN);
        startActivity(otpIntent);
    }
}
