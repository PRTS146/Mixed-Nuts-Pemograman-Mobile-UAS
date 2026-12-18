package com.miplant.mobile.ui.view;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import com.miplant.mobile.R;

public final class StatusBannerHelper {
    private static final Handler handler = new Handler(Looper.getMainLooper());
    private StatusBannerHelper() {}

    public static void showPinkValidation(View popupContainer, TextView msgView, String message) {
        if (popupContainer == null || msgView == null) return;
        handler.removeCallbacksAndMessages(popupContainer);
        msgView.setText(message);
        popupContainer.setVisibility(View.VISIBLE);
        popupContainer.setAlpha(0f);
        popupContainer.setTranslationY(-30f);
        popupContainer.animate().alpha(1f).translationY(0f).setDuration(220).start();

        Runnable hide = () -> popupContainer.animate().alpha(0f).translationY(-30f).setDuration(180)
                .withEndAction(() -> popupContainer.setVisibility(View.GONE)).start();
        popupContainer.setOnClickListener(v -> {
            handler.removeCallbacksAndMessages(popupContainer);
            hide.run();
        });
        handler.postAtTime(hide, popupContainer, SystemClock.uptimeMillis() + 3500);
    }

    public static void showStatusBanner(View bannerView, ImageView iconView, TextView titleView,
                                        TextView messageView, String tone, String title, String message) {
        if (bannerView == null) return;
        handler.removeCallbacksAndMessages(bannerView);
        if (titleView != null) titleView.setText(title);
        if (messageView != null) messageView.setText(message);
        if (iconView != null) {
            iconView.setImageResource(R.drawable.ic_alert);
            iconView.setColorFilter("error".equals(tone) ? 0xFFFB7185
                    : ("warning".equals(tone) ? 0xFFF59E0B : 0xFF34D399));
        }
        bannerView.setVisibility(View.VISIBLE);
        bannerView.setAlpha(0f);
        bannerView.setTranslationY(-40f);
        bannerView.animate().alpha(1f).translationY(0f).setDuration(220).start();

        Runnable hide = () -> bannerView.animate().alpha(0f).translationY(-40f).setDuration(180)
                .withEndAction(() -> bannerView.setVisibility(View.GONE)).start();
        bannerView.setOnClickListener(v -> {
            handler.removeCallbacksAndMessages(bannerView);
            hide.run();
        });
        handler.postAtTime(hide, bannerView, SystemClock.uptimeMillis() + 3800);
    }
}