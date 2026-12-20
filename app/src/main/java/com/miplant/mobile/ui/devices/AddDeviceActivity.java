package com.miplant.mobile.ui.devices;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.model.DiscoveredDevice;
import com.miplant.mobile.model.IoTDevice;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.DeviceService;
import java.util.ArrayList;
import java.util.List;

public class AddDeviceActivity extends AppCompatActivity {
    private final List<DiscoveredDevice> discovered = new ArrayList<>();
    private String selectedId = null;
    private boolean isBusy = false;
    private int completedSteps = 1; // 1=Wi-Fi, 2=Scan, 3=Handshake, 4=Cloud

    private TextView tvRadarTitle, tvRadarSub, tvNetworkPill, tvAvailBadge, btnAdd, tvStepsSum, tvStepsPct;
    private ProgressBar pbSteps;
    private LinearLayout listContainer, timelineContainer;
    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private final Runnable pollTask = new Runnable() {
        @Override public void run() {
            if (!isBusy) scanDevices(true);
            pollHandler.postDelayed(this, 3000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_device);

        tvRadarTitle = findViewById(R.id.tvRadarTitle);
        tvRadarSub = findViewById(R.id.tvRadarSubtitle);
        tvNetworkPill = findViewById(R.id.tvRadarNetworkPill);
        tvAvailBadge = findViewById(R.id.tvAddAvailableBadge);
        btnAdd = findViewById(R.id.btnAddSelectedDevice);
        tvStepsSum = findViewById(R.id.tvAddStepsSummary);
        tvStepsPct = findViewById(R.id.tvAddStepsPct);
        pbSteps = findViewById(R.id.pbAddSteps);
        listContainer = findViewById(R.id.discoveredListContainer);
        timelineContainer = findViewById(R.id.addTimelineContainer);

        findViewById(R.id.btnAddBack).setOnClickListener(v -> finish());
        btnAdd.setOnClickListener(v -> startBinding());

        startRadarPulse(findViewById(R.id.radarPulseA), 0);
        startRadarPulse(findViewById(R.id.radarPulseB), 900);

        renderTimeline("Ready for local discovery", "Listening for broadcasting MiPlant devices...", "Select a discovered IP and tap Add", "Pending device handshake");
        scanDevices(false);
    }

    @Override protected void onResume() { super.onResume(); pollHandler.postDelayed(pollTask, 3000); }
    @Override protected void onPause() { super.onPause(); pollHandler.removeCallbacks(pollTask); }

    private void startRadarPulse(View v, long delay) {
        ObjectAnimator sx = ObjectAnimator.ofFloat(v, "scaleX", 0.85f, 1.95f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(v, "scaleY", 0.85f, 1.95f);
        ObjectAnimator al = ObjectAnimator.ofFloat(v, "alpha", 0.45f, 0f);
        for (ObjectAnimator a : new ObjectAnimator[]{sx, sy, al}) {
            a.setDuration(1800); a.setRepeatCount(ValueAnimator.INFINITE); a.setStartDelay(delay);
        }
        AnimatorSet set = new AnimatorSet();
        set.playTogether(sx, sy, al);
        set.start();
    }

    private void scanDevices(boolean silent) {
        DeviceService.getInstance().scanLocalNetwork(new ServiceCallback<List<DiscoveredDevice>>() {
            @Override public void onSuccess(List<DiscoveredDevice> data) {
                if (isFinishing() || isBusy) return;
                discovered.clear(); discovered.addAll(data);
                String ssid = !discovered.isEmpty() ? discovered.get(0).networkName : "Connected Wi-Fi";
                tvNetworkPill.setText("● Wi-Fi · " + ssid);
                tvAvailBadge.setText("● " + discovered.size() + " available · Live");
                completedSteps = 2;
                tvRadarTitle.setText(discovered.isEmpty() ? "Waiting for Unpaired Devices" : "Listening for Devices");
                tvRadarSub.setText(discovered.isEmpty()
                        ? "Make sure your smart pot is powered on and broadcasting on the network."
                        : "Still tracking nearby broadcasts · Select an IP below and tap Add.");
                renderDiscoveredList();
                renderTimeline(ssid + " · Ready", discovered.size() + " devices found · Tracking live", "Select a discovered IP and tap Add", "Pending device handshake");
            }
            @Override public void onError(String message) {}
        });
    }

    private void renderDiscoveredList() {
        listContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        if (discovered.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("Continuously tracking nearby devices...\nAny new smart pot powered on nearby will appear here automatically.");
            empty.setTextColor(0xFFB0B7C3); empty.setTextSize(12); empty.setGravity(Gravity.CENTER);
            empty.setBackgroundResource(R.drawable.bg_card_surface);
            empty.setPadding((int)(16*dp), (int)(24*dp), (int)(16*dp), (int)(24*dp));
            listContainer.addView(empty);
        } else {
            for (DiscoveredDevice d : discovered) {
                boolean sel = d.id.equals(selectedId);
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setBackgroundResource(sel ? R.drawable.bg_tab_active : R.drawable.bg_card_surface);
                card.setPadding((int)(15*dp), (int)(14*dp), (int)(15*dp), (int)(14*dp));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.bottomMargin = (int)(10*dp);
                card.setLayoutParams(lp);

                TextView ip = new TextView(this);
                ip.setText(d.ipAddress + (d.deviceCode != null ? "  (#" + d.deviceCode + ")" : ""));
                ip.setTextColor(0xFFFFFFFF); ip.setTextSize(14); ip.setTypeface(null, android.graphics.Typeface.BOLD);
                ip.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(ip);

                TextView sig = new TextView(this);
                sig.setText(d.signalStrength.substring(0, 1).toUpperCase() + d.signalStrength.substring(1));
                sig.setTextColor("strong".equals(d.signalStrength) ? 0xFF34D399 : 0xFF38BDF8);
                sig.setTextSize(11);
                sig.setBackgroundResource(R.drawable.bg_chip_dark);
                sig.setPadding((int)(9*dp), (int)(4*dp), (int)(9*dp), (int)(4*dp));
                card.addView(sig);

                card.setOnClickListener(v -> {
                    if (isBusy) return;
                    selectedId = d.id;
                    renderDiscoveredList();
                });
                listContainer.addView(card);
            }
        }

        DiscoveredDevice selDev = getSelected();
        if (selDev != null && !isBusy) {
            btnAdd.setBackgroundResource(R.drawable.bg_btn_blue_12);
            btnAdd.setTextColor(0xFFFFFFFF);
            btnAdd.setText("+ Add " + selDev.ipAddress);
        } else if (!isBusy) {
            btnAdd.setBackgroundResource(R.drawable.bg_btn_muted);
            btnAdd.setTextColor(0xFF94A3B8);
            btnAdd.setText("Select a Device to Add");
        }
    }

    private DiscoveredDevice getSelected() {
        for (DiscoveredDevice d : discovered) if (d.id.equals(selectedId)) return d;
        return null;
    }

    private void startBinding() {
        DiscoveredDevice target = getSelected();
        if (target == null || isBusy) return;
        isBusy = true;
        completedSteps = 3;
        btnAdd.setText("Syncing With Cloud...");
        tvRadarTitle.setText("Syncing With Cloud");
        tvRadarSub.setText("Binding " + target.ipAddress + " to your MiPlant account.");
        renderTimeline("Wi-Fi Ready", discovered.size() + " devices found", target.ipAddress + " connected", "Registering to cloud database...");

        DeviceService.getInstance().bindDiscoveredDevice(target, new ServiceCallback<IoTDevice>() {
            @Override public void onSuccess(IoTDevice bound) {
                isBusy = false;
                completedSteps = 4;
                tvRadarTitle.setText("Device Bound Successfully");
                tvRadarSub.setText("Default profile assigned · Ready for configuration.");
                renderTimeline("Wi-Fi Ready", "Scan complete", target.ipAddress + " connected", "Bound as #" + bound.code);
                showResultModal(true, bound, null);
            }
            @Override public void onError(String message) {
                isBusy = false;
                tvRadarTitle.setText("Binding Interrupted");
                tvRadarSub.setText(message);
                showResultModal(false, null, message);
            }
        });
    }

    private void renderTimeline(String s1, String s2, String s3, String s4) {
        int pct = completedSteps * 25;
        tvStepsSum.setText(completedSteps + " of 4 steps completed");
        tvStepsPct.setText(pct + "%");
        pbSteps.setProgress(pct);

        String[] titles = {"Connect to Wi-Fi", "Scan Local Network", "Connect to Device", "Sync & Bind to Cloud"};
        String[] details = {s1, s2, s3, s4};
        timelineContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;

        for (int i = 0; i < 4; i++) {
            boolean done = (i + 1) <= completedSteps;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, (int)(4*dp), 0, (int)(10*dp));

            TextView badge = new TextView(this);
            badge.setText(done ? "✓" : String.valueOf(i + 1));
            badge.setTextColor(done ? 0xFFFFFFFF : 0xFF64748B);
            badge.setTextSize(11); badge.setGravity(Gravity.CENTER);
            badge.setBackgroundResource(done ? R.drawable.bg_btn_green : R.drawable.bg_chip_dark);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams((int)(22*dp), (int)(22*dp));
            blp.setMarginEnd((int)(12*dp));
            row.addView(badge, blp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView t = new TextView(this);
            t.setText(titles[i]); t.setTextColor(done ? 0xFFFFFFFF : 0xFF64748B); t.setTextSize(13); t.setTypeface(null, android.graphics.Typeface.BOLD);
            TextView d = new TextView(this);
            d.setText(details[i]); d.setTextColor(done ? 0xFF93C5FD : 0xFF64748B); d.setTextSize(11);
            col.addView(t); col.addView(d);
            row.addView(col);
            timelineContainer.addView(row);
        }
    }

    private void showResultModal(boolean success, IoTDevice bound, String err) {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_modal_dark);
        card.setPadding((int)(22*dp), (int)(26*dp), (int)(22*dp), (int)(22*dp));

        ImageView ic = new ImageView(this);
        ic.setImageResource(success ? R.drawable.ic_check_circle : R.drawable.ic_alert);
        ic.setColorFilter(success ? 0xFF34D399 : 0xFFF87171);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams((int)(54*dp), (int)(54*dp));
        ilp.gravity = Gravity.CENTER_HORIZONTAL; ilp.bottomMargin = (int)(12*dp);
        card.addView(ic, ilp);

        TextView title = new TextView(this);
        title.setText(success ? "Device Added" : "Could Not Add Device");
        title.setTextColor(0xFFFFFFFF); title.setTextSize(19); title.setTypeface(null, android.graphics.Typeface.BOLD); title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText(success
                ? (bound.getDisplayTitle() + " (#" + bound.code + ") is now synced and bound to your MiPlant account.")
                : (err != null ? err : "Could not sync device to cloud database."));
        sub.setTextColor(0xFF94A3B8); sub.setTextSize(12); sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, (int)(8*dp), 0, (int)(18*dp));
        card.addView(sub);

        TextView cta = new TextView(this);
        cta.setText(success ? "Set Up →" : "Retry");
        cta.setTextColor(0xFFFFFFFF); cta.setTextSize(14); cta.setTypeface(null, android.graphics.Typeface.BOLD); cta.setGravity(Gravity.CENTER);
        cta.setBackgroundResource(success ? R.drawable.bg_btn_blue_10 : R.drawable.bg_btn_green);
        card.addView(cta, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (int)(44*dp)));

        AlertDialog dialog = new AlertDialog.Builder(this).setView(card).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        cta.setOnClickListener(v -> {
            dialog.dismiss();
            if (success && bound != null) {
                Intent i = new Intent(this, DeviceConfigActivity.class);
                i.putExtra("deviceId", bound.id);
                startActivity(i);
                finish();
            } else {
                startBinding();
            }
        });
        dialog.show();
    }
}