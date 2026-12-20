package com.miplant.mobile.service;

import com.miplant.mobile.model.ActivityEvent;
import com.miplant.mobile.network.ApiClient;
import com.miplant.mobile.network.ServiceCallback;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

public final class ActivityService {
    public static class MonthGroup {
        public final String monthKey, label;
        public final List<ActivityEvent> events = new ArrayList<>();
        public MonthGroup(String key, String label) { this.monthKey = key; this.label = label; }
    }
    private ActivityService() {}

    public static void fetchActivityFeed(ServiceCallback<List<ActivityEvent>> cb) {
        ApiClient.runAsync(() -> {
            Map<String, ActivityEvent> collected = new LinkedHashMap<>();
            try {
                List<JSONObject> notifs = extractArray(ApiClient.requestSync("GET", "/notifications", null, null));
                for (int i = 0; i < notifs.size(); i++) {
                    ActivityEvent ev = normalizeEvent(notifs.get(i), i, "");
                    collected.put(ev.id, ev);
                }
            } catch (Exception ignored) {}

            try {
                List<JSONObject> plants = extractArray(ApiClient.requestSync("GET", "/logs/plants", null, null));
                for (JSONObject p : plants) {
                    String uuid = p.optString("plant_uuid", p.optString("uuid", p.optString("id", ""))).trim();
                    if (uuid.isEmpty()) continue;
                    String pName = p.optString("name", p.optString("plant_name", "")).trim();
                    try {
                        String logsRaw = ApiClient.requestSync("GET", "/logs/" + URLEncoder.encode(uuid, "UTF-8") + "/all", null, null);
                        extractPlantLogs(logsRaw, pName, collected);
                    } catch (Exception ignored) {}
                }
            } catch (Exception ignored) {}

            List<ActivityEvent> list = new ArrayList<>(collected.values());
            Collections.sort(list, (a, b) -> Long.compare(parseIsoMs(b.occurredAt), parseIsoMs(a.occurredAt)));
            ApiClient.postMain(() -> cb.onSuccess(list));
        });
    }

    public static List<ActivityEvent> filterEvents(List<ActivityEvent> events, String query,
                                                   Set<String> categories, String timePeriod, String calendarMonthKey) {
        String q = query != null ? query.trim().toLowerCase() : "";
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        long startToday = cal.getTimeInMillis();
        long sevenDays = startToday - 6L * 86400000L;
        String curMonth = toMonthKey(new Date());
        Calendar threeM = Calendar.getInstance(); threeM.add(Calendar.MONTH, -2); threeM.set(Calendar.DAY_OF_MONTH, 1);
        long threeCutoff = threeM.getTimeInMillis();

        List<ActivityEvent> out = new ArrayList<>();
        for (ActivityEvent ev : events) {
            ActivityEvent.Template tpl = ActivityEvent.getTemplate(ev.eventType);
            if (categories != null && !categories.isEmpty() && !categories.contains(tpl.category)) continue;
            long ms = parseIsoMs(ev.occurredAt);
            String mKey = toMonthKey(new Date(ms));
            if ("today".equals(timePeriod) && ms < startToday) continue;
            if ("7d".equals(timePeriod) && ms < sevenDays) continue;
            if ("thisMonth".equals(timePeriod) && !curMonth.equals(mKey)) continue;
            if ("3m".equals(timePeriod) && ms < threeCutoff) continue;
            if ("calendar".equals(timePeriod) && calendarMonthKey != null && !calendarMonthKey.equals(mKey)) continue;
            if (!q.isEmpty()) {
                boolean match = tpl.label.toLowerCase().contains(q) || ev.deviceName.toLowerCase().contains(q)
                        || ev.description.toLowerCase().contains(q) || ev.timestamp.toLowerCase().contains(q);
                if (!match) continue;
            }
            out.add(ev);
        }
        return out;
    }

    public static List<MonthGroup> groupByMonth(List<ActivityEvent> events) {
        Map<String, MonthGroup> groups = new LinkedHashMap<>();
        String curMonth = toMonthKey(new Date());
        SimpleDateFormat fmt = new SimpleDateFormat("MMMM yyyy", Locale.US);
        for (ActivityEvent ev : events) {
            Date d = new Date(parseIsoMs(ev.occurredAt));
            String key = toMonthKey(d);
            MonthGroup g = groups.get(key);
            if (g == null) {
                g = new MonthGroup(key, key.equals(curMonth) ? "This Month" : fmt.format(d));
                groups.put(key, g);
            }
            g.events.add(ev);
        }
        return new ArrayList<>(groups.values());
    }

    public static String toMonthKey(Date d) { return new SimpleDateFormat("yyyy-MM", Locale.US).format(d); }

    private static void extractPlantLogs(String raw, String plantName, Map<String, ActivityEvent> out) {
        try {
            JSONObject root = new JSONObject(raw);
            JSONObject data = root.optJSONObject("data") != null ? root.getJSONObject("data") : root;
            addRows(data.optJSONArray("warningLogs") != null ? data.optJSONArray("warningLogs") : data.optJSONArray("warning_logs"), "warn-", plantName, true, out);
            addRows(data.optJSONArray("scheduledLogs") != null ? data.optJSONArray("scheduledLogs") : data.optJSONArray("scheduled_logs"), "water-", plantName, false, out);
            JSONArray sensors = data.optJSONArray("sensorLogs") != null ? data.optJSONArray("sensorLogs") : data.optJSONArray("sensor_logs");
            if (sensors != null) {
                int start = Math.max(0, sensors.length() - 5);
                for (int i = sensors.length() - 1; i >= start; i--) {
                    JSONObject row = sensors.optJSONObject(i);
                    if (row != null) {
                        ActivityEvent ev = normalizeEvent(row, i, plantName);
                        out.put("sensor-" + plantName + "-" + i + "-" + ev.id, ev);
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private static void addRows(JSONArray arr, String prefix, String plantName, boolean isAlert, Map<String, ActivityEvent> out) {
        if (arr == null) return;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject row = arr.optJSONObject(i);
            if (row != null) {
                if (isAlert) try { row.put("is_alert", true); } catch (Exception ignored) {}
                ActivityEvent ev = normalizeEvent(row, i, plantName);
                out.put(prefix + plantName + "-" + i + "-" + ev.id, ev);
            }
        }
    }

    private static ActivityEvent normalizeEvent(JSONObject raw, int idx, String fallbackPlant) {
        String type = raw.optString("eventType", raw.optString("event_type", raw.optString("type", ""))).trim();
        if (type.isEmpty()) {
            if (raw.optBoolean("is_alert", false) || "warning".equalsIgnoreCase(raw.optString("severity", ""))) type = "moisture_alert";
            else if (raw.has("duration_seconds") || raw.has("trigger_type")) type = "auto_watering";
            else type = "growth_snapshot";
        }
        String iso = raw.optString("occurredAt", raw.optString("occurred_at", raw.optString("timestamp", raw.optString("recorded_at", raw.optString("created_at", "")))));
        if (iso.isEmpty()) iso = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(new Date());
        String dispTs = new SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(new Date(parseIsoMs(iso)));
        String devName = raw.optString("deviceName", raw.optString("device_name", raw.optString("plant_name", fallbackPlant))).trim();
        String desc = raw.optString("description", raw.optString("message", raw.optString("title", ""))).trim();
        if (desc.isEmpty()) {
            desc = raw.has("soil_moisture_pct")
                    ? ("Sensor reading: Soil " + raw.optString("soil_moisture_pct", "--") + "%, Temp " + raw.optString("air_temp_c", "--") + "°C, Humidity " + raw.optString("air_humidity_pct", "--") + "%")
                    : "Device activity recorded.";
        }
        return new ActivityEvent(raw.optString("uuid", raw.optString("id", "activity-" + idx)), type, devName, dispTs, iso, desc);
    }

    private static long parseIsoMs(String iso) {
        if (iso == null || iso.isEmpty()) return System.currentTimeMillis();
        String norm = iso.contains(" ") && !iso.contains("T") ? iso.replace(" ", "T") : iso;
        for (String p : new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd"}) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(p, Locale.US);
                if (p.endsWith("'Z'")) sdf.setTimeZone(TimeZone.getTimeZone("UTC"));
                Date d = sdf.parse(norm);
                if (d != null) return d.getTime();
            } catch (Exception ignored) {}
        }
        return System.currentTimeMillis();
    }

    private static List<JSONObject> extractArray(String raw) {
        List<JSONObject> list = new ArrayList<>();
        try {
            if (raw.trim().startsWith("[")) {
                JSONArray a = new JSONArray(raw);
                for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) list.add(a.getJSONObject(i));
            } else {
                JSONObject obj = new JSONObject(raw);
                for (String k : new String[]{"activities", "notifications", "events", "logs", "plants", "data"}) {
                    JSONArray a = obj.optJSONArray(k);
                    if (a != null) { for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) list.add(a.getJSONObject(i)); return list; }
                }
            }
        } catch (Exception ignored) {}
        return list;
    }
}