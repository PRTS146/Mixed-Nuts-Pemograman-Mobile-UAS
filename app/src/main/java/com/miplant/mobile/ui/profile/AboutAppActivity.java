package com.miplant.mobile.ui.profile;

import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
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
import com.miplant.mobile.model.AboutAppData;
import com.miplant.mobile.ui.legal.TosPolicyActivity;

public class AboutAppActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about_app);
        findViewById(R.id.btnAboutBack).setOnClickListener(v -> finish());

        LinearLayout root = findViewById(R.id.aboutContentContainer);
        float dp = getResources().getDisplayMetrics().density;

        // 1. Overview
        addSectionTitle(root, "OVERVIEW", dp);
        LinearLayout ovCard = makeCard(dp);
        TextView ov = new TextView(this); ov.setText(AboutAppData.OVERVIEW); ov.setTextColor(0xFFD1D5DB); ov.setTextSize(13); ov.setLineSpacing(0f, 1.35f);
        ov.setPadding(0, (int)(10*dp), 0, (int)(10*dp));
        ovCard.addView(ov);
        root.addView(ovCard);

        // 2. Key Features
        addSectionTitle(root, "KEY FEATURES", dp);
        LinearLayout fCard = makeCard(dp);
        for (int i = 0; i < AboutAppData.FEATURES.size(); i++) {
            AboutAppData.Feature f = AboutAppData.FEATURES.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setPadding(0, (int)(12*dp), 0, (int)(12*dp));
            FrameLayout badge = new FrameLayout(this);
            GradientDrawable bg = new GradientDrawable(); bg.setColor(f.bg); bg.setStroke((int)dp, f.border); bg.setCornerRadius(10*dp);
            badge.setBackground(bg);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams((int)(36*dp), (int)(36*dp)); blp.setMarginEnd((int)(12*dp));
            badge.setLayoutParams(blp);
            ImageView ic = new ImageView(this); ic.setImageResource(f.iconRes); ic.setColorFilter(0xFFFFFFFF);
            badge.addView(ic, new FrameLayout.LayoutParams((int)(18*dp), (int)(18*dp), Gravity.CENTER));
            row.addView(badge);

            LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView t = new TextView(this); t.setText(f.title); t.setTextColor(0xFFFFFFFF); t.setTextSize(13); t.setTypeface(null, Typeface.BOLD);
            TextView d = new TextView(this); d.setText(f.desc); d.setTextColor(0xFFB0B7C3); d.setTextSize(11.5f);
            col.addView(t); col.addView(d); row.addView(col);
            fCard.addView(row);
            if (i < AboutAppData.FEATURES.size() - 1) addDiv(fCard, dp);
        }
        root.addView(fCard);

        // 3. System & Build Info
        addSectionTitle(root, "SYSTEM & BUILD INFO", dp);
        LinearLayout sCard = makeCard(dp);
        addInfoRow(sCard, "Release Channel", AboutAppData.RELEASE_CHANNEL, dp, false);
        addInfoRow(sCard, "Platform", "Android " + Build.VERSION.RELEASE, dp, false);
        addInfoRow(sCard, "Stack", AboutAppData.IOT_STACK, dp, true);
        root.addView(sCard);

        // 4. Developer & Contact
        addSectionTitle(root, "DEVELOPER & CONTACT", dp);
        LinearLayout dCard = makeCard(dp);
        addInfoRow(dCard, AboutAppData.DEVELOPER_NAME, AboutAppData.TEAM.size() + " contributors", dp, false);
        for (AboutAppData.Member m : AboutAppData.TEAM) {
            LinearLayout mRow = new LinearLayout(this);
            mRow.setGravity(Gravity.CENTER_VERTICAL);
            mRow.setPadding(0, (int)(10*dp), 0, (int)(10*dp));
            ImageView gh = new ImageView(this); gh.setImageResource(R.drawable.ic_github);
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams((int)(15*dp), (int)(15*dp)); glp.setMarginEnd((int)(9*dp));
            mRow.addView(gh, glp);
            TextView h = new TextView(this); h.setText(m.handle); h.setTextColor(0xFFD1D5DB); h.setTextSize(12);
            h.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            mRow.addView(h);
            ImageView ext = new ImageView(this); ext.setImageResource(R.drawable.ic_external_link);
            ext.setLayoutParams(new LinearLayout.LayoutParams((int)(14*dp), (int)(14*dp)));
            mRow.addView(ext);
            mRow.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(m.url))); } catch (Exception ignored) {} });
            dCard.addView(mRow);
            addDiv(dCard, dp);
        }
        LinearLayout mailRow = new LinearLayout(this);
        mailRow.setGravity(Gravity.CENTER_VERTICAL); mailRow.setPadding(0, (int)(12*dp), 0, (int)(12*dp));
        TextView mt = new TextView(this); mt.setText("Support Email · " + AboutAppData.SUPPORT_EMAIL); mt.setTextColor(0xFF93C5FD); mt.setTextSize(12);
        mt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mailRow.addView(mt);
        mailRow.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + AboutAppData.SUPPORT_EMAIL))); } catch (Exception ignored) {} });
        dCard.addView(mailRow);
        root.addView(dCard);

        // 5. Legal
        addSectionTitle(root, "LEGAL", dp);
        LinearLayout lCard = makeCard(dp);
        addLegalRow(lCard, "Terms & Conditions", "terms", dp, false);
        addLegalRow(lCard, "Privacy Policy", "privacy", dp, true);
        root.addView(lCard);

        // Copyright
        TextView copy = new TextView(this);
        copy.setText(AboutAppData.getCopyright()); copy.setTextColor(0xFF64748B); copy.setTextSize(11); copy.setGravity(Gravity.CENTER);
        copy.setPadding(0, (int)(8*dp), 0, (int)(12*dp));
        root.addView(copy);
    }

    private void addSectionTitle(LinearLayout root, String text, float dp) {
        TextView h = new TextView(this);
        h.setText(text); h.setTextColor(0xFFFFFFFF); h.setTextSize(12); h.setTypeface(null, Typeface.BOLD);
        h.setPadding(0, 0, 0, (int)(8*dp));
        root.addView(h);
    }

    private LinearLayout makeCard(float dp) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL); c.setBackgroundResource(R.drawable.bg_card_surface);
        c.setPadding((int)(16*dp), (int)(6*dp), (int)(16*dp), (int)(6*dp));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int)(18*dp); c.setLayoutParams(lp);
        return c;
    }

    private void addInfoRow(LinearLayout card, String label, String val, float dp, boolean last) {
        LinearLayout r = new LinearLayout(this); r.setPadding(0, (int)(12*dp), 0, (int)(12*dp));
        TextView l = new TextView(this); l.setText(label); l.setTextColor(0xFFB0B7C3); l.setTextSize(12);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = new TextView(this); v.setText(val); v.setTextColor(0xFFFFFFFF); v.setTextSize(12); v.setTypeface(null, Typeface.BOLD);
        r.addView(l); r.addView(v); card.addView(r);
        if (!last) addDiv(card, dp);
    }

    private void addLegalRow(LinearLayout card, String label, String doc, float dp, boolean last) {
        LinearLayout r = new LinearLayout(this); r.setGravity(Gravity.CENTER_VERTICAL); r.setPadding(0, (int)(13*dp), 0, (int)(13*dp));
        TextView l = new TextView(this); l.setText(label); l.setTextColor(0xFFFFFFFF); l.setTextSize(13); l.setTypeface(null, Typeface.BOLD);
        l.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ImageView ch = new ImageView(this); ch.setImageResource(R.drawable.ic_chevron_right);
        ch.setLayoutParams(new LinearLayout.LayoutParams((int)(18*dp), (int)(18*dp)));
        r.addView(l); r.addView(ch);
        r.setOnClickListener(v -> {
            Intent i = new Intent(this, TosPolicyActivity.class);
            i.putExtra("mode", "readonly"); i.putExtra("doc", doc); startActivity(i);
        });
        card.addView(r);
        if (!last) addDiv(card, dp);
    }

    private void addDiv(LinearLayout card, float dp) {
        View d = new View(this);
        d.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)dp));
        d.setBackgroundColor(0x1F94A3B8);
        card.addView(d);
    }
}