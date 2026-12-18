package com.miplant.mobile.model;

import com.miplant.mobile.R;
import java.util.Arrays;
import java.util.List;

public final class ManualGuideData {
    public static class Step { public final String title, detail; public Step(String t, String d) { title=t; detail=d; } }
    public static class Topic {
        public final String id, title, instructions; public final int iconRes, bg, border; public final List<Step> steps;
        public Topic(String id, String t, int ic, int bg, int bd, String ins, List<Step> s) { this.id=id; title=t; iconRes=ic; this.bg=bg; border=bd; instructions=ins; steps=s; }
    }
    public static class Question { public final String id, question, answer; public Question(String id, String q, String a) { this.id=id; question=q; answer=a; } }

    public static final List<Topic> TOPICS = Arrays.asList(
            new Topic("connect-device", "Connect Your MiPlant Device", R.drawable.ic_cpu, 0xFF1D4ED8, 0xFF2563EB,
                    "Follow these 3 easy steps to connect your smart plant pot to the MiPlant app.", Arrays.asList(
                    new Step("Open Add Device", "Tap the + add button at the bottom of your screen to search for nearby pots."),
                    new Step("Connect to Wi-Fi", "Make sure your phone is connected to your Wi-Fi, then turn on your MiPlant device."),
                    new Step("Wait for Registration", "Tap your device when it shows up on screen and wait for it to finish connecting."))),
            new Topic("watering-modes", "Control Watering Modes", R.drawable.ic_droplets, 0xFF059669, 0xFF10B981,
                    "Choose how each connected pot handles irrigation from its Device Configuration screen.", Arrays.asList(
                    new Step("Select Your Device", "Open the Devices tab and tap the MiPlant pot you want to configure."),
                    new Step("Pick a Watering Mode", "Choose Auto Mode, Scheduled Mode, or Manual Mode."),
                    new Step("Save Changes", "Confirm your updated thresholds or schedule so the smart pot syncs immediately."))),
            new Topic("sensors-presets", "Check Sensors & Plant Presets", R.drawable.ic_sliders, 0xFFCC6A00, 0xFFE08119,
                    "Match your pot to the right plant category so MiPlant evaluates moisture, humidity, and temperature accurately.", Arrays.asList(
                    new Step("Review Live Readings", "Check soil moisture, air humidity, ambient temperature, and estimated plant height."),
                    new Step("Assign a Plant Category", "Select Flowering, Succulent/Cacti, Tropical Foliage, or Herbs & Seedlings."),
                    new Step("Monitor Status Badges", "Watch for Below, Normal, or Over Limit indicators."))),
            new Topic("log-data", "View & Save Log Data", R.drawable.ic_file_text, 0xFF4F46E5, 0xFF6366F1,
                    "Inspect watering history, sensor alerts, and system events across all connected devices.", Arrays.asList(
                    new Step("Open the Activity Tab", "Tap Activity on the bottom navigation bar to browse chronological logs."),
                    new Step("Filter Events", "Use the search bar, category filters, or calendar month picker."),
                    new Step("Export Telemetry", "Use Export CSV inside Live Preview to share sensor readings."))),
            new Topic("quick-watering", "Quick Watering & Adjust Display", R.drawable.ic_sun, 0xFF0284C7, 0xFF0EA5E9,
                    "Trigger instant watering safely and customize how cards and filters appear across the app.", Arrays.asList(
                    new Step("Use Quick Watering", "Swipe through the Home actuator carousel and tap WATER on any online pot."),
                    new Step("Customize Filter UI", "Open Profile > Preference Filter UI to switch between Bottom Sheet and Inline Panel."),
                    new Step("Manage Notifications", "Visit Profile > Notifications to pause or toggle alert categories."))),
            new Topic("hardware-care", "Set Up & Care for Your Hardware", R.drawable.ic_sprout, 0xFF0F766E, 0xFF14B8A6,
                    "Keep your smart pot probes, pump line, and ultrasonic sensor clean for reliable readings.", Arrays.asList(
                    new Step("Position Probes Evenly", "Insert the capacitive soil sensor vertically into the root zone."),
                    new Step("Refill Reservoir", "Use clean, filtered water to prevent mineral buildup inside the pump."),
                    new Step("Wipe Sensors Monthly", "Gently clean condensation or dust from the ultrasonic sensor lens.")))
    );

    public static final List<Question> QUESTIONS = Arrays.asList(
            new Question("q1", "What do Below, Normal, and Over Limit mean?", "Below means the reading dropped under your plant preset minimum. Normal is inside the safe target range. Over Limit exceeds the recommended maximum."),
            new Question("q2", "Why can't I tap water when my plant is Over Limit?", "MiPlant blocks watering when soil moisture is Over Limit to protect your plant from root rot and overflow."),
            new Question("q3", "Why is there a 5-minute Cooldown timer after watering?", "Soil needs a few minutes to absorb water evenly around the probe. The 5-minute cooldown prevents double-watering and protects the pump."),
            new Question("q4", "My device shows Offline. How do I reconnect it?", "Check smart pot power and Wi-Fi router, unplug for 10 seconds, or re-pair from the + ADD screen."),
            new Question("q5", "Why can't the app find my device during + add pairing?", "Ensure your MiPlant pot is powered on in pairing mode and connected to the same 2.4 GHz local Wi-Fi network."),
            new Question("q6", "Can I connect more than one MiPlant pot to my account?", "Yes. You can pair multiple MiPlant pots and configure each pot independently.")
    );
    private ManualGuideData() {}
}