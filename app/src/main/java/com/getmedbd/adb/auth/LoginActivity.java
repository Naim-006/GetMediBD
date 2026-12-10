package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import com.getmedbd.BuildConfig;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.NavigationCoordinator;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.session.PortalRole;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.databinding.ActivityLoginBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Role-Scoped Sign In Activity validating credentials against authoritative role & account status.
 * Client role UI strictly informs expected portal; backend/resolver verification prevents privilege escalation.
 */
public class LoginActivity extends BaseActivity {

    public static final String EXTRA_EXPECTED_ROLE = "extra_expected_role";

    private ActivityLoginBinding binding;
    private boolean passwordVisible = false;
    private PortalRole expectedRole = PortalRole.CUSTOMER;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        expectedRole = parseRole(getIntent().getStringExtra(EXTRA_EXPECTED_ROLE));
        configureRoleHeader();

        GlassMotionHelper.applyTopStatusInsets(binding.loginContentContainer, 8);
        GlassMotionHelper.setupBlur(binding.loginGlassPanel, binding.loginBlurTarget, this, 16f);
        GlassMotionHelper.attachSpringPress(binding.btnLoginBack);
        GlassMotionHelper.attachSpringPress(binding.loginButton);
        GlassMotionHelper.attachSpringPress(binding.btnGuestBrowse);

        binding.btnLoginBack.setOnClickListener(v -> finish());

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
            CurrentSession guest = AuthSessionManager.getInstance(this).startGuestSession();
            NavigationCoordinator.routeForSession(this, guest);
        });
        binding.btnForgotPassword.setOnClickListener(v -> startActivity(new Intent(this, ForgotPasswordActivity.class)));
        binding.btnGoToRegister.setOnClickListener(v -> {
            Intent reg = new Intent(this, RegisterActivity.class);
            if (expectedRole == PortalRole.PHARMACY || expectedRole == PortalRole.RIDER) {
                reg.putExtra(RegisterActivity.EXTRA_SIGNUP_PORTAL, expectedRole.name());
            } else {
                reg.putExtra(RegisterActivity.EXTRA_SIGNUP_PORTAL, PortalRole.CUSTOMER.name());
            }
            startActivity(reg);
        });
    }

    private void configureRoleHeader() {
        boolean isCustomer = expectedRole == PortalRole.CUSTOMER;
        boolean publicSignupAllowed = expectedRole == PortalRole.CUSTOMER
                || expectedRole == PortalRole.PHARMACY
                || expectedRole == PortalRole.RIDER;
        binding.tvLoginRoleBadge.setText((expectedRole.getDisplayName() + " Portal").toUpperCase());
        binding.layoutCustomerAuthExtras.setVisibility(publicSignupAllowed ? View.VISIBLE : View.GONE);
        binding.btnGuestBrowse.setVisibility(isCustomer ? View.VISIBLE : View.GONE);
        binding.btnGoToRegister.setText(isCustomer
                ? "Create Customer Account"
                : ("Apply as " + expectedRole.getDisplayName()));
        binding.btnForgotPassword.setVisibility(View.VISIBLE);

        switch (expectedRole) {
            case PHARMACY:
                binding.tvLoginTitle.setText("Pharmacy Partner Sign In");
                binding.tvLoginSubtitle.setText("Sign in with your verified Dhaka pharmacy partner credentials");
                if (BuildConfig.DEBUG) {
                    binding.tvLoginAccountHint.setVisibility(View.VISIBLE);
                    binding.tvLoginAccountHint.setText("Debug partner sample: lazz@getmedibd.com or tamanna@getmedibd.com (6+ chars)");
                }
                break;
            case RIDER:
                binding.tvLoginTitle.setText("Rider Partner Sign In");
                binding.tvLoginSubtitle.setText("Sign in to manage active medicine pickups & deliveries");
                if (BuildConfig.DEBUG) {
                    binding.tvLoginAccountHint.setVisibility(View.VISIBLE);
                    binding.tvLoginAccountHint.setText("Debug rider sample: jhuma@getmedbd.com (6+ chars)");
                }
                break;
            case ADMIN:
                binding.tvLoginTitle.setText("Operations Admin Sign In");
                binding.tvLoginSubtitle.setText("Restricted administrative credentials required");
                binding.tvLoginAccountHint.setVisibility(View.GONE);
                break;
            case SUPER_ADMIN:
                binding.tvLoginTitle.setText("Super Admin Sign In");
                binding.tvLoginSubtitle.setText("Platform governance verification required");
                binding.tvLoginAccountHint.setVisibility(View.GONE);
                break;
            case CUSTOMER:
            default:
                binding.tvLoginTitle.setText("Customer Sign In");
                binding.tvLoginSubtitle.setText("Sign in to order verified medicines & upload prescriptions");
                if (BuildConfig.DEBUG) {
                    binding.tvLoginAccountHint.setVisibility(View.VISIBLE);
                    binding.tvLoginAccountHint.setText("Debug sample: +880 1712-449820 or naim@getmedibd.com (6+ chars)");
                }
                break;
        }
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

        binding.loginButton.setEnabled(false);
        binding.loginButton.setText("Verifying...");

        AuthSessionManager.getInstance(this).authenticateDetailed(contact, pass, expectedRole, new AuthSessionManager.DetailedAuthCallback() {
            @Override
            public void onResolved(com.getmedbd.core.auth.AuthResolution resolution) {
                binding.loginButton.setEnabled(true);
                binding.loginButton.setText("Sign In");
                if (resolution.outcome == com.getmedbd.core.auth.AuthResolution.Outcome.EMAIL_UNVERIFIED) {
                    android.content.Intent verify = new android.content.Intent(LoginActivity.this, VerifyEmailActivity.class);
                    verify.putExtra(VerifyEmailActivity.EXTRA_EMAIL, resolution.emailForVerification);
                    verify.putExtra(VerifyEmailActivity.EXTRA_PASSWORD, pass);
                    verify.putExtra(VerifyEmailActivity.EXTRA_PORTAL_ROLE, expectedRole.name());
                    startActivity(verify);
                } else {
                    NavigationCoordinator.routeForResolution(LoginActivity.this, resolution);
                }
            }

            @Override
            public void onError(String message) {
                binding.loginButton.setEnabled(true);
                binding.loginButton.setText("Sign In");
                binding.tvLoginPasswordError.setVisibility(View.VISIBLE);
                binding.tvLoginPasswordError.setText(message);
            }
        });
    }

    private PortalRole parseRole(String raw) {
        if (raw == null) return PortalRole.CUSTOMER;
        try {
            PortalRole r = PortalRole.valueOf(raw);
            return r == PortalRole.GUEST ? PortalRole.CUSTOMER : r;
        } catch (IllegalArgumentException e) {
            return PortalRole.CUSTOMER;
        }
    }
}
