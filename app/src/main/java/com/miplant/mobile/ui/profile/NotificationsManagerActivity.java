package com.miplant.mobile.ui.profile;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.ActivityCompat;
import com.miplant.mobile.R;
import com.miplant.mobile.util.NotificationHelper;
import com.miplant.mobile.util.SessionManager;
import java.util.Map;

public class NotificationsManagerActivity extends AppCompatActivity {
    private static final int REQ_POST_NOTIF = 1001;
    private LinearLayout container;
    private boolean pendingTestNotification = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications_manager);
        NotificationHelper.createChannel(this);
        findViewById(R.id.btnNotifBack).setOnClickListener(v -> finish());
        container = findViewById(R.id.notifGroupsContainer);
        renderGroups();
    }

    private void renderGroups() {
        container.removeAllViews();
        Map<String, Boolean> prefs = SessionManager.getInstance().getNotificationPrefs();
        boolean paused = Boolean.TRUE.equals(prefs.get("pauseAll"));

        addGroup("General", false, prefs, new String[][]{
                {"pauseAll", "Pause All Notifications", "Temporarily mute all alerts & reminders"},
                {"snooze", "Snooze", "Silence routine logs overnight"}
        }, false);
        addGroup("Alert Categories", paused, prefs, new String[][]{
                {"wateringEvents", "Watering & Events", "Auto-watering cycles, manual runs, & rain skips"},
                {"sensorTank", "Sensor & Tank Alerts", "Dry soil (<30%), extreme temp, or low water tank"},
                {"deviceErrors", "Device & System Errors", "Sensor offline, weak Wi-Fi, or pump fault"},
                {"growthCare", "Growth & Care Reminders", "Fertilizer schedule, calibration, & weekly insights"}
        }, false);
        addGroup("Delivery", paused, prefs, new String[][]{
                {"pushNotifications", "Push Notifications", "Instant mobile banner & sound alerts"}
        }, true);
    }

    private void addGroup(String title, boolean disabled, Map<String, Boolean> prefs, String[][] rows, boolean includeTestButton) {
        float dp = getResources().getDisplayMetrics().density;
        TextView lbl = new TextView(this);
        lbl.setText(title); lbl.setTextColor(disabled ? 0xFF64748B : 0xFFCBD5E1); lbl.setTextSize(13);
        lbl.setPadding(0, 0, 0, (int)(8*dp));
        container.addView(lbl);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(disabled ? R.drawable.bg_card_white_disabled : R.drawable.bg_card_white);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = (int)(18*dp);
        card.setLayoutParams(clp);

        for (int i = 0; i < rows.length; i++) {
            String key = rows[i][0], name = rows[i][1], sub = rows[i][2];
            boolean checked = Boolean.TRUE.equals(prefs.get(key));

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int)(16*dp), (int)(14*dp), (int)(16*dp), (int)(14*dp));

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView t = new TextView(this); t.setText(name); t.setTextSize(14); t.setTypeface(null, Typeface.BOLD);
            t.setTextColor(disabled ? 0xFF475569 : 0xFF0F172A);
            TextView s = new TextView(this); s.setText(sub); s.setTextSize(11);
            s.setTextColor(disabled ? 0xFF64748B : 0xFF475569);
            col.addView(t); col.addView(s);
            row.addView(col);

            SwitchCompat sw = new SwitchCompat(this);
            sw.setChecked(checked);
            sw.setEnabled(!disabled);
            sw.setOnCheckedChangeListener((b, isChecked) -> {
                SessionManager.getInstance().setNotificationPref(key, isChecked);
                if ("pushNotifications".equals(key) && isChecked) {
                    requestNotifPermissionIfNeeded(false);
                }
                if ("pauseAll".equals(key)) renderGroups();
            });
            row.addView(sw);
            card.addView(row);

            if (i < rows.length - 1 || includeTestButton) {
                View div = new View(this);
                div.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)dp));
                div.setBackgroundColor(0xFFE2E8F0);
                card.addView(div);
            }
        }

        if (includeTestButton) {
            LinearLayout testRow = new LinearLayout(this);
            testRow.setGravity(Gravity.CENTER_VERTICAL);
            testRow.setPadding((int)(16*dp), (int)(14*dp), (int)(16*dp), (int)(14*dp));
            testRow.setEnabled(!disabled);

            TextView t = new TextView(this);
            t.setText("Send Test Notification");
            t.setTextSize(14);
            t.setTypeface(null, Typeface.BOLD);
            t.setTextColor(disabled ? 0xFF64748B : 0xFF168FFF);
            testRow.addView(t);

            testRow.setOnClickListener(v -> {
                if (disabled) return;
                if (!NotificationHelper.hasNotificationPermission(this)) {
                    requestNotifPermissionIfNeeded(true);
                    return;
                }
                sendTestAlert();
            });
            card.addView(testRow);
        }

        container.addView(card);
    }

    private void requestNotifPermissionIfNeeded(boolean sendAfterGrant) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !NotificationHelper.hasNotificationPermission(this)) {
            pendingTestNotification = sendAfterGrant;
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIF);
        }
    }

    private void sendTestAlert() {
        boolean sent = NotificationHelper.showAlert(
                this,
                "wateringEvents",
                "MiPlant Alert Active",
                "Notification channel is configured and ready for greenhouse alerts.",
                2001
        );
        Toast.makeText(this,
                sent ? "Test notification sent." : "Enable Push Notifications and Watering & Events first.",
                Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_POST_NOTIF) {
            boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (granted && pendingTestNotification) {
                sendTestAlert();
            } else if (!granted) {
                Toast.makeText(this, "Notification permission denied in system settings.", Toast.LENGTH_SHORT).show();
            }
            pendingTestNotification = false;
        }
    }
}