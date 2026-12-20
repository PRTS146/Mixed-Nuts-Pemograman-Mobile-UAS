package com.miplant.mobile.ui.profile;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.util.SessionManager;

public class PreferenceFilterUiActivity extends AppCompatActivity {
    private View shellBottom, shellInline, badgeBottom, badgeInline;
    private TextView tvBottom, tvInline;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_preference_filter_ui);

        shellBottom = findViewById(R.id.shellBottomSheet);
        shellInline = findViewById(R.id.shellInline);
        badgeBottom = findViewById(R.id.badgeBottomSheet);
        badgeInline = findViewById(R.id.badgeInline);
        tvBottom = findViewById(R.id.tvOptBottomSheet);
        tvInline = findViewById(R.id.tvOptInline);

        findViewById(R.id.btnPrefBack).setOnClickListener(v -> finish());
        findViewById(R.id.optFilterBottomSheet).setOnClickListener(v -> select(SessionManager.FILTER_BOTTOM_SHEET));
        findViewById(R.id.optFilterInline).setOnClickListener(v -> select(SessionManager.FILTER_INLINE));

        render();
    }

    private void select(String mode) {
        SessionManager.getInstance().setActivityFilterUiMode(mode);
        render();
    }

    private void render() {
        boolean isBottom = SessionManager.FILTER_BOTTOM_SHEET.equals(SessionManager.getInstance().getActivityFilterUiMode());
        shellBottom.setBackgroundResource(isBottom ? R.drawable.bg_phone_shell_selected : R.drawable.bg_phone_shell);
        shellInline.setBackgroundResource(isBottom ? R.drawable.bg_phone_shell : R.drawable.bg_phone_shell_selected);
        badgeBottom.setVisibility(isBottom ? View.VISIBLE : View.GONE);
        badgeInline.setVisibility(isBottom ? View.GONE : View.VISIBLE);
        tvBottom.setTextColor(isBottom ? 0xFFFFFFFF : 0xFFD1D5DB);
        tvInline.setTextColor(isBottom ? 0xFFD1D5DB : 0xFFFFFFFF);
    }
}