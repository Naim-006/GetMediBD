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

    private ActivityForgotPasswordBinding binding;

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

        boolean resetMode = getIntent().getBooleanExtra(EXTRA_SHOW_RESET_FORM, false);
        if (resetMode) {
            binding.tvForgotTitle.setText("Set New Password");
            binding.tvForgotSub.setText("Choose a new password for your GetMediBD account");
            binding.layoutForgotStep1.setVisibility(View.GONE);
            binding.layoutForgotReset.setVisibility(View.VISIBLE);
        }

        binding.btnForgotSend.setOnClickListener(v -> {
            String contact = binding.etForgotContact.getText() != null ? binding.etForgotContact.getText().toString().trim() : "";
            if (!Validator.isValidPhoneOrEmail(contact)) {
                binding.tvForgotFeedback.setText("Enter a valid +880 mobile number or email.");
                binding.tvForgotFeedback.setTextColor(ContextCompat.getColor(this, R.color.gm_error));
                binding.tvForgotFeedback.setVisibility(View.VISIBLE);
                return;
            }
            Intent otp = new Intent(this, OtpVerificationActivity.class);
            otp.putExtra(OtpVerificationActivity.EXTRA_CONTACT, contact);
            otp.putExtra(OtpVerificationActivity.EXTRA_MODE, OtpVerificationActivity.MODE_RESET);
            startActivity(otp);
            finish();
        });

        binding.btnResetSave.setOnClickListener(v -> {
            String p1 = binding.etResetNewPass.getText() != null ? binding.etResetNewPass.getText().toString().trim() : "";
            String p2 = binding.etResetConfirmPass.getText() != null ? binding.etResetConfirmPass.getText().toString().trim() : "";
            if (!Validator.isValidPassword(p1) || !p1.equals(p2)) {
                binding.tvForgotFeedback.setText("Passwords must match and be at least 6 characters.");
                binding.tvForgotFeedback.setTextColor(ContextCompat.getColor(this, R.color.gm_error));
                binding.tvForgotFeedback.setVisibility(View.VISIBLE);
                return;
            }
            Toast.makeText(this, "Demo password updated — please sign in.", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
