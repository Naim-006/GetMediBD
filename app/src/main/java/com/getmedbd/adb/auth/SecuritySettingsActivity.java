package com.getmedbd.adb.auth;

import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.auth.AuthSessionManager;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.session.CurrentSession;
import com.getmedbd.core.validation.Validator;
import com.getmedbd.databinding.ActivitySecuritySettingsBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Login & Security management for Email changes, one-time Phone OTP linking, and Password updates.
 */
public class SecuritySettingsActivity extends BaseActivity {

    private ActivitySecuritySettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySecuritySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        GlassMotionHelper.applyTopStatusInsets(binding.securityRoot, 8);
        GlassMotionHelper.attachSpringPress(binding.btnSecurityBack);
        GlassMotionHelper.attachSpringPress(binding.btnRequestEmailChange);
        GlassMotionHelper.attachSpringPress(binding.btnSendPhoneLinkOtp);
        GlassMotionHelper.attachSpringPress(binding.btnConfirmPhoneLinkOtp);
        GlassMotionHelper.attachSpringPress(binding.btnUpdatePassword);

        binding.btnSecurityBack.setOnClickListener(v -> finish());
        refreshSessionState();

        binding.btnRequestEmailChange.setOnClickListener(v -> handleEmailChange());
        binding.btnSendPhoneLinkOtp.setOnClickListener(v -> handleRequestPhoneOtp());
        binding.btnConfirmPhoneLinkOtp.setOnClickListener(v -> handleConfirmPhoneOtp());
        binding.btnUpdatePassword.setOnClickListener(v -> handlePasswordUpdate());
    }

    private void refreshSessionState() {
        CurrentSession s = AuthSessionManager.getInstance(this).getSession();
        if (s == null || s.isGuest()) {
            finish();
            return;
        }
        binding.tvSecurityEmailValue.setText(s.getEmail());
        binding.tvSecurityEmailBadge.setText(s.isEmailVerified() ? "Verified" : "Unverified");

        String phone = s.getPhone();
        binding.tvSecurityPhoneValue.setText(phone.isEmpty() ? "No mobile number linked yet" : phone);
        if (!phone.isEmpty() && binding.etLinkPhone.getText().toString().isEmpty()) {
            binding.etLinkPhone.setText(phone);
        }
        if (s.isPhoneVerified()) {
            binding.tvSecurityPhoneBadge.setText("Verified");
            binding.tvSecurityPhoneBadge.setBackgroundResource(R.drawable.bg_badge_accent);
            binding.tvSecurityPhoneBadge.setTextColor(ContextCompat.getColor(this, R.color.gm_accent_badge_text));
        } else {
            binding.tvSecurityPhoneBadge.setText("Unverified");
            binding.tvSecurityPhoneBadge.setBackgroundResource(R.drawable.bg_badge_warn);
            binding.tvSecurityPhoneBadge.setTextColor(ContextCompat.getColor(this, R.color.gm_warning));
        }
    }

    private void handleEmailChange() {
        String newEmail = binding.etNewEmail.getText() != null ? binding.etNewEmail.getText().toString().trim() : "";
        if (!Validator.isValidEmail(newEmail)) {
            showFeedback("Enter a valid email address.", true);
            return;
        }
        AuthSessionManager.getInstance(this).requestEmailChange(newEmail, new AuthSessionManager.SimpleCallback() {
            @Override
            public void onSuccess(@NonNull String message) {
                showFeedback(message, false);
                binding.etNewEmail.setText("");
            }

            @Override
            public void onError(@NonNull String message) {
                showFeedback(message, true);
            }
        });
    }

    private void handleRequestPhoneOtp() {
        String rawPhone = binding.etLinkPhone.getText() != null ? binding.etLinkPhone.getText().toString().trim() : "";
        String e164 = Validator.normalizeBangladeshE164(rawPhone);
        if (e164 == null) {
            showFeedback("Enter a valid Bangladesh mobile number (+8801XXXXXXXXX).", true);
            return;
        }
        AuthSessionManager.getInstance(this).requestPhoneLink(e164, new AuthSessionManager.SimpleCallback() {
            @Override
            public void onSuccess(@NonNull String message) {
                binding.layoutPhoneOtpConfirm.setVisibility(View.VISIBLE);
                showFeedback(message, false);
            }

            @Override
            public void onError(@NonNull String message) {
                showFeedback(message, true);
            }
        });
    }

    private void handleConfirmPhoneOtp() {
        String rawPhone = binding.etLinkPhone.getText() != null ? binding.etLinkPhone.getText().toString().trim() : "";
        String otp = binding.etPhoneLinkOtp.getText() != null ? binding.etPhoneLinkOtp.getText().toString().trim() : "";
        AuthSessionManager.getInstance(this).confirmPhoneLinkOtp(rawPhone, otp, new AuthSessionManager.SimpleCallback() {
            @Override
            public void onSuccess(@NonNull String message) {
                binding.layoutPhoneOtpConfirm.setVisibility(View.GONE);
                refreshSessionState();
                showFeedback(message, false);
            }

            @Override
            public void onError(@NonNull String message) {
                showFeedback(message, true);
            }
        });
    }

    private void handlePasswordUpdate() {
        String p1 = binding.etSecNewPassword.getText() != null ? binding.etSecNewPassword.getText().toString().trim() : "";
        String p2 = binding.etSecConfirmPassword.getText() != null ? binding.etSecConfirmPassword.getText().toString().trim() : "";
        if (!Validator.isStrongPassword(p1) || !p1.equals(p2)) {
            showFeedback("Passwords must match and contain at least 8 characters with letters and numbers.", true);
            return;
        }
        AuthSessionManager.getInstance(this).updatePassword(p1, new AuthSessionManager.SimpleCallback() {
            @Override
            public void onSuccess(@NonNull String message) {
                binding.etSecNewPassword.setText("");
                binding.etSecConfirmPassword.setText("");
                showFeedback(message, false);
            }

            @Override
            public void onError(@NonNull String message) {
                showFeedback(message, true);
            }
        });
    }

    private void showFeedback(@NonNull String msg, boolean error) {
        binding.tvSecurityFeedback.setText(msg);
        binding.tvSecurityFeedback.setTextColor(ContextCompat.getColor(this, error ? R.color.gm_error : R.color.gm_success));
        binding.tvSecurityFeedback.setVisibility(View.VISIBLE);
    }
}
