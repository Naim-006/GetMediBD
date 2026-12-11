package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import com.getmedbd.R;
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
    private boolean authInFlight = false;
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
            binding.btnToggleLoginPassword.setImageResource(passwordVisible
                    ? R.drawable.ic_gm_eye_off
                    : R.drawable.ic_gm_eye);
            binding.btnToggleLoginPassword.setContentDescription(passwordVisible ? "Hide password" : "Show password");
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
        binding.tvLoginRoleBadge.setText(expectedRole.getDisplayName() + " login");
        binding.layoutCustomerAuthExtras.setVisibility(publicSignupAllowed ? View.VISIBLE : View.GONE);
        binding.btnGuestBrowse.setVisibility(isCustomer ? View.VISIBLE : View.GONE);
        binding.btnGoToRegister.setText(isCustomer
                ? "Create account"
                : ("Apply as " + expectedRole.getDisplayName()));
        binding.btnForgotPassword.setVisibility(View.VISIBLE);

        binding.tvLoginAccountHint.setVisibility(View.GONE);
        switch (expectedRole) {
            case PHARMACY:
                binding.tvLoginTitle.setText("Pharmacy sign in");
                binding.tvLoginSubtitle.setText("Use your verified pharmacy partner account");
                break;
            case RIDER:
                binding.tvLoginTitle.setText("Rider sign in");
                binding.tvLoginSubtitle.setText("Sign in to see your pickups and deliveries");
                break;
            case ADMIN:
                binding.tvLoginTitle.setText("Admin sign in");
                binding.tvLoginSubtitle.setText("Staff account required");
                break;
            case SUPER_ADMIN:
                binding.tvLoginTitle.setText("Super admin sign in");
                binding.tvLoginSubtitle.setText("Platform owner account required");
                break;
            case CUSTOMER:
            default:
                binding.tvLoginTitle.setText("Welcome back");
                binding.tvLoginSubtitle.setText("Sign in to order medicines and upload prescriptions");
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

        if (!ok || authInFlight) return;

        authInFlight = true;
        binding.loginButton.setEnabled(false);
        binding.loginButton.setText("Signing in…");

        try {
            AuthSessionManager.getInstance(this).authenticateDetailed(contact, pass, expectedRole, new AuthSessionManager.DetailedAuthCallback() {
                @Override
                public void onResolved(com.getmedbd.core.auth.AuthResolution resolution) {
                    authInFlight = false;
                    if (isFinishing() || isDestroyed() || binding == null) return;
                    binding.loginButton.setEnabled(true);
                    binding.loginButton.setText("Sign in");
                    if (resolution == null || resolution.outcome == null) {
                        showInlineError("Something went wrong. Please try again.");
                        return;
                    }

                    switch (resolution.outcome) {
                        case EMAIL_UNVERIFIED: {
                            android.content.Intent verify = new android.content.Intent(LoginActivity.this, VerifyEmailActivity.class);
                            verify.putExtra(VerifyEmailActivity.EXTRA_EMAIL, resolution.emailForVerification);
                            verify.putExtra(VerifyEmailActivity.EXTRA_PASSWORD, pass);
                            verify.putExtra(VerifyEmailActivity.EXTRA_PORTAL_ROLE, expectedRole.name());
                            startActivity(verify);
                            break;
                        }
                        case ROLE_DENIED: {
                            // Wrong-portal credentials or no access for this portal: keep user on sign-in screen.
                            String msg = resolution.message != null && !resolution.message.trim().isEmpty()
                                    ? resolution.message
                                    : com.getmedbd.core.errors.ErrorMapper.forPortalCredentialMismatch(expectedRole);
                            showInlineError(msg);
                            break;
                        }
                        case AUTHORIZED:
                            if (resolution.session == null) {
                                showInlineError("Sign-in succeeded but the session could not be loaded. Please try again.");
                                return;
                            }
                            NavigationCoordinator.routeForResolution(LoginActivity.this, resolution);
                            break;
                        case MFA_REQUIRED:
                        case PENDING_APPROVAL:
                        case ACTION_REQUIRED:
                        case SUSPENDED_OR_RESTRICTED:
                        case MULTI_ROLE_SELECT:
                            NavigationCoordinator.routeForResolution(LoginActivity.this, resolution);
                            break;
                        default:
                            showInlineError("Unable to complete sign-in. Please try again.");
                            break;
                    }
                }

                @Override
                public void onError(String message) {
                    authInFlight = false;
                    if (isFinishing() || isDestroyed() || binding == null) return;
                    binding.loginButton.setEnabled(true);
                    binding.loginButton.setText("Sign in");
                    showInlineError((message == null || message.trim().isEmpty())
                            ? "Sign in failed. Please try again."
                            : message);
                }
            });
        } catch (Exception e) {
            authInFlight = false;
            if (!isFinishing() && !isDestroyed() && binding != null) {
                binding.loginButton.setEnabled(true);
                binding.loginButton.setText("Sign in");
                showInlineError(com.getmedbd.core.errors.ErrorMapper.forUnexpectedFailure(e));
            }
        }
    }

    private void showInlineError(String message) {
        binding.tvLoginPasswordError.setVisibility(View.VISIBLE);
        binding.tvLoginPasswordError.setText(message);
        binding.tvLoginPasswordError.requestFocus();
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
