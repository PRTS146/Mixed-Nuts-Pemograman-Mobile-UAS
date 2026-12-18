package com.miplant.mobile.ui.auth;

import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.AuthService;
import com.miplant.mobile.ui.view.StatusBannerHelper;
import com.miplant.mobile.util.InputSanitizer;

public class ForgotPasswordActivity extends AppCompatActivity {
    private boolean isSubmitting = false;
    private int countdownSec = 0;
    private CountDownTimer timer;
    private TextView tvTitle, tvOtpSentTo, btnResendOtp, tvValMsg;
    private TextView[] otpSlots;
    private View stepEmail, stepVerify, stepReset, popupVal;
    private EditText etEmail, etHiddenOtp, etNewPass, etConfirmPass;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        tvTitle = findViewById(R.id.tvForgotTitle);
        stepEmail = findViewById(R.id.stepEmailGroup);
        stepVerify = findViewById(R.id.stepVerifyGroup);
        stepReset = findViewById(R.id.stepResetGroup);
        etEmail = findViewById(R.id.etForgotEmail);
        etHiddenOtp = findViewById(R.id.etHiddenOtp);
        etNewPass = findViewById(R.id.etResetNewPass);
        etConfirmPass = findViewById(R.id.etResetConfirmPass);
        tvOtpSentTo = findViewById(R.id.tvOtpSentTo);
        btnResendOtp = findViewById(R.id.btnResendOtp);
        popupVal = findViewById(R.id.forgotValidationPopup);
        tvValMsg = findViewById(R.id.tvForgotValidationMsg);
        otpSlots = new TextView[]{findViewById(R.id.otpSlot0), findViewById(R.id.otpSlot1), findViewById(R.id.otpSlot2), findViewById(R.id.otpSlot3)};

        etHiddenOtp.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { updateOtpVisuals(); }
        });

        findViewById(R.id.btnBackToSignIn).setOnClickListener(v -> finish());
        findViewById(R.id.btnStepBackVerify).setOnClickListener(v -> setStep(0));
        findViewById(R.id.btnStepBackReset).setOnClickListener(v -> setStep(1));
        findViewById(R.id.btnSendResetEmail).setOnClickListener(v -> sendOtp());
        btnResendOtp.setOnClickListener(v -> { if (countdownSec <= 0) sendOtp(); });
        findViewById(R.id.btnVerifyOtp).setOnClickListener(v -> verifyOtp());
        findViewById(R.id.btnSaveNewPassword).setOnClickListener(v -> savePassword());
    }

    private void setStep(int step) {
        stepEmail.setVisibility(step == 0 ? View.VISIBLE : View.GONE);
        stepVerify.setVisibility(step == 1 ? View.VISIBLE : View.GONE);
        stepReset.setVisibility(step == 2 ? View.VISIBLE : View.GONE);
        tvTitle.setText(step == 0 ? "FORGOT\nPASSWORD" : (step == 1 ? "VERIFICATION\nCODE" : "CREATE NEW\nPASSWORD"));
        if (step == 1) { tvOtpSentTo.setText("Sent to " + etEmail.getText().toString().trim()); updateOtpVisuals(); }
    }

    private void updateOtpVisuals() {
        String code = etHiddenOtp.getText().toString();
        int active = Math.min(code.length(), 3);
        for (int i = 0; i < 4; i++) {
            otpSlots[i].setText(i < code.length() ? String.valueOf(code.charAt(i)) : "");
            otpSlots[i].setBackgroundResource(i == active ? R.drawable.bg_otp_slot_active : R.drawable.bg_otp_slot);
        }
    }

    private void startCountdown(int sec) {
        if (timer != null) timer.cancel();
        countdownSec = sec;
        timer = new CountDownTimer(sec * 1000L, 1000L) {
            @Override public void onTick(long ms) { countdownSec = (int)(ms / 1000L); btnResendOtp.setText("Resend in " + countdownSec + "s"); btnResendOtp.setTextColor(0xFFD1D5DB); }
            @Override public void onFinish() { countdownSec = 0; btnResendOtp.setText("Resend"); btnResendOtp.setTextColor(0xFF168FFF); }
        }.start();
    }

    private void sendOtp() {
        if (isSubmitting) return;
        isSubmitting = true;
        AuthService.requestPasswordResetOtp(InputSanitizer.sanitizeEmailInput(etEmail.getText().toString()), new ServiceCallback<Integer>() {
            @Override public void onSuccess(Integer exp) { isSubmitting = false; etHiddenOtp.setText(""); startCountdown(exp); setStep(1); }
            @Override public void onError(String msg) { isSubmitting = false; StatusBannerHelper.showPinkValidation(popupVal, tvValMsg, msg); }
        });
    }

    private void verifyOtp() {
        if (isSubmitting) return;
        isSubmitting = true;
        AuthService.verifyPasswordResetOtp(etEmail.getText().toString(), etHiddenOtp.getText().toString(), new ServiceCallback<Boolean>() {
            @Override public void onSuccess(Boolean ok) { isSubmitting = false; setStep(2); }
            @Override public void onError(String msg) { isSubmitting = false; StatusBannerHelper.showPinkValidation(popupVal, tvValMsg, msg); }
        });
    }

    private void savePassword() {
        if (isSubmitting) return;
        isSubmitting = true;
        AuthService.resetPassword(etEmail.getText().toString(), etNewPass.getText().toString(), etConfirmPass.getText().toString(), etHiddenOtp.getText().toString(), new ServiceCallback<Boolean>() {
            @Override public void onSuccess(Boolean ok) { isSubmitting = false; finish(); }
            @Override public void onError(String msg) { isSubmitting = false; StatusBannerHelper.showPinkValidation(popupVal, tvValMsg, msg); }
        });
    }

    @Override protected void onDestroy() { super.onDestroy(); if (timer != null) timer.cancel(); }
}