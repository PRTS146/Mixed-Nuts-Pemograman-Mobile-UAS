package com.miplant.mobile.ui.splash;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.MainActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.AuthService;
import com.miplant.mobile.ui.auth.WelcomeActivity;
import com.miplant.mobile.util.SessionManager;

public class SplashActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        View halo = findViewById(R.id.splashHalo);
        View loader = findViewById(R.id.splashLoaderBar);
        float dp = getResources().getDisplayMetrics().density;

        for (String prop : new String[]{"scaleX", "scaleY"}) {
            ObjectAnimator anim = ObjectAnimator.ofFloat(halo, prop, 0.95f, 1.08f);
            anim.setDuration(950);
            anim.setRepeatMode(ValueAnimator.REVERSE);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.start();
        }

        ObjectAnimator slide = ObjectAnimator.ofFloat(loader, "translationX", 0f, 88f * dp);
        slide.setDuration(850);
        slide.setInterpolator(new AccelerateDecelerateInterpolator());
        slide.setRepeatMode(ValueAnimator.REVERSE);
        slide.setRepeatCount(ValueAnimator.INFINITE);
        slide.start();

        String rememberToken = SessionManager.getInstance().getRememberToken();
        if (rememberToken != null && !rememberToken.isEmpty()) {
            AuthService.verifyRememberMe(rememberToken, new ServiceCallback<AuthService.AuthResult>() {
                @Override public void onSuccess(AuthService.AuthResult data) { routeAfterDelay(true); }
                @Override public void onError(String message) { routeAfterDelay(SessionManager.getInstance().isLoggedIn()); }
            });
        } else {
            routeAfterDelay(SessionManager.getInstance().isLoggedIn());
        }
    }

    private void routeAfterDelay(boolean goHome) {
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (isFinishing()) return;
            startActivity(new Intent(this, goHome ? MainActivity.class : WelcomeActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 900);
    }
}