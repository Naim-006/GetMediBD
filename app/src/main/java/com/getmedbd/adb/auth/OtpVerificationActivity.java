package com.getmedbd.adb.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.core.content.ContextCompat;
import com.getmedbd.R;
import com.getmedbd.core.common.BaseActivity;
import com.getmedbd.core.navigation.PortalRouter;
import com.getmedbd.databinding.ActivityOtpVerificationBinding;
import com.getmedbd.ui.components.GlassMotionHelper;

/**
 * Animated 6-box OTP Verification Screen supporting Login and Password Reset flows.
 */
public class OtpVerificationActivity extends BaseActivity {

    public static final String EXTRA_CONTACT = "extra_contact";
    public static final String EXTRA_MODE = "extra_mode";
    public static final String MODE_LOGIN = "login";
    public static final String MODE_RESET = "reset";

    private ActivityOtpVerificationBinding binding;
    private final EditText[] boxes = new EditText[6];
    private String mode = MODE_LOGIN;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityOtpVerificationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String contact = getIntent().getStringExtra(EXTRA_CONTACT);
        String passedMode = getIntent().getStringExtra(EXTRA_MODE);
        if (passedMode != null) mode = passedMode;

        binding.tvOtpSubtitle.setText("Enter the 6-digit demo code sent to " + (contact != null ? contact : "+880 1712-449820"));

        GlassMotionHelper.applyTopStatusInsets(binding.otpContainer, 6);
        GlassMotionHelper.setupBlur(binding.otpGlassPanel, binding.otpBlurTarget, this, 22f);
        GlassMotionHelper.attachSpringPress(binding.btnOtpBack);
        GlassMotionHelper.attachSpringPress(binding.btnOtpVerify);

        binding.btnOtpBack.setOnClickListener(v -> finish());
        buildOtpBoxes();

        binding.btnOtpResend.setOnClickListener(v -> {
            String demo = "482910";
            for (int i = 0; i < 6; i++) boxes[i].setText(String.valueOf(demo.charAt(i)));
            Toast.makeText(this, "Demo OTP resent: 482910", Toast.LENGTH_SHORT).show();
        });

        binding.btnOtpVerify.setOnClickListener(v -> verify());
    }

    private void buildOtpBoxes() {
        binding.otpBoxesRow.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        String demo = "482910";
        for (int i = 0; i < 6; i++) {
            final int idx = i;
            EditText et = new EditText(this);
            et.setBackgroundResource(R.drawable.bg_glass_subtle);
            et.setGravity(Gravity.CENTER);
            et.setInputType(InputType.TYPE_CLASS_NUMBER);
            et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1)});
            et.setTextColor(ContextCompat.getColor(this, R.color.gm_text_primary));
            et.setTextSize(18f);
            et.setText(String.valueOf(demo.charAt(i)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(44 * d), Math.round(52 * d));
            lp.setMarginEnd(i < 5 ? Math.round(7 * d) : 0);
            et.setLayoutParams(lp);
            et.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) {
                    if (s.length() == 1) {
                        GlassMotionHelper.popScale(et);
                        if (idx < 5) boxes[idx + 1].requestFocus();
                    }
                }
            });
            boxes[i] = et;
            binding.otpBoxesRow.addView(et);
        }
    }

    private void verify() {
        StringBuilder code = new StringBuilder();
        for (EditText b : boxes) {
            code.append(b.getText() != null ? b.getText().toString().trim() : "");
        }
        if (code.length() < 6) {
            binding.tvOtpError.setText("Enter all 6 digits to verify.");
            binding.tvOtpError.setVisibility(View.VISIBLE);
            return;
        }
        binding.tvOtpError.setVisibility(View.GONE);
        if (MODE_RESET.equals(mode)) {
            Intent i = new Intent(this, ForgotPasswordActivity.class);
            i.putExtra(ForgotPasswordActivity.EXTRA_SHOW_RESET_FORM, true);
            startActivity(i);
            finish();
        } else {
            PortalRouter.openCustomerPortal(this);
            finishAffinity();
        }
    }
}
