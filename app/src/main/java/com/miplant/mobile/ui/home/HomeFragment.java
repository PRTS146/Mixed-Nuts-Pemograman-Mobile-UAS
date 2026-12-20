package com.miplant.mobile.ui.home;

import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;
import com.miplant.mobile.MainActivity;
import com.miplant.mobile.R;
import com.miplant.mobile.model.ActivityEvent;
import com.miplant.mobile.model.IoTDevice;
import com.miplant.mobile.model.UserProfile;
import com.miplant.mobile.model.WeatherForecast;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.service.ActivityService;
import com.miplant.mobile.service.DeviceService;
import com.miplant.mobile.service.WeatherService;
import com.miplant.mobile.ui.view.RotatingWaterRingView;
import com.miplant.mobile.ui.view.StatusBannerHelper;
import com.miplant.mobile.ui.view.TelemetryAreaChartView;
import com.miplant.mobile.ui.view.WeatherHeroBackdropView;
import com.miplant.mobile.util.SessionManager;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class HomeFragment extends Fragment {
    private TextView tvGreeting, tvDisplayName, tvWeatherDate, tvWeatherLoc, tvWeatherCond, tvWeatherTemp;
    private TextView tvWind, tvHumidity, tvRain, tvToday, tvTomorrow, tvActHint, tvActEmpty, tvDummyLabel;
    private View lineToday, lineTomorrow, btnDummyClear, statusBanner;
    private ImageView ivWeatherHero, ivBannerIcon;
    private TextView tvBannerTitle, tvBannerMsg;
    private WeatherHeroBackdropView weatherBackdrop;
    private RecyclerView rvHourly;
    private LinearLayout activityContainer;
    private ViewPager2 actuatorPager;

    private WeatherForecast currentWeather = new WeatherForecast();
    private boolean showTomorrow = false;
    private final List<IoTDevice> devices = new ArrayList<>();
    private ActuatorPagerAdapter actuatorAdapter;

    private final Handler tickHandler = new Handler(Looper.getMainLooper());
    private final Runnable tickRunnable = new Runnable() {
        @Override public void run() {
            if (actuatorAdapter != null) actuatorAdapter.notifyDataSetChanged();
            tickHandler.postDelayed(this, 1000);
        }
    };

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        tvGreeting = v.findViewById(R.id.tvHomeGreeting);
        tvDisplayName = v.findViewById(R.id.tvHomeDisplayName);
        tvWeatherDate = v.findViewById(R.id.tvWeatherDate);
        tvWeatherLoc = v.findViewById(R.id.tvWeatherLocation);
        tvWeatherCond = v.findViewById(R.id.tvWeatherCondition);
        tvWeatherTemp = v.findViewById(R.id.tvWeatherTemp);
        tvWind = v.findViewById(R.id.tvWeatherWind);
        tvHumidity = v.findViewById(R.id.tvWeatherHumidity);
        tvRain = v.findViewById(R.id.tvWeatherRain);
        ivWeatherHero = v.findViewById(R.id.ivWeatherHeroIcon);
        weatherBackdrop = v.findViewById(R.id.weatherHeroBackdrop);
        tvToday = v.findViewById(R.id.tvForecastToday);
        tvTomorrow = v.findViewById(R.id.tvForecastTomorrow);
        lineToday = v.findViewById(R.id.lineForecastToday);
        lineTomorrow = v.findViewById(R.id.lineForecastTomorrow);
        rvHourly = v.findViewById(R.id.rvHourlyWeather);
        activityContainer = v.findViewById(R.id.homeActivityListContainer);
        actuatorPager = v.findViewById(R.id.actuatorPager);
        tvActHint = v.findViewById(R.id.tvActuatorSlideHint);
        tvActEmpty = v.findViewById(R.id.tvActuatorEmpty);
        tvDummyLabel = v.findViewById(R.id.tvDummyLabel);
        btnDummyClear = v.findViewById(R.id.btnDummyClear);
        statusBanner = v.findViewById(R.id.homeStatusBanner);
        ivBannerIcon = v.findViewById(R.id.ivHomeBannerIcon);
        tvBannerTitle = v.findViewById(R.id.tvHomeBannerTitle);
        tvBannerMsg = v.findViewById(R.id.tvHomeBannerMsg);

        rvHourly.setLayoutManager(new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        actuatorAdapter = new ActuatorPagerAdapter();
        actuatorPager.setAdapter(actuatorAdapter);
        actuatorPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override public void onPageSelected(int pos) { updateActuatorHint(pos); }
        });

        v.findViewById(R.id.btnRefreshWeather).setOnClickListener(x -> loadWeather());
        v.findViewById(R.id.btnForecastToday).setOnClickListener(x -> { showTomorrow = false; renderWeather(); });
        v.findViewById(R.id.btnForecastTomorrow).setOnClickListener(x -> { showTomorrow = true; renderWeather(); });

        v.findViewById(R.id.qfNotifications).setOnClickListener(x -> openScreen("com.miplant.mobile.ui.profile.NotificationsManagerActivity", "Notification Manager"));
        v.findViewById(R.id.qfProfile).setOnClickListener(x -> openScreen("com.miplant.mobile.ui.profile.EditProfileActivity", "Edit Profile"));
        v.findViewById(R.id.qfGuide).setOnClickListener(x -> openScreen("com.miplant.mobile.ui.profile.ManualGuideActivity", "User Guide"));
        v.findViewById(R.id.qfFilterUi).setOnClickListener(x -> openScreen("com.miplant.mobile.ui.profile.PreferenceFilterUiActivity", "Preference Filter UI"));

        v.findViewById(R.id.btnHomeActivityLog).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(MainActivity.TAB_ACTIVITY, null);
        });

        v.findViewById(R.id.btnDummyAddDevice).setOnClickListener(x -> {
            DeviceService.getInstance().injectTestDiscoveredDevice();
            openScreen("com.miplant.mobile.ui.devices.AddDeviceActivity", "Add Device");
        });

        btnDummyClear.setOnClickListener(x -> {
            DeviceService.getInstance().clearSimulatedDevices();
            loadDashboard();
        });

        WeatherForecast cached = WeatherService.getCached();
        if (cached != null) { currentWeather = cached; renderWeather(); }
        loadWeather();
    }

    private void openScreen(String className, String label) {
        try {
            startActivity(new Intent(requireContext(), Class.forName(className)));
        } catch (Exception e) {
            StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg,
                    "info", label, "Screen will activate in Step 5 / Step 6.");
        }
    }

    @Override public void onResume() {
        super.onResume();
        updateGreetingAndUser();
        loadDashboard();
        tickHandler.postDelayed(tickRunnable, 1000);
    }

    @Override public void onPause() {
        super.onPause();
        tickHandler.removeCallbacks(tickRunnable);
    }

    private void updateGreetingAndUser() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        tvGreeting.setText(h < 12 ? "Good morning," : (h < 17 ? "Good afternoon," : (h < 21 ? "Good evening," : "Good night,")));
        UserProfile p = SessionManager.getInstance().getUserProfile();
        tvDisplayName.setText(p.displayName != null && !p.displayName.isEmpty() ? p.displayName : "MiPlant User");
    }

    private void loadWeather() {
        tvWeatherLoc.setText("Updating...");
        WeatherService.loadCurrentWeather(requireContext(), new ServiceCallback<WeatherForecast>() {
            @Override public void onSuccess(WeatherForecast data) { if (isAdded()) { currentWeather = data; renderWeather(); } }
            @Override public void onError(String message) {}
        });
    }

    private void renderWeather() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        weatherBackdrop.setWeatherTheme(currentWeather.current.condition, hour < 6 || hour >= 18);
        tvWeatherDate.setText(currentWeather.current.dateLabel);
        tvWeatherLoc.setText(currentWeather.locationLabel.isEmpty() ? "Batam" : currentWeather.locationLabel);
        tvWeatherCond.setText("● " + WeatherForecast.conditionLabel(currentWeather.current.condition));
        tvWeatherTemp.setText(currentWeather.current.tempC + "°C");
        tvWind.setText(currentWeather.current.windSpeedMs + " m/s");
        tvHumidity.setText(currentWeather.current.humidityPct + "%");
        tvRain.setText(currentWeather.current.rainChancePct + "%");
        ivWeatherHero.setImageResource(iconForCond(currentWeather.current.condition));

        tvToday.setTextColor(showTomorrow ? 0xFF64748B : 0xFFFFFFFF);
        tvTomorrow.setTextColor(showTomorrow ? 0xFFFFFFFF : 0xFF64748B);
        lineToday.setBackgroundColor(showTomorrow ? 0x00000000 : 0xFF168FFF);
        lineTomorrow.setBackgroundColor(showTomorrow ? 0xFF168FFF : 0x00000000);

        List<WeatherForecast.HourlyPoint> raw = showTomorrow ? currentWeather.tomorrow : currentWeather.today;
        List<WeatherForecast.HourlyPoint> visible = new ArrayList<>();
        if (!showTomorrow) {
            for (WeatherForecast.HourlyPoint pt : raw) if (pt.hour24 >= hour) visible.add(pt);
            if (visible.size() < 6 && raw.size() >= 6) visible = raw.subList(raw.size() - 6, raw.size());
        } else {
            for (WeatherForecast.HourlyPoint pt : raw) if (pt.hour24 >= 6) visible.add(pt);
        }
        List<WeatherForecast.HourlyPoint> slots = visible;
        rvHourly.setAdapter(new RecyclerView.Adapter<HourlyVH>() {
            @NonNull @Override public HourlyVH onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
                return new HourlyVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hourly_weather, parent, false));
            }
            @Override public void onBindViewHolder(@NonNull HourlyVH h, int pos) {
                WeatherForecast.HourlyPoint pt = slots.get(pos);
                boolean act = !showTomorrow ? (pt.hour24 == hour) : (pos == 0);
                h.root.setBackgroundResource(act ? R.drawable.bg_weather_active_card : R.drawable.bg_card_surface);
                h.time.setText(!showTomorrow && act ? "Now" : pt.timeLabel);
                h.time.setTextColor(act ? 0xFFE0F2FE : 0xFFB0B7C3);
                h.temp.setText(pt.tempC + "°");
                h.icon.setImageResource(iconForCond(pt.condition));
            }
            @Override public int getItemCount() { return slots.size(); }
        });
    }

    private int iconForCond(String c) {
        if ("rain".equals(c) || "drizzle".equals(c) || "storm".equals(c)) return R.drawable.ic_cloud_rain;
        if ("cloud".equals(c)) return R.drawable.ic_cloud;
        return R.drawable.ic_sun;
    }

    private void loadDashboard() {
        int dc = DeviceService.getInstance().getSimulatedDeviceCount();
        tvDummyLabel.setText("Test Add Device (Dummy)" + (dc > 0 ? " · " + dc + " aktif" : ""));
        btnDummyClear.setVisibility(dc > 0 ? View.VISIBLE : View.GONE);

        ActivityService.fetchActivityFeed(new ServiceCallback<List<ActivityEvent>>() {
            @Override public void onSuccess(List<ActivityEvent> data) { if (isAdded()) renderCompactActivity(data); }
            @Override public void onError(String message) {}
        });

        DeviceService.getInstance().fetchDevices(new ServiceCallback<List<IoTDevice>>() {
            @Override public void onSuccess(List<IoTDevice> data) {
                if (!isAdded()) return;
                devices.clear(); devices.addAll(data);
                if (devices.isEmpty()) {
                    tvActEmpty.setVisibility(View.VISIBLE); actuatorPager.setVisibility(View.GONE); tvActHint.setText("No devices");
                } else {
                    tvActEmpty.setVisibility(View.GONE); actuatorPager.setVisibility(View.VISIBLE);
                    actuatorAdapter.notifyDataSetChanged(); updateActuatorHint(actuatorPager.getCurrentItem());
                }
            }
            @Override public void onError(String message) {
                if (isAdded() && devices.isEmpty()) { tvActEmpty.setVisibility(View.VISIBLE); actuatorPager.setVisibility(View.GONE); tvActHint.setText("No devices"); }
            }
        });
    }

    private void updateActuatorHint(int pos) {
        tvActHint.setText(devices.isEmpty() ? "No devices" : ((pos + 1) + " / " + devices.size() + " · Swipe"));
    }

    private void renderCompactActivity(List<ActivityEvent> list) {
        activityContainer.removeAllViews();
        float dp = getResources().getDisplayMetrics().density;
        if (list.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No activity recorded yet.");
            empty.setTextColor(0xFFB0B7C3); empty.setTextSize(12); empty.setGravity(Gravity.CENTER);
            empty.setPadding((int)(16*dp), (int)(26*dp), (int)(16*dp), (int)(26*dp));
            activityContainer.addView(empty);
            return;
        }
        int limit = Math.min(list.size(), 5);
        for (int i = 0; i < limit; i++) {
            ActivityEvent ev = list.get(i);
            ActivityEvent.Template tpl = ActivityEvent.getTemplate(ev.eventType);
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding((int)(14*dp), (int)(11*dp), (int)(14*dp), (int)(11*dp));

            FrameLayout badge = new FrameLayout(requireContext());
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(tpl.badgeBgColor); bg.setStroke((int)dp, tpl.badgeBorderColor); bg.setCornerRadius(9*dp);
            badge.setBackground(bg);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams((int)(34*dp), (int)(34*dp));
            blp.setMarginEnd((int)(12*dp)); badge.setLayoutParams(blp);
            ImageView ic = new ImageView(requireContext());
            ic.setImageResource(tpl.iconRes); ic.setColorFilter(0xFFFFFFFF);
            badge.addView(ic, new FrameLayout.LayoutParams((int)(16*dp), (int)(16*dp), Gravity.CENTER));
            row.addView(badge);

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            TextView title = new TextView(requireContext());
            title.setText(tpl.label + (ev.deviceName.isEmpty() ? "" : " - " + ev.deviceName));
            title.setTextColor(0xFFFFFFFF); title.setTextSize(12); title.setSingleLine(true);
            TextView ts = new TextView(requireContext());
            ts.setText(ev.timestamp); ts.setTextColor(0xFFB0B7C3); ts.setTextSize(10);
            col.addView(title); col.addView(ts); row.addView(col);

            ImageView chev = new ImageView(requireContext());
            chev.setImageResource(R.drawable.ic_chevron_right);
            chev.setLayoutParams(new LinearLayout.LayoutParams((int)(16*dp), (int)(16*dp)));
            row.addView(chev);

            row.setOnClickListener(v -> {
                if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(MainActivity.TAB_ACTIVITY, ev.id);
            });
            activityContainer.addView(row);

            if (i < limit - 1) {
                View div = new View(requireContext());
                div.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) dp));
                div.setBackgroundColor(0xBF283A4B);
                activityContainer.addView(div);
            }
        }
    }

    static class HourlyVH extends RecyclerView.ViewHolder {
        View root; TextView time, temp; ImageView icon;
        HourlyVH(View v) { super(v); root=v.findViewById(R.id.hourlyCardRoot); time=v.findViewById(R.id.tvHourlyTime); temp=v.findViewById(R.id.tvHourlyTemp); icon=v.findViewById(R.id.ivHourlyIcon); }
    }

    class ActuatorPagerAdapter extends RecyclerView.Adapter<ActuatorVH> {
        @NonNull @Override public ActuatorVH onCreateViewHolder(@NonNull ViewGroup parent, int vt) {
            return new ActuatorVH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_actuator_slide, parent, false));
        }

        @Override public void onBindViewHolder(@NonNull ActuatorVH h, int pos) {
            IoTDevice dev = devices.get(pos);
            h.tvName.setText(dev.name); h.tvName.setSelected(true);
            h.statusPill.setBackgroundResource(dev.isOnline ? R.drawable.bg_pill_online : R.drawable.bg_pill_offline);
            h.tvStatus.setText(dev.isOnline ? "Online" : "Offline");
            h.tvStatus.setTextColor(dev.isOnline ? 0xFF86EFAC : 0xFFFCA5A5);

            bindMode(h.btnAuto, IoTDevice.MODE_AUTO.equals(dev.mode), dev.isOnline);
            bindMode(h.btnSched, IoTDevice.MODE_SCHEDULED.equals(dev.mode), dev.isOnline);
            bindMode(h.btnManual, IoTDevice.MODE_MANUAL.equals(dev.mode), dev.isOnline);

            View.OnClickListener mc = v -> {
                if (!dev.isOnline) return;
                String m = v == h.btnAuto ? IoTDevice.MODE_AUTO : (v == h.btnSched ? IoTDevice.MODE_SCHEDULED : IoTDevice.MODE_MANUAL);
                DeviceService.getInstance().updateDeviceMode(dev, m, new ServiceCallback<IoTDevice>() {
                    @Override public void onSuccess(IoTDevice d) { notifyDataSetChanged(); }
                    @Override public void onError(String msg) { StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "warning", "Mode Update", msg); }
                });
            };
            h.btnAuto.setOnClickListener(mc); h.btnSched.setOnClickListener(mc); h.btnManual.setOnClickListener(mc);

            DeviceService.WateringState ws = DeviceService.getInstance().getWateringState(dev.id);
            boolean isW = "watering".equals(ws.status), isC = "cooldown".equals(ws.status), isOver = dev.soilMoisturePercent >= dev.targetMaxMoisture;
            h.waterRing.setRingMode(isW, isC, !dev.isOnline);

            if (isC) {
                h.btnWater.setBackgroundResource(R.drawable.bg_circle_refresh);
                h.ivWaterIcon.setImageResource(R.drawable.ic_clock); h.ivWaterIcon.setColorFilter(0xFF38BDF8);
                h.tvWaterLabel.setText(DeviceService.formatCooldownTimer(ws.remainingCooldownSec)); h.tvWaterLabel.setTextColor(0xFFFFFFFF);
                h.tvCooldownSub.setVisibility(View.VISIBLE); h.tvHint.setText("5-minute cooldown active after watering");
            } else {
                h.tvCooldownSub.setVisibility(View.GONE); h.ivWaterIcon.setImageResource(R.drawable.ic_droplets);
                if (!dev.isOnline) {
                    h.btnWater.setBackgroundResource(R.drawable.bg_circle_add); h.btnWater.setAlpha(0.65f);
                    h.ivWaterIcon.setColorFilter(0xFF64748B); h.tvWaterLabel.setText("OFFLINE"); h.tvWaterLabel.setTextColor(0xFF475569);
                    h.tvHint.setText("Device offline · watering unavailable");
                } else if (isW) {
                    h.btnWater.setAlpha(1f); h.btnWater.setBackgroundResource(R.drawable.bg_circle_avatar);
                    h.ivWaterIcon.setColorFilter(0xFFFFFFFF); h.tvWaterLabel.setText("WATERING"); h.tvWaterLabel.setTextColor(0xFFFFFFFF);
                    h.tvHint.setText("Dispensing water automatically...");
                } else {
                    h.btnWater.setAlpha(1f); h.btnWater.setBackgroundResource(R.drawable.bg_circle_add);
                    h.ivWaterIcon.setColorFilter(isOver ? 0xFFF59E0B : 0xFF0284C7);
                    h.tvWaterLabel.setText("WATER"); h.tvWaterLabel.setTextColor(isOver ? 0xFFB45309 : 0xFF0F172A);
                    h.tvHint.setText(isOver ? "Moisture limit reached · tap to view alert" : "Tap to start manual watering");
                }
            }

            h.btnWater.setOnClickListener(v -> {
                if (!dev.isOnline || isW || isC) return;
                DeviceService.getInstance().triggerManualWatering(dev, new ServiceCallback<Boolean>() {
                    @Override public void onSuccess(Boolean ok) { notifyDataSetChanged(); }
                    @Override public void onError(String msg) { StatusBannerHelper.showStatusBanner(statusBanner, ivBannerIcon, tvBannerTitle, tvBannerMsg, "warning", "Moisture Threshold", msg); }
                });
            });

            h.tvCategoryRange.setText(dev.categoryName + " · " + dev.targetMinMoisture + "–" + dev.targetMaxMoisture + "%");
            h.tvMoisturePct.setText(dev.soilMoisturePercent + "%");
            h.tvMoistureStatus.setText(isOver ? "● Over Limit" : (dev.soilMoisturePercent < dev.targetMinMoisture ? "● Below" : "● Normal"));
            h.tvMoistureStatus.setTextColor(isOver ? 0xFFFCA5A5 : (dev.soilMoisturePercent < dev.targetMinMoisture ? 0xFFFCD34D : 0xFFCBD5E1));

            List<Integer> hist = dev.moistureHistory;
            int min = dev.soilMoisturePercent, max = dev.soilMoisturePercent, sum = 0;
            if (!hist.isEmpty()) { min = Integer.MAX_VALUE; max = Integer.MIN_VALUE; for (int val : hist) { if (val < min) min = val; if (val > max) max = val; sum += val; } }
            h.tvMin.setText("Min: " + min + "%");
            h.tvAvg.setText("Avg: " + (hist.isEmpty() ? dev.soilMoisturePercent : Math.round((float) sum / hist.size())) + "%");
            h.tvMax.setText("Max: " + max + "%");

            h.chart.setOnPointSelectedListener((idx, lbl, val) -> h.tvActivePoint.setText(lbl + " · " + val + "%"));
            h.chart.setChartData(hist, IoTDevice.getAxisLabelsForRange(IoTDevice.RANGE_DAY), "%", 0xFFD4844C, 0xFFC97A4A, 0xFF7C3E1D);
        }

        private void bindMode(TextView tv, boolean sel, boolean online) {
            tv.setBackgroundResource(sel ? R.drawable.bg_mode_selected : 0);
            tv.setTextColor(sel ? 0xFFFFFFFF : 0xFFB0B7C3);
            tv.setAlpha(online ? 1f : 0.48f);
        }
        @Override public int getItemCount() { return devices.size(); }
    }

    static class ActuatorVH extends RecyclerView.ViewHolder {
        TextView tvName, tvStatus, btnAuto, btnSched, btnManual, tvWaterLabel, tvCooldownSub, tvHint;
        TextView tvCategoryRange, tvMoisturePct, tvMoistureStatus, tvMin, tvAvg, tvMax, tvActivePoint;
        View statusPill, btnWater; ImageView ivWaterIcon; RotatingWaterRingView waterRing; TelemetryAreaChartView chart;
        ActuatorVH(View v) {
            super(v);
            tvName=v.findViewById(R.id.tvActName); statusPill=v.findViewById(R.id.actStatusPill); tvStatus=v.findViewById(R.id.tvActStatus);
            btnAuto=v.findViewById(R.id.btnModeAuto); btnSched=v.findViewById(R.id.btnModeScheduled); btnManual=v.findViewById(R.id.btnModeManual);
            waterRing=v.findViewById(R.id.actWaterRing); btnWater=v.findViewById(R.id.btnActWater); ivWaterIcon=v.findViewById(R.id.ivActWaterIcon);
            tvWaterLabel=v.findViewById(R.id.tvActWaterLabel); tvCooldownSub=v.findViewById(R.id.tvActCooldownSub); tvHint=v.findViewById(R.id.tvActWaterHint);
            tvCategoryRange=v.findViewById(R.id.tvActCategoryRange); tvMoisturePct=v.findViewById(R.id.tvActMoisturePct);
            tvMoistureStatus=v.findViewById(R.id.tvActMoistureStatus); tvMin=v.findViewById(R.id.tvActMin); tvAvg=v.findViewById(R.id.tvActAvg);
            tvMax=v.findViewById(R.id.tvActMax); tvActivePoint=v.findViewById(R.id.tvActActivePoint); chart=v.findViewById(R.id.actMoistureChart);
        }
    }
}