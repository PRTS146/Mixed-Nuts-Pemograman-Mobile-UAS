package com.miplant.mobile.ui.profile;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.miplant.mobile.R;
import com.miplant.mobile.model.UserProfile;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.UserService;
import com.miplant.mobile.ui.view.StatusBannerHelper;
import com.miplant.mobile.util.InputSanitizer;
import com.miplant.mobile.util.SessionManager;

public class EditProfileActivity extends AppCompatActivity {
    private String activeView = "overview"; // overview | displayName | password | avatar
    private boolean showPass = false, isSubmitting = false;

    private TextView tvTitle, tvHelper, tvLabel, tvCounter, tvHint, btnResetAvatar, btnSubmit, tvBannerTitle, tvBannerMsg;
    private View heroSlot, overviewPanel, formPanel, avatarCircle, statusBanner;
    private ImageView ivHeaderIcon, ivAvatarPreview, btnEye, ivBannerIcon;
    private LinearLayout overviewCard;
    private EditText etInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);

        tvTitle = findViewById(R.id.tvEpTitle);
        heroSlot = findViewById(R.id.epHeroSlot);
        ivHeaderIcon = findViewById(R.id.ivEpHeaderIcon);
        avatarCircle = findViewById(R.id.epAvatarPreviewCircle);
        ivAvatarPreview = findViewById(R.id.ivEpAvatarPreview);
        overviewPanel = findViewById(R.id.epOverviewPanel);
        overviewCard = findViewById(R.id.epOverviewCard);
        formPanel = findViewById(R.id.epFormPanel);
        tvHelper = findViewById(R.id.tvEpHelper);
        tvLabel = findViewById(R.id.tvEpInputLabel);
        tvCounter = findViewById(R.id.tvEpCounter);
        etInput = findViewById(R.id.etEpInput);
        btnEye = findViewById(R.id.btnEpEye);
        tvHint = findViewById(R.id.tvEpHint);
        btnResetAvatar = findViewById(R.id.btnEpResetAvatar);
        btnSubmit = findViewById(R.id.btnEpSubmit);
        statusBanner = findViewById(R.id.epStatusBanner);
        ivBannerIcon = findViewById(R.id.ivEpBannerIcon);
        tvBannerTitle = findViewById(R.id.tvEpBannerTitle);
        tvBannerMsg = findViewById(R.id.tvEpBannerMsg);

        findViewById(R.id.btnEpBack).setOnClickListener(v -> handleBack());
        btnEye.setOnClickListener(v -> {
            showPass = !showPass;
            etInput.setTransformationMethod(showPass ? HideReturnsTransformationMethod.getInstance() : PasswordTransformationMethod.getInstance());
            btnEye.setImageResource(showPass ? R.drawable.ic_eye_off : R.drawable.ic_eye);
        });
        btnResetAvatar.setOnClickListener(v -> {
            etInput.setText("");
            submitAvatar("");
        });
        btnSubmit.setOnClickListener(v -> handleSubmit());

        etInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                if ("displayName".equals(activeView)) tvCounter.setText(s.length() + "/32");
                if ("avatar".equals(activeView)) {
                    String u = s.toString().trim();
                    if ((u.startsWith("http://") || u.startsWith("https://")) && !isDestroyed() && !isFinishing()) {
                        Glide.with(EditProfileActivity.this).load(u).circleCrop().into(ivAvatarPreview);
                    } else ivAvatarPreview.setImageResource(R.drawable.ic_user);
                }
            }
        });

        String init = getIntent().getStringExtra("initialView");
        if ("avatar".equals(init)) openView("avatar");
        else openView("overview");
    }

    private void handleBack() {
        if (!"overview".equals(activeView)) openView("overview");
        else finish();
    }

    private void openView(String view) {
        activeView = view;
        UserProfile p = SessionManager.getInstance().getUserProfile();
        if ("overview".equals(view)) {
            tvTitle.setText("Edit Profile");
            heroSlot.setVisibility(View.GONE);
            overviewPanel.setVisibility(View.VISIBLE);
            formPanel.setVisibility(View.GONE);
            renderOverview(p);
            return;
        }

        heroSlot.setVisibility(View.VISIBLE);
        overviewPanel.setVisibility(View.GONE);
        formPanel.setVisibility(View.VISIBLE);
        showPass = false;
        etInput.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
        btnEye.setVisibility(View.GONE);
        tvCounter.setVisibility(View.GONE);
        btnResetAvatar.setVisibility(View.GONE);
        ivHeaderIcon.setVisibility(View.VISIBLE);
        avatarCircle.setVisibility(View.GONE);

        if ("displayName".equals(view)) {
            tvTitle.setText("Edit Display Name");
            tvHelper.setText("Set or update your display name below. Changing it will not affect your login credentials.");
            tvLabel.setText("Set Display Name");
            tvCounter.setVisibility(View.VISIBLE);
            etInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
            etInput.setHint("What's a name that suits you");
            etInput.setText(p.displayName);
            tvCounter.setText(p.displayName.length() + "/32");
            tvHint.setText("1 to 32 characters (letters, numbers, spaces).");
        } else if ("password".equals(view)) {
            tvTitle.setText("Change Password");
            tvHelper.setText("Set or update your password below. Use a strong, unique password to secure your account.");
            tvLabel.setText("Set Password");
            btnEye.setVisibility(View.VISIBLE);
            btnEye.setImageResource(R.drawable.ic_eye);
            etInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
            etInput.setTransformationMethod(PasswordTransformationMethod.getInstance());
            etInput.setHint("Enter a strong password");
            etInput.setText("");
            tvHint.setText("Minimum 8 characters with at least one letter and one number.");
        } else {
            tvTitle.setText("Change Profile Photo");
            ivHeaderIcon.setVisibility(View.GONE);
            avatarCircle.setVisibility(View.VISIBLE);
            tvHelper.setText("Paste a direct http:// or https:// image URL below to update your profile picture.");
            tvLabel.setText("Profile Image URL");
            etInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(255)});
            etInput.setHint("https://example.com/photo.jpg");
            etInput.setText(p.avatarUrl != null ? p.avatarUrl : "");
            if (p.avatarUrl != null && !p.avatarUrl.isEmpty() && !isDestroyed() && !isFinishing()) {
                Glide.with(this).load(p.avatarUrl).circleCrop().into(ivAvatarPreview);
            } else ivAvatarPreview.setImageResource(R.drawable.ic_user);
            tvHint.setText("Supports public http:// or https:// image links.");
            btnResetAvatar.setVisibility(View.VISIBLE);
        }
    }

    private void renderOverview(UserProfile p) {
        overviewCard.removeAllViews();
        addFieldRow("Display Name", p.displayName.isEmpty() ? "MiPlant User" : p.displayName, true, () -> openView("displayName"), false);
        addFieldRow("Email", p.email, false, null, false);
        addFieldRow("Password", "••••••••••", true, () -> openView("password"), false);
        addFieldRow("Profile Photo", p.avatarUrl != null && !p.avatarUrl.isEmpty() ? "Custom URL set" : "Default Avatar", true, () -> openView("avatar"), true);
    }

    private void addFieldRow(String caption, String value, boolean editable, Runnable onClick, boolean isLast) {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding((int)(18*dp), (int)(15*dp), (int)(18*dp), (int)(15*dp));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView cap = new TextView(this); cap.setText(caption); cap.setTextColor(0xFF64748B); cap.setTextSize(11);
        TextView val = new TextView(this); val.setText(value); val.setTextColor(editable ? 0xFF0F172A : 0xFF334155); val.setTextSize(15);
        col.addView(cap); col.addView(val);
        row.addView(col);

        if (editable && onClick != null) {
            ImageView ch = new ImageView(this);
            ch.setImageResource(R.drawable.ic_chevron_right); ch.setColorFilter(0xFF0F172A);
            ch.setLayoutParams(new LinearLayout.LayoutParams((int)(20*dp), (int)(20*dp)));
            row.addView(ch);
            row.setOnClickListener(v -> onClick.run());
        }
        overviewCard.addView(row);

        if (!isLast) {
            View div = new View(this);
            div.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)dp));
            div.setBackgroundColor(0xFFE2E8F0);
            overviewCard.addView(div);
        }
    }

    private void handleSubmit() {
        if (isSubmitting) return;
        String val = etInput.getText().toString();
        isSubmitting = true;
        if ("displayName".equals(activeView)) {
            UserService.updateDisplayName(InputSanitizer.sanitizeDisplayNameInput(val), new ServiceCallback<UserProfile>() {
                @Override public void onSuccess(UserProfile d) {
                    isSubmitting = false; openView("overview");
                    StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "info", "Display Name Updated", "Profile name set to " + d.displayName + ".");
                }
                @Override public void onError(String msg) {
                    isSubmitting = false;
                    StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "error", "Invalid Display Name", msg);
                }
            });
        } else if ("password".equals(activeView)) {
            UserService.updatePassword(InputSanitizer.sanitizePasswordInput(val), new ServiceCallback<Boolean>() {
                @Override public void onSuccess(Boolean ok) {
                    isSubmitting = false; openView("overview");
                    StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "info", "Password Updated", "Your account password has been updated.");
                }
                @Override public void onError(String msg) {
                    isSubmitting = false;
                    StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "error", "Password Requirements Not Met", msg);
                }
            });
        } else {
            submitAvatar(val);
        }
    }

    private void submitAvatar(String url) {
        UserService.updateAvatarUrl(url, new ServiceCallback<UserProfile>() {
            @Override public void onSuccess(UserProfile d) {
                isSubmitting = false; openView("overview");
                StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "info", "Profile Photo Updated", "Your avatar preference has been saved.");
            }
            @Override public void onError(String msg) {
                isSubmitting = false;
                StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "error", "Invalid Image URL", msg);
            }
        });
    }
}