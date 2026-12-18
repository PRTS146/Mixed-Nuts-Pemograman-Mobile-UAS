package com.miplant.mobile.model;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WeatherForecast {
    public String source = "empty", locationSource = "fallback", locationLabel = "", fetchedAt = "";
    public CurrentSnapshot current = new CurrentSnapshot();
    public List<HourlyPoint> today = new ArrayList<>();
    public List<HourlyPoint> tomorrow = new ArrayList<>();

    public static class CurrentSnapshot {
        public String dateLabel = formatDate(new Date());
        public int tempC = 0, humidityPct = 0, rainChancePct = 0;
        public String condition = "partly";
        public double windSpeedMs = 0.0;
    }

    public static class HourlyPoint {
        public String id, isoTime, timeLabel, condition;
        public int hour24, tempC;
        public HourlyPoint(String id, String isoTime, int hour24, String timeLabel, int tempC, String condition) {
            this.id = id; this.isoTime = isoTime; this.hour24 = hour24;
            this.timeLabel = timeLabel; this.tempC = tempC; this.condition = condition;
        }
    }

    public static String formatDate(Date date) { return new SimpleDateFormat("dd MMMM yyyy", Locale.US).format(date); }
    public static String formatHourLabel(int h24) {
        int norm = ((h24 % 24) + 24) % 24;
        int h12 = norm % 12 == 0 ? 12 : norm % 12;
        return String.format(Locale.US, "%02d %s", h12, norm >= 12 ? "pm" : "am");
    }
    public static String mapWmoCode(int code) {
        if (code == 0) return "clear";
        if (code == 1 || code == 2) return "partly";
        if (code == 3 || code == 45 || code == 48) return "cloud";
        if ((code >= 51 && code <= 57) || code == 80) return "drizzle";
        if ((code >= 61 && code <= 67) || (code >= 71 && code <= 77) || code == 81 || code == 82 || code == 85 || code == 86) return "rain";
        if (code >= 95 && code <= 99) return "storm";
        return "cloud";
    }
    public static String conditionLabel(String key) {
        if ("clear".equals(key)) return "Sunny";
        if ("cloud".equals(key)) return "Cloudy";
        if ("drizzle".equals(key)) return "Light Drizzle";
        if ("rain".equals(key)) return "Rainy";
        if ("storm".equals(key)) return "Thunderstorm";
        return "Partly Cloudy";
    }
}