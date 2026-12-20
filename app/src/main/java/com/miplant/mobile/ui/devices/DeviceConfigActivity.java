package com.miplant.mobile.ui.devices;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.model.IoTDevice;
import com.miplant.mobile.model.PlantCategory;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.DeviceService;
import com.miplant.mobile.ui.view.StatusBannerHelper;
import com.miplant.mobile.ui.view.TelemetryAreaChartView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class DeviceConfigActivity extends AppCompatActivity {
    private static final String[] RANGES = {IoTDevice.RANGE_DAY, IoTDevice.RANGE_WEEK, IoTDevice.RANGE_MONTH, IoTDevice.RANGE_YEAR};
    private static final String[] RANGE_LABELS = {"Day", "Week", "Month", "Year"};
    private static final String[] DAY_LETTERS = {"M", "T", "W", "T", "F", "S", "S"};

    private IoTDevice device;
    private String activeMetric = IoTDevice.METRIC_SOIL;
    private int rangeIdx = 0;
    private boolean isManageTab = false;

    // Draft manage state
    private String[] liveDayLabels = null;
    private String draftCategoryId = "tropical", draftMode = IoTDevice.MODE_AUTO, draftTime = "07:30 AM";
    private int draftTrigger = 60;
    private List<Integer> draftDays = new ArrayList<>();

    private TextView tvHeader, tvCodePill, tvCatLabel, tvStatusPill, tvActSub, btnWaterNow;
    private View offlineBanner, panelPreview, panelManage, manageOfflineNotice, manageSliderBox, manageScheduleWrap, statusBanner;
    private TextView btnTabPreview, btnTabManage, tvChartTitle, tvChartBadge, tvMin, tvAvg, tvMax, btnRange, tvExportLabel;
    private TextView tvSoilVal, tvSoilSt, tvHumVal, tvHumSt, tvTempVal, tvTempSt, tvHeightVal;
    private View cardSoil, cardHum, cardTemp, cardHeight;
    private TelemetryAreaChartView chartView;
    private EditText etName, etCode, etDesc;
    private TextView tvNotesCount, tvTriggerPct, tvManageTime, btnSave;
    private SeekBar seekTrigger;
    private LinearLayout daysRow;
    private ImageView ivBannerIcon;
    private TextView tvBannerTitle, tvBannerMsg;

    private final Handler tickHandler = new Handler(Looper.getMainLooper());
    private final Runnable tickRunnable = new Runnable() {
        @Override public void run() {
            if (device != null) renderSummaryCard();
            tickHandler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_device_config);

        tvHeader = findViewById(R.id.tvCfgHeaderTitle); tvHeader.setSelected(true);
        tvCodePill = findViewById(R.id.tvCfgCodePill);
        tvCatLabel = findViewById(R.id.tvCfgCategoryLabel);
        tvStatusPill = findViewById(R.id.tvCfgStatusPill);
        tvActSub = findViewById(R.id.tvCfgActuatorSub);
        btnWaterNow = findViewById(R.id.btnCfgWaterNow);
        offlineBanner = findViewById(R.id.cfgOfflineBanner);
        panelPreview = findViewById(R.id.panelLivePreview);
        panelManage = findViewById(R.id.panelManageDevice);
        manageOfflineNotice = findViewById(R.id.manageOfflineNotice);
        btnTabPreview = findViewById(R.id.btnTabLivePreview);
        btnTabManage = findViewById(R.id.btnTabManageDevice);
        tvChartTitle = findViewById(R.id.tvCfgChartTitle);
        tvChartBadge = findViewById(R.id.tvCfgChartPointBadge);
        tvMin = findViewById(R.id.tvCfgMin); tvAvg = findViewById(R.id.tvCfgAvg); tvMax = findViewById(R.id.tvCfgMax);
        btnRange = findViewById(R.id.btnCfgRangeCycle); tvExportLabel = findViewById(R.id.tvCfgExportLabel);
        chartView = findViewById(R.id.cfgTelemetryChart);
        cardSoil = findViewById(R.id.cardMetricSoil); cardHum = findViewById(R.id.cardMetricHumidity);
        cardTemp = findViewById(R.id.cardMetricTemp); cardHeight = findViewById(R.id.cardMetricHeight);
        tvSoilVal = findViewById(R.id.tvMetricSoilVal); tvSoilSt = findViewById(R.id.tvMetricSoilStatus);
        tvHumVal = findViewById(R.id.tvMetricHumVal); tvHumSt = findViewById(R.id.tvMetricHumStatus);
        tvTempVal = findViewById(R.id.tvMetricTempVal); tvTempSt = findViewById(R.id.tvMetricTempStatus);
        tvHeightVal = findViewById(R.id.tvMetricHeightVal);
        etName = findViewById(R.id.etManageName); etCode = findViewById(R.id.etManageCode); etDesc = findViewById(R.id.etManageDesc);
        tvNotesCount = findViewById(R.id.tvManageNotesCount);
        manageSliderBox = findViewById(R.id.manageSliderBox); manageScheduleWrap = findViewById(R.id.manageScheduleWrap);
        tvTriggerPct = findViewById(R.id.tvManageTriggerPct); seekTrigger = findViewById(R.id.seekManageTrigger);
        daysRow = findViewById(R.id.manageDaysRow); tvManageTime = findViewById(R.id.tvManageTime);
        btnSave = findViewById(R.id.btnManageSave);
        statusBanner = findViewById(R.id.cfgStatusBanner);
        ivBannerIcon = findViewById(R.id.ivCfgBannerIcon);
        tvBannerTitle = findViewById(R.id.tvCfgBannerTitle);
        tvBannerMsg = findViewById(R.id.tvCfgBannerMsg);

        findViewById(R.id.btnCfgBack).setOnClickListener(v -> finish());
        btnTabPreview.setOnClickListener(v -> switchTab(false));
        btnTabManage.setOnClickListener(v -> switchTab(true));

        cardSoil.setOnClickListener(v -> { activeMetric = IoTDevice.METRIC_SOIL; renderPreviewTab(); });
        cardHum.setOnClickListener(v -> { activeMetric = IoTDevice.METRIC_HUMIDITY; renderPreviewTab(); });
        cardTemp.setOnClickListener(v -> { activeMetric = IoTDevice.METRIC_TEMP; renderPreviewTab(); });
        cardHeight.setOnClickListener(v -> { activeMetric = IoTDevice.METRIC_HEIGHT; renderPreviewTab(); });

        btnRange.setOnClickListener(v -> { rangeIdx = (rangeIdx + 1) % RANGES.length; renderPreviewTab(); });
        findViewById(R.id.btnCfgExportCsv).setOnClickListener(v -> exportCsv());

        btnWaterNow.setOnClickListener(v -> triggerWater());
        findViewById(R.id.btnCfgBannerReconnect).setOnClickListener(v -> showReconnectDialog());

        findViewById(R.id.catFlowering).setOnClickListener(v -> selectCategory("flowering"));
        findViewById(R.id.catSucculent).setOnClickListener(v -> selectCategory("succulent"));
        findViewById(R.id.catTropical).setOnClickListener(v -> selectCategory("tropical"));
        findViewById(R.id.catHerbs).setOnClickListener(v -> selectCategory("herbs"));

        findViewById(R.id.btnManageModeAuto).setOnClickListener(v -> { draftMode = IoTDevice.MODE_AUTO; renderManageControls(); });
        findViewById(R.id.btnManageModeSched).setOnClickListener(v -> { draftMode = IoTDevice.MODE_SCHEDULED; renderManageControls(); });
        findViewById(R.id.btnManageModeManual).setOnClickListener(v -> { draftMode = IoTDevice.MODE_MANUAL; renderManageControls(); });

        findViewById(R.id.btnManageTime).setOnClickListener(v -> openTimePicker());
        btnSave.setOnClickListener(v -> saveConfig());
        findViewById(R.id.btnManageDelete).setOnClickListener(v -> showDeleteModal());

        etDesc.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { tvNotesCount.setText(s.length() + "/255"); }
        });

        seekTrigger.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                PlantCategory cat = PlantCategory.byId(draftCategoryId);
                draftTrigger = cat.minMoisture + p;
                tvTriggerPct.setText(draftTrigger + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });

        String deviceId = getIntent().getStringExtra("deviceId");
        if (deviceId == null || deviceId.isEmpty()) { finish(); return; }
        DeviceService.getInstance().fetchDeviceById(deviceId, new ServiceCallback<IoTDevice>() {
            @Override public void onSuccess(IoTDevice data) {
                device = data;
                initDraftFromDevice();
                renderAll();
                if (device.isOnline) {
                    DeviceService.getInstance().fetchDeviceTelemetry(device, null, new ServiceCallback<DeviceService.TelemetryResult>() {
                        @Override public void onSuccess(DeviceService.TelemetryResult t) { liveDayLabels = t.dayLabels; renderAll(); }
                        @Override public void onError(String m) {}
                    });
                }
                if (!device.isOnline) showReconnectDialog();
            }
            @Override public void onError(String message) {
                StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "error", "Load Failed", message);
            }
        });
    }

    @Override protected void onResume() { super.onResume(); tickHandler.postDelayed(tickRunnable, 1000); }
    @Override protected void onPause() { super.onPause(); tickHandler.removeCallbacks(tickRunnable); }

    private void initDraftFromDevice() {
        etName.setText(device.getDisplayTitle());
        etCode.setText(device.code);
        etDesc.setText(device.description);
        tvNotesCount.setText(device.description.length() + "/255");
        draftCategoryId = device.categoryId;
        draftMode = device.mode;
        draftTrigger = device.autoTriggerMoisture;
        draftDays = new ArrayList<>(device.scheduleDays);
        draftTime = device.wateringTime;
    }

    private void renderAll() {
        tvHeader.setText(device.getDisplayTitle());
        renderSummaryCard();
        renderPreviewTab();
        renderManageControls();
    }

    private void switchTab(boolean manage) {
        isManageTab = manage;
        panelPreview.setVisibility(manage ? View.GONE : View.VISIBLE);
        panelManage.setVisibility(manage ? View.VISIBLE : View.GONE);
        btnTabPreview.setBackgroundResource(manage ? R.drawable.bg_tab_inactive : R.drawable.bg_tab_active);
        btnTabPreview.setTextColor(manage ? 0xFF94A3B8 : 0xFFFFFFFF);
        btnTabManage.setBackgroundResource(manage ? R.drawable.bg_tab_active : R.drawable.bg_tab_inactive);
        btnTabManage.setTextColor(manage ? 0xFFFFFFFF : 0xFF94A3B8);
    }

    private void renderSummaryCard() {
        PlantCategory cat = PlantCategory.byId(device.categoryId);
        tvCodePill.setText("#" + device.code);
        tvCatLabel.setText(cat.shortLabel);
        offlineBanner.setVisibility(device.isOnline ? View.GONE : View.VISIBLE);
        manageOfflineNotice.setVisibility(device.isOnline ? View.GONE : View.VISIBLE);
        tvStatusPill.setBackgroundResource(device.isOnline ? R.drawable.bg_pill_online : R.drawable.bg_pill_offline);
        tvStatusPill.setText(device.isOnline ? "● ONLINE" : "● OFFLINE");
        tvStatusPill.setTextColor(device.isOnline ? 0xFF86EFAC : 0xFFFCA5A5);

        DeviceService.WateringState ws = DeviceService.getInstance().getWateringState(device.id);
        boolean isW = "watering".equals(ws.status), isC = "cooldown".equals(ws.status);
        if (!device.isOnline) {
            tvActSub.setText("Offline · Watering unavailable");
            btnWaterNow.setText("Offline");
            btnWaterNow.setAlpha(0.55f);
        } else if (isW) {
            tvActSub.setText("Dispensing water · Soil at " + device.soilMoisturePercent + "%");
            btnWaterNow.setText("Watering...");
            btnWaterNow.setAlpha(0.85f);
        } else if (isC) {
            String cd = DeviceService.formatCooldownTimer(ws.remainingCooldownSec);
            tvActSub.setText("Cooldown active · available in " + cd);
            btnWaterNow.setText(cd);
            btnWaterNow.setAlpha(0.75f);
        } else {
            tvActSub.setText("Soil Moisture at " + device.soilMoisturePercent + "%");
            btnWaterNow.setText("Click to Water");
            btnWaterNow.setAlpha(1f);
        }
    }

    private void renderPreviewTab() {
        PlantCategory cat = PlantCategory.byId(device.categoryId);
        tvSoilVal.setText(device.soilMoisturePercent + "%");
        tvSoilSt.setText(evalStatus(device.soilMoisturePercent, device.targetMinMoisture, device.targetMaxMoisture));
        tvHumVal.setText(device.airHumidityPercent + "%");
        tvHumSt.setText(evalStatus(device.airHumidityPercent, cat.recommendedHumidityMin, cat.recommendedHumidityMax));
        tvTempVal.setText(device.temperatureC + "°C");
        tvTempSt.setText(evalStatus(device.temperatureC, cat.recommendedTempMinC, cat.recommendedTempMaxC));
        tvHeightVal.setText(device.plantHeightCm + "cm");

        highlightMetricCard(cardSoil, IoTDevice.METRIC_SOIL.equals(activeMetric), 0xFFB86E39);
        highlightMetricCard(cardHum, IoTDevice.METRIC_HUMIDITY.equals(activeMetric), 0xFF7FB3FF);
        highlightMetricCard(cardTemp, IoTDevice.METRIC_TEMP.equals(activeMetric), 0xFF22D3EE);
        highlightMetricCard(cardHeight, IoTDevice.METRIC_HEIGHT.equals(activeMetric), 0xFF34D399);

        String rangeKey = RANGES[rangeIdx], rangeLbl = RANGE_LABELS[rangeIdx];
        List<Integer> vals = device.getSeries(activeMetric, rangeKey);
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, sum = 0;
        for (int v : vals) { if (v < min) min = v; if (v > max) max = v; sum += v; }
        int avg = vals.isEmpty() ? 0 : Math.round((float) sum / vals.size());

        String title, unit; int stroke, top, bot;
        if (IoTDevice.METRIC_HUMIDITY.equals(activeMetric)) { title="Air Humidity"; unit="%"; stroke=0xFF93C5FD; top=0xFF60A5FA; bot=0xFF1E3A5F; }
        else if (IoTDevice.METRIC_TEMP.equals(activeMetric)) { title="Temperature"; unit="°C"; stroke=0xFF38BDF8; top=0xFF06B6D4; bot=0xFF13374B; }
        else if (IoTDevice.METRIC_HEIGHT.equals(activeMetric)) { title="Plant Height"; unit="cm"; stroke=0xFF4ADE80; top=0xFF10B981; bot=0xFF113A2F; }
        else { title="Soil Moisture"; unit="%"; stroke=0xFFCC864F; top=0xFF9A5B2F; bot=0xFF4A2C19; }

        tvChartTitle.setText(title);
        tvMin.setText("Min: " + (vals.isEmpty() ? 0 : min) + unit);
        tvAvg.setText("Avg: " + avg + unit);
        tvMax.setText("Max: " + (vals.isEmpty() ? 0 : max) + unit);

        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < 4; i++) dots.append(i == rangeIdx ? " ●" : " ○");
        btnRange.setText("Range: " + rangeLbl + " " + dots);
        tvExportLabel.setText("Export " + rangeLbl + " CSV");

        chartView.setOnPointSelectedListener((idx, lbl, val) -> tvChartBadge.setText(lbl + " · " + val + unit));
        chartView.setChartData(vals, (IoTDevice.RANGE_DAY.equals(rangeKey) && liveDayLabels != null && liveDayLabels.length == vals.size() ? liveDayLabels : IoTDevice.getAxisLabelsForRange(rangeKey)), unit, stroke, top, bot);
    }

    private void highlightMetricCard(View card, boolean selected, int borderColor) {
        float dp = getResources().getDisplayMetrics().density;
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(selected ? 0xFF162943 : 0xFF14243B);
        bg.setStroke((int) (1.3f * dp), selected ? borderColor : 0xFF283A4B);
        bg.setCornerRadius(12 * dp);
        card.setBackground(bg);
    }

    private String evalStatus(int v, int min, int max) {
        return v < min ? "Below" : (v > max ? "Over" : "Normal");
    }

    private void selectCategory(String id) {
        draftCategoryId = id;
        PlantCategory cat = PlantCategory.byId(id);
        draftTrigger = Math.max(cat.minMoisture, Math.min(cat.maxMoisture, draftTrigger));
        renderManageControls();
    }

    private void renderManageControls() {
        findViewById(R.id.catFlowering).setBackgroundResource("flowering".equals(draftCategoryId) ? R.drawable.bg_category_selected : R.drawable.bg_input_dark);
        findViewById(R.id.catSucculent).setBackgroundResource("succulent".equals(draftCategoryId) ? R.drawable.bg_category_selected : R.drawable.bg_input_dark);
        findViewById(R.id.catTropical).setBackgroundResource("tropical".equals(draftCategoryId) ? R.drawable.bg_category_selected : R.drawable.bg_input_dark);
        findViewById(R.id.catHerbs).setBackgroundResource("herbs".equals(draftCategoryId) ? R.drawable.bg_category_selected : R.drawable.bg_input_dark);

        styleManageMode(findViewById(R.id.btnManageModeAuto), IoTDevice.MODE_AUTO.equals(draftMode));
        styleManageMode(findViewById(R.id.btnManageModeSched), IoTDevice.MODE_SCHEDULED.equals(draftMode));
        styleManageMode(findViewById(R.id.btnManageModeManual), IoTDevice.MODE_MANUAL.equals(draftMode));

        PlantCategory cat = PlantCategory.byId(draftCategoryId);
        manageSliderBox.setVisibility(IoTDevice.MODE_AUTO.equals(draftMode) ? View.VISIBLE : View.GONE);
        seekTrigger.setMax(Math.max(1, cat.maxMoisture - cat.minMoisture));
        seekTrigger.setProgress(Math.max(0, draftTrigger - cat.minMoisture));
        tvTriggerPct.setText(draftTrigger + "%");

        boolean isManual = IoTDevice.MODE_MANUAL.equals(draftMode);
        manageScheduleWrap.setAlpha(isManual ? 0.42f : 1f);
        tvManageTime.setText(draftTime);

        daysRow.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        for (int i = 0; i < 7; i++) {
            int dayIdx = i;
            boolean sel = draftDays.contains(dayIdx);
            TextView pill = new TextView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (34 * dp), 1f);
            if (i < 6) lp.setMarginEnd((int) (6 * dp));
            pill.setLayoutParams(lp);
            pill.setGravity(Gravity.CENTER);
            pill.setText(DAY_LETTERS[i]);
            pill.setTextSize(12);
            pill.setTextColor(sel ? 0xFFFFFFFF : 0xFFD1D5DB);
            pill.setBackgroundResource(sel ? R.drawable.bg_category_selected : R.drawable.bg_input_dark);
            pill.setOnClickListener(v -> {
                if (isManual || !device.isOnline) return;
                if (draftDays.contains(dayIdx)) draftDays.remove(Integer.valueOf(dayIdx));
                else { draftDays.add(dayIdx); Collections.sort(draftDays); }
                renderManageControls();
            });
            daysRow.addView(pill);
        }

        btnSave.setEnabled(device.isOnline);
        btnSave.setAlpha(device.isOnline ? 1f : 0.45f);
        btnSave.setText(device.isOnline ? "Save Configuration" : "Reconnect to Save");
    }

    private void styleManageMode(TextView tv, boolean sel) {
        tv.setBackgroundResource(sel ? R.drawable.bg_tab_active : R.drawable.bg_input_dark);
        tv.setTextColor(sel ? 0xFFFFFFFF : 0xFF94A3B8);
    }

    private void openTimePicker() {
        if (IoTDevice.MODE_MANUAL.equals(draftMode) || !device.isOnline) return;
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            String period = hourOfDay >= 12 ? "PM" : "AM";
            int h12 = hourOfDay % 12 == 0 ? 12 : hourOfDay % 12;
            draftTime = String.format(Locale.US, "%02d:%02d %s", h12, minute, period);
            tvManageTime.setText(draftTime);
        }, 7, 30, false).show();
    }

    private void triggerWater() {
        if (device == null || !device.isOnline) return;
        DeviceService.getInstance().triggerManualWatering(device, new ServiceCallback<Boolean>() {
            @Override public void onSuccess(Boolean ok) {
                renderSummaryCard();
                StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg,
                        "info", "Watering Triggered", "Actuator pulse sent to #" + device.code + " (4s cycle · 5m cooldown).");
            }
            @Override public void onError(String message) {
                StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg,
                        "warning", "Watering Paused", message);
            }
        });
    }

    private void saveConfig() {
        if (device == null || !device.isOnline) return;
        DeviceService.getInstance().updateDeviceConfig(
                device, etName.getText().toString(), etCode.getText().toString(), etDesc.getText().toString(),
                draftCategoryId, draftMode, draftTrigger, draftDays, draftTime,
                new ServiceCallback<IoTDevice>() {
                    @Override public void onSuccess(IoTDevice updated) {
                        device = updated;
                        renderAll();
                        StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg,
                                "info", "Configuration Saved", updated.getDisplayTitle() + " (#" + updated.code + ") updated.");
                    }
                    @Override public void onError(String message) {
                        StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg,
                                "error", "Validation Error", message);
                    }
                });
    }

    private void exportCsv() {
        if (device == null) return;
        String rangeKey = RANGES[rangeIdx];
        List<Integer> vals = device.getSeries(activeMetric, rangeKey);
        String[] labels = (IoTDevice.RANGE_DAY.equals(rangeKey) && liveDayLabels != null && liveDayLabels.length == vals.size()) ? liveDayLabels : IoTDevice.getAxisLabelsForRange(rangeKey);
        StringBuilder sb = new StringBuilder("device_name,device_code,metric,range,period,value\n");
        for (int i = 0; i < vals.size(); i++) {
            sb.append(device.getDisplayTitle()).append(",#").append(device.code).append(",")
                    .append(activeMetric).append(",").append(rangeKey).append(",")
                    .append(i < labels.length ? labels[i] : ("T" + (i + 1))).append(",").append(vals.get(i)).append("\n");
        }
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT, device.getDisplayTitle() + " Telemetry CSV");
        share.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(share, "Export Telemetry CSV"));
    }

    private void showDeleteModal() {
        float dp = getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_modal_dark);
        card.setPadding((int)(20*dp), (int)(22*dp), (int)(20*dp), (int)(20*dp));

        ImageView trash = new ImageView(this);
        trash.setImageResource(R.drawable.ic_trash);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams((int)(52*dp), (int)(52*dp));
        tlp.gravity = Gravity.CENTER_HORIZONTAL; tlp.bottomMargin = (int)(10*dp);
        card.addView(trash, tlp);

        TextView title = new TextView(this);
        title.setText("Delete This Instance?"); title.setTextColor(0xFFFFFFFF); title.setTextSize(19);
        title.setTypeface(null, android.graphics.Typeface.BOLD); title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Unpairs hardware node #" + device.code + ", removes watering schedules, and clears telemetry bindings. This cannot be undone.");
        sub.setTextColor(0xFF94A3B8); sub.setTextSize(12); sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, (int)(8*dp), 0, (int)(14*dp));
        card.addView(sub);

        CheckBox cb = new CheckBox(this);
        cb.setText("I understand this instance will be permanently removed");
        cb.setTextColor(0xFFD1D5DB); cb.setTextSize(11);
        card.addView(cb);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, (int)(16*dp), 0, 0);

        TextView btnCancel = new TextView(this);
        btnCancel.setText("Cancel"); btnCancel.setTextColor(0xFFFFFFFF); btnCancel.setGravity(Gravity.CENTER);
        btnCancel.setBackgroundResource(R.drawable.bg_btn_muted);
        LinearLayout.LayoutParams blp1 = new LinearLayout.LayoutParams(0, (int)(40*dp), 1f);
        blp1.setMarginEnd((int)(10*dp));
        row.addView(btnCancel, blp1);

        TextView btnConfirm = new TextView(this);
        btnConfirm.setText("Yes, Delete"); btnConfirm.setTextColor(0xFFFFFFFF); btnConfirm.setGravity(Gravity.CENTER);
        btnConfirm.setBackgroundResource(R.drawable.bg_btn_delete_red); btnConfirm.setAlpha(0.4f);
        row.addView(btnConfirm, new LinearLayout.LayoutParams(0, (int)(40*dp), 1f));
        card.addView(row);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(card).create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        cb.setOnCheckedChangeListener((b, checked) -> btnConfirm.setAlpha(checked ? 1f : 0.4f));
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            if (!cb.isChecked()) return;
            DeviceService.getInstance().deleteDevice(device.id, new ServiceCallback<Boolean>() {
                @Override public void onSuccess(Boolean ok) { dialog.dismiss(); finish(); }
                @Override public void onError(String msg) {
                    dialog.dismiss();
                    StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "error", "Delete Failed", msg);
                }
            });
        });
        dialog.show();
    }

    private void showReconnectDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Device Disconnected")
                .setMessage(device.getDisplayTitle() + " (#" + device.code + ") is offline. Live controls are temporarily disabled.")
                .setPositiveButton("Reconnect", (d, w) -> DeviceService.getInstance().fetchDeviceById(device.id, new ServiceCallback<IoTDevice>() {
                    @Override public void onSuccess(IoTDevice refreshed) {
                        device = refreshed; renderAll();
                        StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg,
                                refreshed.isOnline ? "info" : "warning",
                                refreshed.isOnline ? "Device Reconnected" : "Still Offline",
                                refreshed.isOnline ? "#" + refreshed.code + " is back online." : "Check device power & Wi-Fi connection.");
                    }
                    @Override public void onError(String msg) {}
                }))
                .setNegativeButton("View Offline", null)
                .show();
    }
}