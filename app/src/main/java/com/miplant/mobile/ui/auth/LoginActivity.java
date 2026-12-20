package com.miplant.mobile.ui.auth;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.MainActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.AuthService;
import com.miplant.mobile.ui.legal.TosPolicyActivity;
import com.miplant.mobile.ui.view.StatusBannerHelper;
import com.miplant.mobile.util.InputSanitizer;

public class LoginActivity extends AppCompatActivity {
    private boolean isSignUp = false, showPassword = false, showConfirm = false, rememberMe = false, isSubmitting = false;
    private TextView tvTitle, tvSubtitle, btnPrimary, tvFooterPrompt, btnToggleMode, tvValMsg;
    private EditText etEmail, etPassword, etConfirm;
    private ImageView ivRememberCheck, btnTogglePass, btnToggleConfirm;
    private View rowConfirm, rowOptions, popupVal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        isSignUp = "signup".equalsIgnoreCase(getIntent().getStringExtra("mode"));
        tvTitle = findViewById(R.id.tvAuthTitle); tvSubtitle = findViewById(R.id.tvAuthSubtitle);
        btnPrimary = findViewById(R.id.btnPrimaryAuth); tvFooterPrompt = findViewById(R.id.tvFooterPrompt);
        btnToggleMode = findViewById(R.id.btnToggleAuthMode); etEmail = findViewById(R.id.etLoginEmail);
        etPassword = findViewById(R.id.etLoginPassword); etConfirm = findViewById(R.id.etLoginConfirmPassword);
        ivRememberCheck = findViewById(R.id.ivRememberCheck); btnTogglePass = findViewById(R.id.btnTogglePassword);
        btnToggleConfirm = findViewById(R.id.btnToggleConfirmPassword); rowConfirm = findViewById(R.id.rowConfirmPassword);
        rowOptions = findViewById(R.id.rowLoginOptions); popupVal = findViewById(R.id.authValidationPopup);
        tvValMsg = findViewById(R.id.tvValidationMsg);

        btnTogglePass.setOnClickListener(v -> { showPassword = !showPassword; toggleField(etPassword, btnTogglePass, showPassword); });
        btnToggleConfirm.setOnClickListener(v -> { showConfirm = !showConfirm; toggleField(etConfirm, btnToggleConfirm, showConfirm); });
        findViewById(R.id.btnRememberMe).setOnClickListener(v -> { rememberMe = !rememberMe; ivRememberCheck.setVisibility(rememberMe ? View.VISIBLE : View.GONE); });
        findViewById(R.id.btnForgotPassword).setOnClickListener(v -> { if (!isSubmitting) startActivity(new Intent(this, ForgotPasswordActivity.class)); });
        btnToggleMode.setOnClickListener(v -> { if (!isSubmitting) { isSignUp = !isSignUp; etConfirm.setText(""); applyModeUI(); } });
        btnPrimary.setOnClickListener(v -> handleAuth());
        findViewById(R.id.btnGoogleAuth).setOnClickListener(v -> signInWithGoogle());


        applyModeUI();
        spawnFallingLeaves();
    }

    private void applyModeUI() {
        tvTitle.setText(isSignUp ? "SIGN UP TO\nYOUR ACCOUNT" : "LOGIN TO\nYOUR ACCOUNT");
        tvSubtitle.setText(isSignUp ? "Enter your sign up information" : "Enter your login information");
        btnPrimary.setText(isSignUp ? "SIGN UP" : "LOGIN");
        tvFooterPrompt.setText(isSignUp ? "Already have an account? " : "Don't have an account? ");
        btnToggleMode.setText(isSignUp ? "Log In" : "Sign Up");
        rowConfirm.setVisibility(isSignUp ? View.VISIBLE : View.GONE);
        rowOptions.setVisibility(isSignUp ? View.GONE : View.VISIBLE);
    }

    private void toggleField(EditText f, ImageView ic, boolean vis) {
        int sel = f.getSelectionEnd();
        f.setTransformationMethod(vis ? HideReturnsTransformationMethod.getInstance() : PasswordTransformationMethod.getInstance());
        ic.setImageResource(vis ? R.drawable.ic_eye_off : R.drawable.ic_eye);
        if (sel >= 0) f.setSelection(sel);
    }

    private void handleAuth() {
        if (isSubmitting) return;
        String email = InputSanitizer.sanitizeEmailInput(etEmail.getText().toString());
        String pass = InputSanitizer.sanitizePasswordInput(etPassword.getText().toString());
        String conf = InputSanitizer.sanitizePasswordInput(etConfirm.getText().toString());
        isSubmitting = true; btnPrimary.setAlpha(0.55f);

        if (isSignUp) {
            AuthService.signUpWithEmail(email, pass, conf, new ServiceCallback<AuthService.AuthResult>() {
                @Override public void onSuccess(AuthService.AuthResult d) {
                    isSubmitting = false; btnPrimary.setAlpha(1f);
                    Intent i = new Intent(LoginActivity.this, TosPolicyActivity.class);
                    i.putExtra("mode", "consent"); i.putExtra("source", "signup");
                    startActivity(i);
                }
                @Override public void onError(String msg) { isSubmitting = false; btnPrimary.setAlpha(1f); StatusBannerHelper.showPinkValidation(popupVal, tvValMsg, msg); }
            });
        } else {
            AuthService.loginWithEmail(email, pass, rememberMe, new ServiceCallback<AuthService.AuthResult>() {
                @Override public void onSuccess(AuthService.AuthResult d) {
                    isSubmitting = false; btnPrimary.setAlpha(1f);
                    Intent i = new Intent(LoginActivity.this, MainActivity.class);
                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(i); finish();
                }
                @Override public void onError(String msg) { isSubmitting = false; btnPrimary.setAlpha(1f); StatusBannerHelper.showPinkValidation(popupVal, tvValMsg, msg); }
            });
        }
    }


    private void signInWithGoogle() {
        androidx.credentials.GetCredentialRequest req = new androidx.credentials.GetCredentialRequest.Builder()
                .addCredentialOption(new com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
                        .Builder(getString(R.string.google_web_client_id)).build())
                .build();

        androidx.credentials.CredentialManager.create(this).getCredentialAsync(this, req, null,
                androidx.core.content.ContextCompat.getMainExecutor(this),
                new androidx.credentials.CredentialManagerCallback<androidx.credentials.GetCredentialResponse,
                        androidx.credentials.exceptions.GetCredentialException>() {
                    @Override public void onResult(androidx.credentials.GetCredentialResponse res) {
                        androidx.credentials.Credential c = res.getCredential();
                        if (com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
                                .TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(c.getType())) {
                            String idToken = com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
                                    .createFrom(c.getData()).getIdToken();
                            AuthService.googleMobileAuth(idToken, new ServiceCallback<AuthService.AuthResult>() {
                                @Override public void onSuccess(AuthService.AuthResult r) {
                                    Intent i = new Intent(LoginActivity.this, MainActivity.class);
                                    i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                                    startActivity(i); finish();
                                }
                                @Override public void onError(String msg) {
                                    StatusBannerHelper.showPinkValidation(popupVal, tvValMsg, msg);
                                }
                            });
                        }
                    }
                    @Override public void onError(androidx.credentials.exceptions.GetCredentialException e) {
                        StatusBannerHelper.showPinkValidation(popupVal, tvValMsg, e.getMessage());
                    }
                });
    }

    private void spawnFallingLeaves() {
        FrameLayout layer = findViewById(R.id.fallingLeavesLayer);
        float dp = getResources().getDisplayMetrics().density;
        float[] leftPcts = {0.22f, 0.44f, 0.64f, 0.78f, 0.86f};
        int[] colors = {0xFFA8CC2A, 0xFFC7DC3F, 0xFF7FA61E, 0xFFD99B26, 0xFF93B824};
        long[] durations = {6200, 7000, 6600, 5900, 7300};
        layer.post(() -> {
            int w = layer.getWidth();
            for (int i = 0; i < leftPcts.length; i++) {
                ImageView leaf = new ImageView(this);
                FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams((int)(14*dp), (int)(14*dp));
                lp.leftMargin = (int)(w * leftPcts[i]); lp.topMargin = (int)((40 + i*8)*dp);
                leaf.setLayoutParams(lp); leaf.setImageResource(R.drawable.ic_leaf_small); leaf.setColorFilter(colors[i]);
                layer.addView(leaf);
                ObjectAnimator ty = ObjectAnimator.ofFloat(leaf, "translationY", 0f, 125f*dp);
                ObjectAnimator tx = ObjectAnimator.ofFloat(leaf, "translationX", 0f, (i%2==0?16f:-16f)*dp, 0f);
                ObjectAnimator rot = ObjectAnimator.ofFloat(leaf, "rotation", -16f, 20f, -12f);
                ObjectAnimator al = ObjectAnimator.ofFloat(leaf, "alpha", 0f, 0.88f, 0.6f, 0f);
                for (ObjectAnimator a : new ObjectAnimator[]{ty, tx, rot, al}) { a.setDuration(durations[i]); a.setRepeatCount(ValueAnimator.INFINITE); a.setStartDelay(i*1200L); }
                AnimatorSet s = new AnimatorSet(); s.playTogether(ty, tx, rot, al); s.start();
            }
        });
    }
}