package com.miplant.mobile.ui.legal;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.MainActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.model.LegalContent;
import com.miplant.mobile.service.AuthService;
import java.util.List;

public class TosPolicyActivity extends AppCompatActivity {
    private boolean hasAgreed = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tos_policy);

        boolean readOnly = "readonly".equalsIgnoreCase(getIntent().getStringExtra("mode"));
        boolean isTerms = "terms".equalsIgnoreCase(getIntent().getStringExtra("doc"));

        if (readOnly) {
            findViewById(R.id.tosReadOnlyHeader).setVisibility(View.VISIBLE);
            findViewById(R.id.tosConsentHeader).setVisibility(View.GONE);
            findViewById(R.id.tosConsentFooter).setVisibility(View.GONE);
            ((TextView) findViewById(R.id.tvTosHeaderTitle)).setText(isTerms ? "Terms & Conditions" : "Privacy Policy");
            findViewById(R.id.btnTosBack).setOnClickListener(v -> finish());
        } else {
            findViewById(R.id.tosReadOnlyHeader).setVisibility(View.GONE);
            findViewById(R.id.tosConsentHeader).setVisibility(View.VISIBLE);
            findViewById(R.id.tosConsentFooter).setVisibility(View.VISIBLE);
        }

        LinearLayout container = findViewById(R.id.tosContentContainer);
        float dp = getResources().getDisplayMetrics().density;
        List<LegalContent.Section> sections = isTerms ? LegalContent.TERMS_SECTIONS : LegalContent.PRIVACY_SECTIONS;

        TextView dt = new TextView(this);
        dt.setText(isTerms ? "TERMS & CONDITIONS" : "PRIVACY POLICY");
        dt.setTextColor(0xFFFFFFFF); dt.setTextSize(14); dt.setTypeface(null, Typeface.BOLD);
        dt.setPadding(0, 0, 0, (int)(12*dp));
        container.addView(dt);

        for (LegalContent.Section s : sections) {
            TextView h = new TextView(this);
            h.setText(s.heading); h.setTextColor(0xFFFFFFFF); h.setTextSize(14); h.setTypeface(null, Typeface.BOLD);
            h.setPadding(0, (int)(10*dp), 0, (int)(4*dp));
            container.addView(h);

            TextView b = new TextView(this);
            b.setText(s.body); b.setTextColor(0xFFD1D5DB); b.setTextSize(13); b.setLineSpacing(0f, 1.35f);
            b.setPadding(0, 0, 0, (int)(10*dp));
            container.addView(b);
        }

        View box = findViewById(R.id.boxTosAgree);
        ImageView check = findViewById(R.id.ivTosCheck);
        TextView btnAccept = findViewById(R.id.btnTosAccept);

        findViewById(R.id.btnTosAgreeRow).setOnClickListener(v -> {
            hasAgreed = !hasAgreed;
            box.setBackgroundResource(hasAgreed ? R.drawable.bg_checkbox_checked : R.drawable.bg_checkbox);
            check.setVisibility(hasAgreed ? View.VISIBLE : View.GONE);
            btnAccept.setAlpha(hasAgreed ? 1f : 0.45f);
        });
        btnAccept.setOnClickListener(v -> {
            if (!hasAgreed) return;
            Intent i = new Intent(this, MainActivity.class);
            i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i); finish();
        });
        findViewById(R.id.btnTosDecline).setOnClickListener(v -> { AuthService.logout(); finish(); });
    }
}