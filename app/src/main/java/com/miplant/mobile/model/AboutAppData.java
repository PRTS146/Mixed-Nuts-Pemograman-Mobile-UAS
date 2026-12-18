package com.miplant.mobile.model;

import com.miplant.mobile.R;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

public final class AboutAppData {
    public static final String RELEASE_CHANNEL = "Development Preview";
    public static final String IOT_STACK = "Native Android · Java · IoT Smart Pot";
    public static final String OVERVIEW = "MiPlant connects your smart plant pots over local Wi-Fi to monitor soil moisture, ambient humidity, temperature, and plant growth in real time. Automate watering schedules or trigger manual irrigation safely with built-in moisture thresholds and cooldown protection.";
    public static final String DEVELOPER_NAME = "Mixed Nuts";
    public static final String DEVELOPER_ROLE = "IoT & Mobile Application Development";
    public static final String SUPPORT_EMAIL = "mixednutsstudio@gmail.com";
    public static String getCopyright() { return "© " + Calendar.getInstance().get(Calendar.YEAR) + " Mixed Nuts. All rights reserved."; }

    public static class Feature {
        public final String title, desc; public final int iconRes, bg, border;
        public Feature(String t, String d, int i, int bg, int bd) { title=t; desc=d; iconRes=i; this.bg=bg; border=bd; }
    }
    public static class Member {
        public final String handle, url;
        public Member(String h, String u) { handle=h; url=u; }
    }

    public static final List<Feature> FEATURES = Arrays.asList(
            new Feature("Real-Time Soil & Sensor Telemetry", "Track soil moisture, air humidity, temperature, and plant height with interactive Day, Week, Month, and Year charts.", R.drawable.ic_sprout, 0xFF92400E, 0xFFB45309),
            new Feature("Automated & Safe Manual Watering", "Switch between Auto, Scheduled, and Manual modes with category moisture thresholds and a 5-minute watering cooldown.", R.drawable.ic_droplets, 0xFF059669, 0xFF047857),
            new Feature("Location-Aware Weather Insights", "Live local weather conditions, humidity, wind, and rain probability cached for instant offline viewing.", R.drawable.ic_sun, 0xFF0284C7, 0xFF0369A1),
            new Feature("Local Wi-Fi Device Provisioning", "Automatically detect broadcasting smart pots on your Wi-Fi network and bind them directly to your account.", R.drawable.ic_wifi, 0xFF2563EB, 0xFF1D4ED8)
    );

    public static final List<Member> TEAM = Arrays.asList(
            new Member("Mr-kelvinLim553", "https://github.com/Mr-kelvinLim553"),
            new Member("nosky312-cmyk", "https://github.com/nosky312-cmyk"),
            new Member("PRTS146", "https://github.com/PRTS146"),
            new Member("Asnoride", "https://github.com/Asnoride"),
            new Member("SquishedPancake", "https://github.com/SquishedPancake")
    );
    private AboutAppData() {}
}