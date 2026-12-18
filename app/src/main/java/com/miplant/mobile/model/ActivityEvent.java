package com.miplant.mobile.model;

import com.miplant.mobile.R;

public class ActivityEvent {
    public String id, eventType, deviceName, timestamp, occurredAt, description;
    public ActivityEvent(String id, String eventType, String deviceName, String timestamp, String occurredAt, String description) {
        this.id = id; this.eventType = eventType; this.deviceName = deviceName;
        this.timestamp = timestamp; this.occurredAt = occurredAt; this.description = description;
    }

    public static class Template {
        public final String label, category;
        public final int badgeBgColor, badgeBorderColor, iconRes;
        public Template(String label, String category, int bg, int border, int iconRes) {
            this.label = label; this.category = category;
            this.badgeBgColor = bg; this.badgeBorderColor = border; this.iconRes = iconRes;
        }
    }

    public static Template getTemplate(String type) {
        if (type == null) type = "auto_watering";
        switch (type) {
            case "manual_watering": case "watering":
                return new Template("Manual Watering", "watering", 0xFF2563EB, 0xFF1D4ED8, R.drawable.ic_droplets);
            case "growth_snapshot":
                return new Template("Growth Snapshot", "growth", 0xFF059669, 0xFF047857, R.drawable.ic_sprout);
            case "temp_alert":
                return new Template("Temperature Alert", "sensor", 0xFFEA580C, 0xFFC2410C, R.drawable.ic_thermometer);
            case "moisture_alert": case "alert": case "sensor":
                return new Template("Low Soil Moisture", "sensor", 0xFFD97706, 0xFFB45309, R.drawable.ic_alert);
            case "light_calibration":
                return new Template("Sunlight Calibration", "growth", 0xFFCA8A04, 0xFFA16207, R.drawable.ic_sun);
            case "device_error":
                return new Template("Device Connection Lost", "system", 0xFFE11D48, 0xFFBE123C, R.drawable.ic_wifi_off);
            default:
                return new Template("Automatic Watering", "watering", 0xFF0284C7, 0xFF0369A1, R.drawable.ic_droplets);
        }
    }
}