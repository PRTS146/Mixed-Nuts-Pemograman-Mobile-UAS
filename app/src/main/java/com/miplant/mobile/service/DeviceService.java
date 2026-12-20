package com.miplant.mobile.service;

import com.miplant.mobile.model.DiscoveredDevice;
import com.miplant.mobile.model.IoTDevice;
import com.miplant.mobile.model.PlantCategory;
import com.miplant.mobile.model.UserProfile;
import com.miplant.mobile.network.ApiClient;
import com.miplant.mobile.network.PlantListResponse;
import com.miplant.mobile.network.RestApi;
import com.miplant.mobile.network.RetrofitClient;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.util.InputSanitizer;
import com.miplant.mobile.util.SessionManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import retrofit2.Response;

public class DeviceService {
    public static final long DEFAULT_WATERING_DURATION_MS = 4000L;
    public static final int DEFAULT_COOLDOWN_SEC = 5 * 60;
    private static final String SIM_PREFIX = "sim-device-";

    private static DeviceService instance;
    private final List<IoTDevice> cachedDevices = new ArrayList<>();
    private final List<IoTDevice> simulatedDevices = new ArrayList<>();
    private final List<DiscoveredDevice> injectedDummies = new ArrayList<>();
    private int dummySeq = 1;
    private final Map<String, WateringLock> wateringLocks = new HashMap<>();

    public static class WateringLock {
        public long wateringEndsAt, cooldownEndsAt;
        public WateringLock(long w, long c) { this.wateringEndsAt = w; this.cooldownEndsAt = c; }
    }

    public static class WateringState {
        public final String status;
        public final int remainingCooldownSec;
        public WateringState(String status, int remSec) { this.status = status; this.remainingCooldownSec = remSec; }
    }

    public static class TelemetryResult {
        public final Map<String, Map<String, List<Integer>>> series;
        public final String[] dayLabels;
        public TelemetryResult(Map<String, Map<String, List<Integer>>> series, String[] dayLabels) {
            this.series = series; this.dayLabels = dayLabels;
        }
    }

    public static synchronized DeviceService getInstance() {
        if (instance == null) instance = new DeviceService();
        return instance;
    }

    public static boolean isSimulatedId(String id) {
        return id != null && (id.startsWith(SIM_PREFIX) || id.startsWith("test-dummy-"));
    }

    public static String formatCooldownTimer(int sec) {
        int s = Math.max(0, sec);
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
    }

    public synchronized void hydrateWateringLocks() {
        try {
            String raw = SessionManager.getInstance().getWateringLocksJson();
            if (raw == null || raw.isEmpty()) return;
            JSONObject obj = new JSONObject(raw);
            long now = System.currentTimeMillis();
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String id = keys.next();
                JSONObject e = obj.optJSONObject(id);
                if (e != null && e.optLong("cooldownEndsAt", 0) > now) {
                    wateringLocks.put(id, new WateringLock(e.optLong("wateringEndsAt", 0), e.optLong("cooldownEndsAt", 0)));
                }
            }
        } catch (Exception ignored) {}
    }

    private synchronized void persistWateringLocks() {
        try {
            long now = System.currentTimeMillis();
            JSONObject obj = new JSONObject();
            Iterator<Map.Entry<String, WateringLock>> it = wateringLocks.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, WateringLock> e = it.next();
                if (e.getValue().cooldownEndsAt <= now) it.remove();
                else {
                    JSONObject item = new JSONObject();
                    item.put("wateringEndsAt", e.getValue().wateringEndsAt);
                    item.put("cooldownEndsAt", e.getValue().cooldownEndsAt);
                    obj.put(e.getKey(), item);
                }
            }
            SessionManager.getInstance().saveWateringLocksJson(obj.length() == 0 ? null : obj.toString());
        } catch (Exception ignored) {}
    }

    public synchronized WateringState getWateringState(String deviceId) {
        WateringLock lock = wateringLocks.get(deviceId);
        if (lock == null) return new WateringState("idle", 0);
        long now = System.currentTimeMillis();
        if (now < lock.wateringEndsAt) return new WateringState("watering", (int) Math.ceil((lock.cooldownEndsAt - lock.wateringEndsAt) / 1000.0));
        if (now < lock.cooldownEndsAt) return new WateringState("cooldown", (int) Math.ceil((lock.cooldownEndsAt - now) / 1000.0));
        wateringLocks.remove(deviceId);
        persistWateringLocks();
        return new WateringState("idle", 0);
    }

    public synchronized int getSimulatedDeviceCount() { return simulatedDevices.size(); }

    public synchronized DiscoveredDevice injectTestDiscoveredDevice() {
        String seqStr = String.format(Locale.US, "%02d", dummySeq);
        String code = "TST" + seqStr;
        String ip = "192.168.99." + (100 + dummySeq);
        dummySeq = dummySeq >= 99 ? 1 : dummySeq + 1;
        DiscoveredDevice d = new DiscoveredDevice("test-dummy-" + code.toLowerCase(), ip, "strong", "HOME_2.4G", code, "Test Smart Pot · " + code, "DE:AD:BE:EF:00:" + seqStr);
        injectedDummies.add(0, d);
        return d;
    }

    public synchronized void clearSimulatedDevices() {
        Set<String> removed = new HashSet<>();
        for (IoTDevice d : simulatedDevices) removed.add(d.id);
        simulatedDevices.clear(); injectedDummies.clear();
        cachedDevices.removeIf(d -> removed.contains(d.id) || isSimulatedId(d.id));
        for (String id : removed) wateringLocks.remove(id);
        persistWateringLocks();
    }

    public void fetchDevices(ServiceCallback<List<IoTDevice>> cb) {
        ApiClient.runAsync(() -> {
            try {
                Response<PlantListResponse> response = RetrofitClient.getApiService().getPlants(null).execute();
                if (!response.isSuccessful()) {
                    throw new java.io.IOException("GET /logs/plants failed with HTTP " + response.code());
                }
                PlantListResponse payload = response.body();
                if (payload == null || !payload.success || payload.data == null) {
                    throw new java.io.IOException("GET /logs/plants returned an invalid response.");
                }
                List<JSONObject> items = new ArrayList<>();
                for (PlantListResponse.PlantRecord record : payload.data) {
                    if (record == null) continue;
                    JSONObject item = new JSONObject();
                    item.put("plant_uuid", record.plantUuid);
                    item.put("plant_name", record.plantName);
                    item.put("device_uuid", record.deviceUuid);
                    item.put("device_code", record.deviceCode);
                    item.put("api_key", record.apiKey);
                    item.put("device_name", record.deviceName);
                    item.put("description", record.description);
                    items.add(item);
                }
                List<IoTDevice> result = new ArrayList<>();
                for (int i = 0; i < items.size(); i++) {
                    JSONObject item = items.get(i);
                    String code = firstStr(item, "device_code", "code", "device_name");
                    String plantUuid = firstStr(item, "plant_uuid", "uuid", "id");
                    JSONObject merged = new JSONObject(item.toString());

                    // 1. Live telemetry from GET /api/iot/device-data?device_code=...
                    if (code != null && !code.isEmpty()) {
                        try {
                            JSONObject liveObj = new JSONObject(RestApi.getDeviceData(code, item.optString("api_key", null)));
                            JSONObject data = liveObj.optJSONObject("data") != null ? liveObj.getJSONObject("data") : liveObj;
                            JSONObject reading = data.optJSONObject("latestReading") != null ? data.getJSONObject("latestReading")
                                    : (data.optJSONObject("latest_reading") != null ? data.getJSONObject("latest_reading") : data);
                            copyNonNull(reading, merged);
                        } catch (Exception ignored) {}
                    }

                    // 2. Fallback latest snapshot from GET /api/table/:plantUuid/latest
                    if (plantUuid != null && !merged.has("soil_moisture_pct")) {
                        try {
                            JSONObject snap = new JSONObject(RestApi.getPlantLatestSnapshot(plantUuid));
                            JSONObject data = snap.optJSONObject("data") != null ? snap.getJSONObject("data") : snap;
                            JSONObject latest = data.optJSONObject("latest") != null ? data.getJSONObject("latest") : data;
                            copyNonNull(latest, merged);
                        } catch (Exception ignored) {}
                    }

                    result.add(parseDevice(merged, i));
                }

                synchronized (DeviceService.this) {
                    cachedDevices.clear(); cachedDevices.addAll(result);
                    for (IoTDevice sim : simulatedDevices) {
                        boolean exists = false;
                        for (IoTDevice d : cachedDevices) if (d.id.equals(sim.id)) exists = true;
                        if (!exists) cachedDevices.add(sim);
                    }
                    List<IoTDevice> copy = new ArrayList<>(cachedDevices);
                    ApiClient.postMain(() -> cb.onSuccess(copy));
                }
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Unable to fetch IoT devices."));
            }
        });
    }

    public void fetchDeviceById(String deviceId, ServiceCallback<IoTDevice> cb) {
        synchronized (this) {
            for (IoTDevice d : cachedDevices) if (d.id.equals(deviceId)) { cb.onSuccess(d); return; }
        }
        fetchDevices(new ServiceCallback<List<IoTDevice>>() {
            @Override public void onSuccess(List<IoTDevice> data) {
                for (IoTDevice d : data) if (d.id.equals(deviceId)) { cb.onSuccess(d); return; }
                cb.onError("Device not found.");
            }
            @Override public void onError(String msg) { cb.onError(msg); }
        });
    }

    /**
     * Fetches real time-series readings from GET /api/chart/:plantUuid (falling back to GET /api/logs/:plantUuid/all).
     */
    public void fetchDeviceTelemetry(IoTDevice device, String date, ServiceCallback<TelemetryResult> cb) {
        if (device == null || isSimulatedId(device.id)) {
            cb.onSuccess(new TelemetryResult(device != null ? device.telemetrySeries : new HashMap<>(), null));
            return;
        }
        ApiClient.runAsync(() -> {
            List<JSONObject> rows = new ArrayList<>();
            try { rows = extractReadingRows(RestApi.getPlantChart(device.id, date, null, null)); } catch (Exception ignored) {}
            if (rows.isEmpty()) {
                try { rows = extractReadingRows(RestApi.getPlantAllLogs(device.id)); } catch (Exception ignored) {}
            }
            if (rows.isEmpty()) {
                ApiClient.postMain(() -> cb.onSuccess(new TelemetryResult(device.telemetrySeries, null)));
                return;
            }

            List<Integer> soils = pickInts(rows, 0, 100, "soil_moisture_pct", "soilMoisturePercent", "soil_moisture", "moisture");
            List<Integer> hums = pickInts(rows, 0, 100, "air_humidity_pct", "airHumidityPercent", "air_humidity", "humidity");
            List<Integer> temps = pickInts(rows, 0, 60, "air_temp_c", "temperature_c", "temperatureC", "temperature", "temp_c", "temp");
            List<Integer> heights = pickInts(rows, 0, 500, "plant_height_cm", "plantHeightCm", "distance_cm", "plant_height", "height_cm", "height");

            Map<String, Map<String, List<Integer>>> series = IoTDevice.buildInitialSeries(
                    device.soilMoisturePercent, device.airHumidityPercent, device.temperatureC, device.plantHeightCm);
            applyRecent(series, IoTDevice.METRIC_SOIL, soils);
            applyRecent(series, IoTDevice.METRIC_HUMIDITY, hums);
            applyRecent(series, IoTDevice.METRIC_TEMP, temps);
            applyRecent(series, IoTDevice.METRIC_HEIGHT, heights);

            if (!soils.isEmpty()) device.soilMoisturePercent = soils.get(soils.size() - 1);
            if (!hums.isEmpty()) device.airHumidityPercent = hums.get(hums.size() - 1);
            if (!temps.isEmpty()) device.temperatureC = temps.get(temps.size() - 1);
            if (!heights.isEmpty()) device.plantHeightCm = heights.get(heights.size() - 1);
            device.telemetrySeries = series;
            device.moistureHistory = new ArrayList<>(device.getSeries(IoTDevice.METRIC_SOIL, IoTDevice.RANGE_DAY));

            List<String> dayLblList = new ArrayList<>();
            int start = Math.max(0, rows.size() - 7);
            for (int i = start; i < rows.size(); i++) {
                String lbl = rows.get(i).optString("label", rows.get(i).optString("time", rows.get(i).optString("recorded_at", ""))).trim();
                int colon = lbl.indexOf(':');
                if (colon >= 2 && colon + 3 <= lbl.length()) lbl = lbl.substring(colon - 2, colon + 3);
                if (!lbl.isEmpty()) dayLblList.add(lbl);
            }
            String[] dayLabels = dayLblList.isEmpty() ? null : dayLblList.toArray(new String[0]);
            ApiClient.postMain(() -> cb.onSuccess(new TelemetryResult(series, dayLabels)));
        });
    }

    public void fetchWifiInfo(ServiceCallback<JSONObject> cb) {
        ApiClient.runAsync(() -> {
            try {
                JSONObject res = new JSONObject(RestApi.getWifiInfo());
                JSONObject data = res.optJSONObject("data") != null ? res.getJSONObject("data") : res;
                ApiClient.postMain(() -> cb.onSuccess(data));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Unable to read Wi-Fi info."));
            }
        });
    }

    public void updateDeviceMode(IoTDevice device, String mode, ServiceCallback<IoTDevice> cb) {
        if (!device.isOnline) { cb.onError("Device is offline and cannot change mode."); return; }
        if (isSimulatedId(device.id)) { device.mode = mode; cb.onSuccess(device); return; }
        ApiClient.runAsync(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("plant_uuid", device.id); body.put("device_code", device.code);
                body.put("mode", mode); body.put("watering_mode", mode);
                RestApi.updateWateringSettings(body);
                device.mode = mode;
                ApiClient.postMain(() -> cb.onSuccess(device));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to update mode."));
            }
        });
    }

    public void updateDeviceConfig(IoTDevice device, String name, String code, String description,
                                   String categoryId, String mode, int autoTrigger,
                                   List<Integer> scheduleDays, String wateringTime, ServiceCallback<IoTDevice> cb) {
        String cleanName = name != null ? name.trim() : "";
        if (cleanName.isEmpty()) { cb.onError("Device Name is required."); return; }
        String normCode = InputSanitizer.sanitizeDeviceCodeInput(code);
        if (!InputSanitizer.DEVICE_CODE_PATTERN.matcher(normCode).matches()) { cb.onError("Device Code must be 2–5 uppercase letters or digits."); return; }
        PlantCategory cat = PlantCategory.byId(categoryId);
        int clamped = Math.max(cat.minMoisture, Math.min(cat.maxMoisture, autoTrigger));
        String cleanDesc = InputSanitizer.sanitizeDeviceDescriptionInput(description).trim();

        if (isSimulatedId(device.id)) {
            applyConfig(device, cleanName, normCode, cleanDesc, cat, mode, clamped, scheduleDays, wateringTime);
            cb.onSuccess(device); return;
        }
        ApiClient.runAsync(() -> {
            try {
                JSONObject body = new JSONObject();
                body.put("plant_uuid", device.id); body.put("plant_name", cleanName); body.put("device_name", cleanName);
                body.put("device_code", normCode); body.put("description", cleanDesc);
                body.put("category_id", cat.id); body.put("category_name", cat.name);
                body.put("target_min_moisture", cat.minMoisture); body.put("target_max_moisture", cat.maxMoisture);
                body.put("mode", mode); body.put("watering_mode", mode);
                body.put("auto_trigger_moisture", clamped); body.put("threshold", clamped);
                body.put("schedule_days", new JSONArray(scheduleDays)); body.put("watering_time", wateringTime);
                RestApi.updateWateringSettings(body);
                applyConfig(device, cleanName, normCode, cleanDesc, cat, mode, clamped, scheduleDays, wateringTime);
                ApiClient.postMain(() -> cb.onSuccess(device));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to save configuration."));
            }
        });
    }

    private void applyConfig(IoTDevice d, String name, String code, String desc, PlantCategory cat, String mode, int trig, List<Integer> days, String time) {
        d.name = name; d.code = code; d.description = desc; d.categoryId = cat.id; d.categoryName = cat.name;
        d.targetMinMoisture = cat.minMoisture; d.targetMaxMoisture = cat.maxMoisture;
        d.mode = mode; d.autoTriggerMoisture = trig; d.scheduleDays = new ArrayList<>(days); d.wateringTime = time;
    }

    public void deleteDevice(String deviceId, ServiceCallback<Boolean> cb) {
        if (isSimulatedId(deviceId)) {
            synchronized (this) {
                simulatedDevices.removeIf(d -> d.id.equals(deviceId));
                cachedDevices.removeIf(d -> d.id.equals(deviceId));
                wateringLocks.remove(deviceId); persistWateringLocks();
            }
            cb.onSuccess(true); return;
        }
        ApiClient.runAsync(() -> {
            try {
                RestApi.deletePlant(deviceId);
                synchronized (DeviceService.this) { cachedDevices.removeIf(d -> d.id.equals(deviceId)); wateringLocks.remove(deviceId); persistWateringLocks(); }
                ApiClient.postMain(() -> cb.onSuccess(true));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to delete device."));
            }
        });
    }

    public void triggerManualWatering(IoTDevice device, ServiceCallback<Boolean> cb) {
        if (!device.isOnline) { cb.onError("Device is offline · watering unavailable."); return; }
        WateringState st = getWateringState(device.id);
        if (!"idle".equals(st.status)) {
            cb.onError("cooldown".equals(st.status) ? "Cooldown active: " + formatCooldownTimer(st.remainingCooldownSec) : "Watering in progress.");
            return;
        }
        if (device.soilMoisturePercent >= device.targetMaxMoisture) {
            cb.onError(device.getDisplayTitle() + " is at " + device.soilMoisturePercent + "% (" + device.categoryName + ": " + device.targetMinMoisture + "–" + device.targetMaxMoisture + "%). Watering is paused.");
            return;
        }
        if (isSimulatedId(device.id)) {
            long now = System.currentTimeMillis(), wEnd = now + DEFAULT_WATERING_DURATION_MS, cEnd = wEnd + DEFAULT_COOLDOWN_SEC * 1000L;
            device.soilMoisturePercent = Math.min(device.targetMaxMoisture, device.soilMoisturePercent + 8);
            synchronized (this) { wateringLocks.put(device.id, new WateringLock(wEnd, cEnd)); persistWateringLocks(); }
            cb.onSuccess(true); return;
        }
        ApiClient.runAsync(() -> {
            try {
                RestApi.triggerManualWatering(device.id, device.code, 4);
                long now = System.currentTimeMillis(), wEnd = now + DEFAULT_WATERING_DURATION_MS, cEnd = wEnd + DEFAULT_COOLDOWN_SEC * 1000L;
                synchronized (DeviceService.this) { wateringLocks.put(device.id, new WateringLock(wEnd, cEnd)); persistWateringLocks(); }
                ApiClient.postMain(() -> cb.onSuccess(true));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to trigger manual watering."));
            }
        });
    }

    public void scanLocalNetwork(ServiceCallback<List<DiscoveredDevice>> cb) {
        ApiClient.runAsync(() -> {
            List<DiscoveredDevice> found = new ArrayList<>();
            synchronized (DeviceService.this) { found.addAll(injectedDummies); }
            try {
                List<JSONObject> list = extractJsonList(RestApi.scanWifiDevices());
                for (int i = 0; i < list.size(); i++) {
                    JSONObject item = list.get(i);
                    if (item.optBoolean("is_paired", item.optBoolean("isPaired", false))) continue;
                    String ip = firstStr(item, "ip_address", "ipAddress", "ip");
                    if (ip == null || ip.isEmpty()) continue;
                    int rssi = item.optInt("rssi", -65);
                    String sig = rssi >= -60 ? "strong" : (rssi >= -75 ? "good" : "fair");
                    found.add(new DiscoveredDevice(firstStr(item, "id", "uuid", "device_code", "ip_address"), ip, sig,
                            firstStr(item, "networkName", "wifi_ssid", "ssid"), firstStr(item, "device_code", "deviceCode", "code"),
                            firstStr(item, "device_name", "deviceName", "name"), firstStr(item, "mac_address", "macAddress")));
                }
            } catch (Exception ignored) {}
            ApiClient.postMain(() -> cb.onSuccess(found));
        });
    }

    public void bindDiscoveredDevice(DiscoveredDevice c, ServiceCallback<IoTDevice> cb) {
        ApiClient.runAsync(() -> {
            try {
                String code = (c.deviceCode != null && !c.deviceCode.isEmpty()) ? c.deviceCode : String.format(Locale.US, "MP%02d", cachedDevices.size() + 1);
                String name = (c.deviceName != null && !c.deviceName.isEmpty()) ? c.deviceName : ("MiPlant Smart Pot · " + code);
                if (isSimulatedId(c.id)) {
                    Thread.sleep(450);
                    IoTDevice sim = new IoTDevice();
                    sim.id = SIM_PREFIX + code.toLowerCase(); sim.code = code; sim.name = name;
                    sim.description = "Dummy simulated node paired via Add Device flow.";
                    sim.ipAddress = c.ipAddress; sim.soilMoisturePercent = 52;
                    sim.telemetrySeries = IoTDevice.buildInitialSeries(52, 66, 28, 24);
                    sim.moistureHistory = new ArrayList<>(sim.getSeries(IoTDevice.METRIC_SOIL, IoTDevice.RANGE_DAY));
                    synchronized (DeviceService.this) {
                        simulatedDevices.add(sim); cachedDevices.add(sim);
                        injectedDummies.removeIf(d -> d.id.equals(c.id));
                    }
                    ApiClient.postMain(() -> cb.onSuccess(sim)); return;
                }
                UserProfile u = SessionManager.getInstance().getUserProfile();
                JSONObject body = new JSONObject();
                if (!u.id.isEmpty()) body.put("user_uuid", u.id);
                body.put("device_code", code); body.put("device_name", name); body.put("plant_name", name);
                body.put("ip_address", c.ipAddress);
                if (c.macAddress != null) body.put("mac_address", c.macAddress);
                String raw = RestApi.pairWifiDevice(body);
                JSONObject res = raw.isEmpty() ? body : new JSONObject(raw);
                IoTDevice bound = parseDevice(res.optJSONObject("data") != null ? res.getJSONObject("data") : res, cachedDevices.size());
                synchronized (DeviceService.this) { cachedDevices.add(bound); }
                ApiClient.postMain(() -> cb.onSuccess(bound));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Could not pair device."));
            }
        });
    }

    private static void copyNonNull(JSONObject src, JSONObject dst) {
        if (src == null) return;
        Iterator<String> keys = src.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            try { if (!src.isNull(k)) dst.put(k, src.get(k)); } catch (Exception ignored) {}
        }
    }

    private IoTDevice parseDevice(JSONObject raw, int idx) {
        IoTDevice d = new IoTDevice();
        PlantCategory cat = PlantCategory.resolve(firstStr(raw, "categoryId", "category_id", "plantCategory", "category"));
        String id = firstStr(raw, "plant_uuid", "plantUuid", "uuid", "id");
        d.id = id != null ? id : ("actuator-" + (idx + 1));
        String code = firstStr(raw, "code", "device_code", "deviceCode", "device_name");
        d.code = code != null ? code.toUpperCase() : String.format(Locale.US, "MP%02d", idx + 1);
        String name = firstStr(raw, "name", "plant_name", "plantName", "device_name");
        d.name = name != null ? name : ("MiPlant Smart Pot · " + d.code);
        String desc = firstStr(raw, "description", "notes");
        if (desc != null) d.description = desc;
        d.ipAddress = firstStr(raw, "ipAddress", "ip_address");
        Object on = raw.has("isOnline") ? raw.opt("isOnline") : (raw.has("is_online") ? raw.opt("is_online") : raw.opt("device_status"));
        if (on instanceof Boolean) d.isOnline = (Boolean) on;
        else if (on instanceof Number) d.isOnline = ((Number) on).intValue() == 1;
        else if (on instanceof String) d.isOnline = "online".equalsIgnoreCase((String) on) || "true".equalsIgnoreCase((String) on);
        String rm = firstStr(raw, "mode", "watering_mode", "wateringMode");
        d.mode = "scheduled".equalsIgnoreCase(rm) ? IoTDevice.MODE_SCHEDULED : ("manual".equalsIgnoreCase(rm) ? IoTDevice.MODE_MANUAL : IoTDevice.MODE_AUTO);
        d.categoryId = cat.id; d.categoryName = cat.name;
        d.targetMinMoisture = optInt(raw, cat.minMoisture, "targetMinMoisture", "target_min_moisture");
        d.targetMaxMoisture = optInt(raw, cat.maxMoisture, "targetMaxMoisture", "target_max_moisture");
        d.soilMoisturePercent = optInt(raw, 50, "soilMoisturePercent", "soil_moisture_pct", "soil_moisture", "moisture");
        d.airHumidityPercent = optInt(raw, 65, "airHumidityPercent", "air_humidity_pct", "air_humidity", "humidity");
        d.temperatureC = optInt(raw, 27, "temperatureC", "air_temp_c", "temperature_c", "temperature", "temp_c", "temp");
        d.plantHeightCm = optInt(raw, 25, "plantHeightCm", "plant_height_cm", "distance_cm", "plant_height", "height_cm");
        d.autoTriggerMoisture = optInt(raw, (cat.minMoisture + cat.maxMoisture) / 2, "autoTriggerMoisture", "auto_trigger_moisture", "threshold");
        d.telemetrySeries = IoTDevice.buildInitialSeries(d.soilMoisturePercent, d.airHumidityPercent, d.temperatureC, d.plantHeightCm);
        d.moistureHistory = new ArrayList<>(d.getSeries(IoTDevice.METRIC_SOIL, IoTDevice.RANGE_DAY));
        return d;
    }

    private static List<JSONObject> extractReadingRows(String raw) {
        List<JSONObject> out = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return out;
        try {
            if (raw.trim().startsWith("[")) {
                JSONArray a = new JSONArray(raw);
                for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.getJSONObject(i));
                return out;
            }
            JSONObject obj = new JSONObject(raw);
            JSONObject inner = obj.optJSONObject("data") != null ? obj.getJSONObject("data") : obj;
            for (String k : new String[]{"sensorLogs", "sensor_logs", "sensor_readings", "readings", "logs", "points", "items"}) {
                JSONArray a = inner.optJSONArray(k);
                if (a != null) {
                    for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.getJSONObject(i));
                    if (!out.isEmpty()) return out;
                }
            }
            if (obj.optJSONArray("data") != null) {
                JSONArray a = obj.getJSONArray("data");
                for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.getJSONObject(i));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static List<Integer> pickInts(List<JSONObject> rows, int min, int max, String... keys) {
        List<Integer> vals = new ArrayList<>();
        for (JSONObject r : rows) {
            for (String k : keys) {
                if (r.has(k) && !r.isNull(k)) {
                    double v = r.optDouble(k, Double.NaN);
                    if (!Double.isNaN(v)) { vals.add(Math.max(min, Math.min(max, (int) Math.round(v)))); break; }
                }
            }
        }
        return vals;
    }

    private static void applyRecent(Map<String, Map<String, List<Integer>>> series, String metric, List<Integer> vals) {
        if (vals.isEmpty()) return;
        Map<String, List<Integer>> m = series.get(metric);
        if (m == null) return;
        m.put(IoTDevice.RANGE_DAY, sliceTail(vals, 7));
        m.put(IoTDevice.RANGE_WEEK, sliceTail(vals, 7));
        m.put(IoTDevice.RANGE_MONTH, sliceTail(vals, 4));
        m.put(IoTDevice.RANGE_YEAR, sliceTail(vals, 7));
    }

    private static List<Integer> sliceTail(List<Integer> list, int n) {
        return new ArrayList<>(list.subList(Math.max(0, list.size() - n), list.size()));
    }

    private static List<JSONObject> extractJsonList(String raw) {
        List<JSONObject> out = new ArrayList<>();
        if (raw == null || raw.trim().isEmpty()) return out;
        try {
            if (raw.trim().startsWith("[")) {
                JSONArray a = new JSONArray(raw);
                for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.getJSONObject(i));
            } else {
                JSONObject o = new JSONObject(raw);
                JSONArray a = o.optJSONArray("data");
                if (a == null) a = o.optJSONArray("devices");
                if (a == null) a = o.optJSONArray("plants");
                if (a == null && o.optJSONObject("data") != null) a = o.getJSONObject("data").optJSONArray("plants");
                if (a != null) for (int i = 0; i < a.length(); i++) if (a.optJSONObject(i) != null) out.add(a.getJSONObject(i));
            }
        } catch (Exception ignored) {}
        return out;
    }

    private static String firstStr(JSONObject o, String... keys) {
        for (String k : keys) if (o.has(k) && !o.isNull(k)) { String v = o.optString(k, "").trim(); if (!v.isEmpty() && !"null".equalsIgnoreCase(v)) return v; }
        return null;
    }

    private static int optInt(JSONObject o, int def, String... keys) {
        for (String k : keys) if (o.has(k) && !o.isNull(k)) { double d = o.optDouble(k, Double.NaN); if (!Double.isNaN(d)) return (int) Math.round(d); }
        return def;
    }
}