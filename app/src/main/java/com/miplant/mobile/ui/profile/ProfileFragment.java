package com.miplant.mobile.ui.profile;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.miplant.mobile.R;
import com.miplant.mobile.model.UserProfile;
import com.miplant.mobile.service.AuthService;
import com.miplant.mobile.ui.auth.LoginActivity;
import com.miplant.mobile.ui.legal.TosPolicyActivity;
import com.miplant.mobile.util.SessionManager;

public class ProfileFragment extends Fragment {
    private TextView tvName, tvEmail;
    private ImageView ivAvatar;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        tvName = v.findViewById(R.id.tvProfileName);
        tvEmail = v.findViewById(R.id.tvProfileEmail);
        ivAvatar = v.findViewById(R.id.ivProfileAvatar);

        v.findViewById(R.id.btnProfileEditAvatar).setOnClickListener(x -> {
            Intent i = new Intent(requireContext(), EditProfileActivity.class);
            i.putExtra("initialView", "avatar");
            startActivity(i);
        });

        LinearLayout container = v.findViewById(R.id.profileCardsContainer);
        addGroup(container, new RowItem[]{
                new RowItem("edit-profile", "Edit User Profile", "Manage your profile details", R.drawable.ic_user, false),
                new RowItem("notifications", "Notifications", "Customize notification preferences", R.drawable.ic_bell, false)
        });
        addGroup(container, new RowItem[]{
                new RowItem("filter-ui", "Preference Filter UI", "Customize UI filter preferences", R.drawable.ic_sliders, false),
                new RowItem("manual-guide", "Manual Guide & Feedback", "Read instructions guide to get tutorials & FAQs", R.drawable.ic_book, false)
        });
        addGroup(container, new RowItem[]{
                new RowItem("about-app", "About App", "App version, developer info, and about app", R.drawable.ic_info, false),
                new RowItem("terms", "Terms & Conditions", "Read our service rules and user agreements", R.drawable.ic_file_text, false),
                new RowItem("privacy", "Privacy Policy", "How we collect, use, and protect your data", R.drawable.ic_lock, false),
                new RowItem("logout", "Log Out", "Sign out", R.drawable.ic_logout, true)
        });
    }

    @Override public void onResume() {
        super.onResume();
        if (!isAdded()) return;
        UserProfile p = SessionManager.getInstance().getUserProfile();
        tvName.setText(p.displayName != null && !p.displayName.isEmpty() ? p.displayName : "MiPlant User");
        tvEmail.setText(p.email != null && !p.email.isEmpty() ? p.email : "user@miplant.app");
        if (p.avatarUrl != null && !p.avatarUrl.isEmpty()) {
            ivAvatar.setPadding(0, 0, 0, 0);
            Glide.with(this).load(p.avatarUrl).circleCrop().into(ivAvatar);
        } else {
            int pad = (int)(24 * getResources().getDisplayMetrics().density);
            ivAvatar.setPadding(pad, pad, pad, pad);
            ivAvatar.setImageResource(R.drawable.ic_user);
        }
    }

    private void addGroup(LinearLayout parent, RowItem[] items) {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card_white);
        card.setElevation(5 * dp);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = (int)(16 * dp);
        card.setLayoutParams(clp);

        for (int i = 0; i < items.length; i++) {
            RowItem item = items[i];
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int)(16*dp), (int)(14*dp), (int)(16*dp), (int)(14*dp));

            ImageView ic = new ImageView(requireContext());
            ic.setImageResource(item.iconRes);
            ic.setColorFilter(item.danger ? 0xFFDC2626 : 0xFF0F172A);
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams((int)(22*dp), (int)(22*dp));
            ilp.setMarginEnd((int)(14*dp));
            row.addView(ic, ilp);

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView t = new TextView(requireContext());
            t.setText(item.title); t.setTextSize(15); t.setTypeface(null, Typeface.BOLD);
            t.setTextColor(item.danger ? 0xFFDC2626 : 0xFF0F172A);
            TextView sub = new TextView(requireContext());
            sub.setText(item.subtitle); sub.setTextSize(11); sub.setTextColor(0xFF475569);
            col.addView(t); col.addView(sub);
            row.addView(col);

            row.setOnClickListener(v -> onMenuClick(item.id));
            card.addView(row);

            if (i < items.length - 1) {
                View div = new View(requireContext());
                div.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)dp));
                div.setBackgroundColor(0xFFF1F5F9);
                card.addView(div);
            }
        }
        parent.addView(card);
    }

    private void onMenuClick(String id) {
        switch (id) {
            case "edit-profile": startActivity(new Intent(requireContext(), EditProfileActivity.class)); break;
            case "notifications": startActivity(new Intent(requireContext(), NotificationsManagerActivity.class)); break;
            case "filter-ui": startActivity(new Intent(requireContext(), PreferenceFilterUiActivity.class)); break;
            case "manual-guide": startActivity(new Intent(requireContext(), ManualGuideActivity.class)); break;
            case "about-app": startActivity(new Intent(requireContext(), AboutAppActivity.class)); break;
            case "terms": openLegal("terms"); break;
            case "privacy": openLegal("privacy"); break;
            case "logout":
                AuthService.logout();
                Intent i = new Intent(requireContext(), LoginActivity.class);
                i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
                requireActivity().finish();
                break;
        }
    }

    private void openLegal(String doc) {
        Intent i = new Intent(requireContext(), TosPolicyActivity.class);
        i.putExtra("mode", "readonly"); i.putExtra("doc", doc);
        startActivity(i);
    }

    static class RowItem {
        String id, title, subtitle; int iconRes; boolean danger;
        RowItem(String id, String t, String s, int ic, boolean d) { this.id=id; title=t; subtitle=s; iconRes=ic; danger=d; }
    }
}