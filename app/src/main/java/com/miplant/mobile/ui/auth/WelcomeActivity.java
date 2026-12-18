package com.miplant.mobile.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.miplant.mobile.R;

public class WelcomeActivity extends AppCompatActivity {
    private static final int[] HERO_SLIDES = {
            R.drawable.main_tree_1, R.drawable.main_tree_2, R.drawable.main_tree_3, R.drawable.bocchi
    };
    private ViewPager2 pager;
    private LinearLayout dotsRow;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int currentIdx = 0;

    private final Runnable autoSlide = new Runnable() {
        @Override
        public void run() {
            currentIdx = (currentIdx + 1) % HERO_SLIDES.length;
            pager.setCurrentItem(currentIdx, true);
            handler.postDelayed(this, 4000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        pager = findViewById(R.id.welcomePager);
        dotsRow = findViewById(R.id.welcomeDotsRow);

        pager.setAdapter(new RecyclerView.Adapter<SlideVH>() {
            @NonNull @Override
            public SlideVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                ImageView iv = new ImageView(parent.getContext());
                iv.setLayoutParams(new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                return new SlideVH(iv);
            }
            @Override
            public void onBindViewHolder(@NonNull SlideVH h, int pos) {
                ((ImageView) h.itemView).setImageResource(HERO_SLIDES[pos]);
            }
            @Override
            public int getItemCount() { return HERO_SLIDES.length; }
        });

        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                currentIdx = position;
                renderDots();
            }
        });

        renderDots();

        findViewById(R.id.btnWelcomeNext).setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }

    @Override protected void onResume() { super.onResume(); handler.postDelayed(autoSlide, 4000); }
    @Override protected void onPause() { super.onPause(); handler.removeCallbacks(autoSlide); }

    private void renderDots() {
        dotsRow.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        int size = (int) (7 * dp);
        int gap = (int) (16 * dp);
        for (int i = 0; i < HERO_SLIDES.length; i++) {
            int idx = i;
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
            if (i > 0) lp.setMarginStart(gap);
            dot.setLayoutParams(lp);
            dot.setBackgroundResource(R.drawable.bg_dot_circle);
            dot.setAlpha(i == currentIdx ? 1f : 0.45f);
            dot.setOnClickListener(v -> pager.setCurrentItem(idx, true));
            dotsRow.addView(dot);
        }
    }

    static class SlideVH extends RecyclerView.ViewHolder {
        SlideVH(@NonNull View itemView) { super(itemView); }
    }
}