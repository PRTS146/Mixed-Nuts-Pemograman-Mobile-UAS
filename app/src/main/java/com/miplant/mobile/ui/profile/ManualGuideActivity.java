package com.miplant.mobile.ui.profile;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.model.ManualGuideData;

public class ManualGuideActivity extends AppCompatActivity {
    private String expandedTopicId = null, expandedQuestionId = null;
    private LinearLayout root;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manual_guide);
        findViewById(R.id.btnGuideBack).setOnClickListener(v -> finish());
        root = findViewById(R.id.guideRootContainer);
        render();
    }

    private void render() {
        root.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_surface_18);
        card.setPadding((int)(16*dp), (int)(18*dp), (int)(16*dp), (int)(18*dp));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = (int)(18*dp);
        card.setLayoutParams(clp);

        TextView h1 = new TextView(this);
        h1.setText("User Manual"); h1.setTextColor(0xFFFFFFFF); h1.setTextSize(16); h1.setTypeface(null, Typeface.BOLD);
        h1.setPadding(0, 0, 0, (int)(8*dp));
        card.addView(h1);

        for (ManualGuideData.Topic t : ManualGuideData.TOPICS) {
            boolean exp = t.id.equals(expandedTopicId);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, (int)(11*dp), 0, (int)(11*dp));

            FrameLayout badge = new FrameLayout(this);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(t.bg); bg.setStroke((int)(1.5f*dp), t.border); bg.setCornerRadius(11*dp);
            badge.setBackground(bg);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams((int)(36*dp), (int)(36*dp));
            blp.setMarginEnd((int)(12*dp)); badge.setLayoutParams(blp);
            ImageView ic = new ImageView(this); ic.setImageResource(t.iconRes); ic.setColorFilter(0xFFFFFFFF);
            badge.addView(ic, new FrameLayout.LayoutParams((int)(18*dp), (int)(18*dp), Gravity.CENTER));
            row.addView(badge);

            TextView title = new TextView(this);
            title.setText(t.title); title.setTextColor(0xFFFFFFFF); title.setTextSize(13.5f); title.setTypeface(null, Typeface.BOLD);
            title.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(title);

            ImageView ch = new ImageView(this);
            ch.setImageResource(exp ? R.drawable.ic_chevron_down : R.drawable.ic_chevron_up);
            ch.setLayoutParams(new LinearLayout.LayoutParams((int)(18*dp), (int)(18*dp)));
            row.addView(ch);
            row.setOnClickListener(v -> { expandedTopicId = exp ? null : t.id; render(); });
            card.addView(row);

            if (exp) {
                LinearLayout body = new LinearLayout(this);
                body.setOrientation(LinearLayout.VERTICAL);
                body.setBackgroundResource(R.drawable.bg_card_inner);
                body.setPadding((int)(14*dp), (int)(12*dp), (int)(14*dp), (int)(12*dp));
                TextView ins = new TextView(this);
                ins.setText("Instructions: " + t.instructions); ins.setTextColor(0xFFD1D5DB); ins.setTextSize(12);
                ins.setPadding(0, 0, 0, (int)(8*dp));
                body.addView(ins);
                for (int s = 0; s < t.steps.size(); s++) {
                    ManualGuideData.Step st = t.steps.get(s);
                    TextView sv = new TextView(this);
                    sv.setText((s + 1) + ". " + st.title + ": " + st.detail);
                    sv.setTextColor(0xFFD1D5DB); sv.setTextSize(12); sv.setPadding(0, (int)(2*dp), 0, (int)(4*dp));
                    body.addView(sv);
                }
                card.addView(body);
            }
            addDivider(card, dp);
        }

        TextView h2 = new TextView(this);
        h2.setText("Questions"); h2.setTextColor(0xFFFFFFFF); h2.setTextSize(16); h2.setTypeface(null, Typeface.BOLD);
        h2.setPadding(0, (int)(20*dp), 0, (int)(8*dp));
        card.addView(h2);

        for (ManualGuideData.Question q : ManualGuideData.QUESTIONS) {
            boolean exp = q.id.equals(expandedQuestionId);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, (int)(11*dp), 0, (int)(11*dp));

            TextView qm = new TextView(this);
            qm.setText("?"); qm.setTextColor(0xFF93C5FD); qm.setTextSize(14); qm.setTypeface(null, Typeface.BOLD); qm.setGravity(Gravity.CENTER);
            qm.setBackgroundResource(R.drawable.bg_pill_dark);
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams((int)(30*dp), (int)(30*dp));
            qlp.setMarginEnd((int)(12*dp)); row.addView(qm, qlp);

            TextView qt = new TextView(this);
            qt.setText(q.question); qt.setTextColor(0xFFFFFFFF); qt.setTextSize(13.5f); qt.setTypeface(null, Typeface.BOLD);
            qt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(qt);

            ImageView ch = new ImageView(this);
            ch.setImageResource(exp ? R.drawable.ic_chevron_down : R.drawable.ic_chevron_up);
            ch.setLayoutParams(new LinearLayout.LayoutParams((int)(18*dp), (int)(18*dp)));
            row.addView(ch);
            row.setOnClickListener(v -> { expandedQuestionId = exp ? null : q.id; render(); });
            card.addView(row);

            if (exp) {
                TextView ans = new TextView(this);
                ans.setText(q.answer); ans.setTextColor(0xFFD1D5DB); ans.setTextSize(12);
                ans.setBackgroundResource(R.drawable.bg_card_inner);
                ans.setPadding((int)(14*dp), (int)(12*dp), (int)(14*dp), (int)(12*dp));
                card.addView(ans);
            }
            addDivider(card, dp);
        }
        root.addView(card);

        // Feedback Card
        LinearLayout fb = new LinearLayout(this);
        fb.setOrientation(LinearLayout.VERTICAL);
        fb.setBackgroundResource(R.drawable.bg_card_surface_18);
        fb.setPadding((int)(16*dp), (int)(18*dp), (int)(16*dp), (int)(18*dp));
        TextView fh = new TextView(this); fh.setText("Feedback"); fh.setTextColor(0xFFFFFFFF); fh.setTextSize(16); fh.setTypeface(null, Typeface.BOLD);
        fh.setPadding(0, 0, 0, (int)(10*dp));
        fb.addView(fh);

        TextView fm = new TextView(this);
        fm.setText("Application Owner: MixedNuts Studio\nEmail: mixednutsstudio@gmail.com\n\nYour feedback is important for us. We take user feedback very seriously.");
        fm.setTextColor(0xFFD1D5DB); fm.setTextSize(12); fm.setPadding(0, 0, 0, (int)(12*dp));
        fb.addView(fm);

        TextView btnFb = new TextView(this);
        btnFb.setText("Give Feedback"); btnFb.setTextColor(0xFFFFFFFF); btnFb.setTextSize(13); btnFb.setTypeface(null, Typeface.BOLD);
        btnFb.setGravity(Gravity.CENTER); btnFb.setBackgroundResource(R.drawable.bg_btn_blue_10);
        btnFb.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)(40*dp)));
        btnFb.setOnClickListener(v -> {
            try { startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:mixednutsstudio@gmail.com?subject=MiPlant%20Feedback"))); } catch (Exception ignored) {}
        });
        fb.addView(btnFb);
        root.addView(fb);
    }

    private void addDivider(LinearLayout parent, float dp) {
        View d = new View(this);
        d.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)dp));
        d.setBackgroundColor(0x2494A3B8);
        parent.addView(d);
    }
}