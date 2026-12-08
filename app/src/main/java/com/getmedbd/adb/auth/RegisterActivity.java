package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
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

    private ActivityRegisterBinding binding;
    private boolean passwordVisible = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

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
            binding.btnToggleRegPassword.setText(passwordVisible ? "Hide" : "Show");
        });

        binding.btnRegContinue.setOnClickListener(v -> attemptRegister());
    }

    private void attemptRegister() {
        String name = binding.etRegName.getText() != null ? binding.etRegName.getText().toString().trim() : "";
        String phone = binding.etRegPhone.getText() != null ? binding.etRegPhone.getText().toString().trim() : "";
        String email = binding.etRegEmail.getText() != null ? binding.etRegEmail.getText().toString().trim() : "";
        String pass = binding.etRegPassword.getText() != null ? binding.etRegPassword.getText().toString().trim() : "";

        if (name.length() < 2) {
            showError("Please enter your full name.");
            return;
        }
        if (!Validator.isValidBangladeshPhone(phone)) {
            showError("Enter a valid Bangladesh 01X mobile number.");
            return;
        }
        if (!Validator.isValidEmail(email)) {
            showError("Enter a valid email address.");
            return;
        }
        if (!Validator.isValidPassword(pass)) {
            showError("Password must be at least 6 characters.");
            return;
        }

        binding.tvRegError.setVisibility(View.GONE);
        User u = DemoEcosystemRepository.getInstance().getCurrentCustomer();
        u.setName(name);
        u.setPhone("+880 " + phone.replaceFirst("^0", ""));
        u.setEmail(email);
        DemoEcosystemRepository.getInstance().setGuestMode(false);

        Intent i = new Intent(this, OtpVerificationActivity.class);
        i.putExtra(OtpVerificationActivity.EXTRA_CONTACT, u.getPhone());
        i.putExtra(OtpVerificationActivity.EXTRA_MODE, OtpVerificationActivity.MODE_LOGIN);
        startActivity(i);
        finish();
    }

    private void showError(String msg) {
        binding.tvRegError.setText(msg);
        binding.tvRegError.setVisibility(View.VISIBLE);
    }
}
