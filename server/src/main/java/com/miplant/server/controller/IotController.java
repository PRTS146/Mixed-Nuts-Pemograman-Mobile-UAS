package com.miplant.server.controller;
import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.dao.DataAccessException;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.net.InetAddress;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/iot")
public class IotController {
    private final JdbcTemplate jdbc;
    private final Map<String, Map<String, Object>> broadcastDevices = new ConcurrentHashMap<>();
    private final Map<String, Integer> pendingWateringSeconds = new ConcurrentHashMap<>();
    private final Map<String, Object> wateringConfig = new ConcurrentHashMap<>(Map.of(
            "mode", "auto",
            "threshold", 40,
            "duration_seconds", 4
    ));

    public IotController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/device-data")
    public ResponseEntity<Map<String, Object>> getDevicePlantData(HttpServletRequest req,
                                                                  @RequestParam(required = false) String api_key,
                                                                  @RequestParam(required = false) String device_code) {
        String key = extractApiKey(req, null, api_key, device_code);
        Map<String, Object> device = findDeviceByApiKey(key);
        if (device == null) return err(401, "Invalid or missing x-api-key");

        String deviceUuid = String.valueOf(device.get("uuid"));
        List<Map<String, Object>> plants = jdbc.queryForList(
                "SELECT uuid, plant_name FROM plants WHERE device_uuid = ? LIMIT 1", deviceUuid);
        Map<String, Object> latestReading = Map.of();
        if (!plants.isEmpty()) {
            String plantUuid = String.valueOf(plants.get(0).get("uuid"));
            List<Map<String, Object>> reads = jdbc.queryForList(
                    "SELECT * FROM sensor_readings WHERE plant_uuid = ? ORDER BY recorded_at DESC LIMIT 1", plantUuid);
            if (!reads.isEmpty()) latestReading = reads.get(0);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("device", device);
        data.put("plant", plants.isEmpty() ? null : plants.get(0));
        data.put("latestReading", latestReading);
        Integer pending = pendingWateringSeconds.remove(key);
        data.put("pendingWateringSeconds", pending != null ? pending : 0);
        return ok(HttpStatus.OK, data);
    }

    @PostMapping("/readings")
    public ResponseEntity<Map<String, Object>> ingestReading(HttpServletRequest req,
                                                             @RequestBody Map<String, Object> body) {
        String key = extractApiKey(req, body, null, null);
        Map<String, Object> device = findDeviceByApiKey(key);
        if (device == null) return err(401, "Invalid or missing x-api-key");

        String deviceUuid = String.valueOf(device.get("uuid"));
        List<Map<String, Object>> plants = jdbc.queryForList(
                "SELECT uuid FROM plants WHERE device_uuid = ? LIMIT 1", deviceUuid);
        if (plants.isEmpty()) return err(404, "No plant linked to device.");

        String plantUuid = String.valueOf(plants.get(0).get("uuid"));
        double soil = num(body, "soil_moisture_pct", num(body, "moisture", 0));
        double hum = num(body, "air_humidity_pct", num(body, "humidity", 0));
        double temp = num(body, "air_temp_c", num(body, "temperature", 0));
        double height = num(body, "plant_height_cm", num(body, "height_cm", 0));

        jdbc.update("INSERT INTO sensor_readings (uuid, plant_uuid, soil_moisture_pct, air_humidity_pct, air_temp_c, plant_height_cm) VALUES (?, ?, ?, ?, ?, ?)",
                UUID.randomUUID().toString(), plantUuid, soil, hum, temp, height);

        return ok(HttpStatus.OK, Map.of("recorded", true, "plant_uuid", plantUuid));
    }

    @PostMapping("/watering")
    public ResponseEntity<Map<String, Object>> ingestWatering(HttpServletRequest req,
                                                              @RequestBody Map<String, Object> body) {
        String key = extractApiKey(req, body, null, null);
        Map<String, Object> device = findDeviceByApiKey(key);
        if (device == null) return err(401, "Invalid or missing x-api-key");

        int duration = (int) num(body, "duration_seconds", 4);
        String plantUuid = str(body, "plant_uuid");
        jdbc.update("INSERT INTO watering_events (uuid, plant_uuid, duration_seconds, trigger_type) VALUES (?, ?, ?, ?)",
                UUID.randomUUID().toString(), plantUuid.isEmpty() ? null : plantUuid, duration, "threshold");
        return ok(HttpStatus.OK, Map.of("recorded", true, "duration_seconds", duration));
    }

    @PostMapping("/water")
    public ResponseEntity<Map<String, Object>> triggerManualWatering(HttpServletRequest req,
                                                                     @RequestBody Map<String, Object> body) {
        String userUuid = (String) req.getAttribute("userUuid");
        if (userUuid == null) return err(401, "Authentication required");

        String plantUuid = str(body, "plant_uuid");
        if (plantUuid.isEmpty()) return err(400, "plant_uuid is required");

        List<Map<String, Object>> userPlants = jdbc.queryForList(
                "SELECT uuid FROM plants WHERE uuid = ? AND user_uuid = ?", plantUuid, userUuid);
        if (userPlants.isEmpty()) {
            return err(403, "Forbidden: Plant does not belong to user");
        }

        int duration = (int) num(body, "duration_seconds", 4);
        String deviceCode = str(body, "device_code");
        if (!deviceCode.isEmpty()) pendingWateringSeconds.put(deviceCode, duration);

        jdbc.update("INSERT INTO watering_events (uuid, plant_uuid, duration_seconds, trigger_type) VALUES (?, ?, ?, ?)",
                UUID.randomUUID().toString(), plantUuid, duration, "manual");
        return ok(HttpStatus.OK, Map.of("queued", true, "plant_uuid", plantUuid, "duration_seconds", duration));
    }

    @GetMapping("/watering/status")
    public ResponseEntity<Map<String, Object>> getWateringStatus() {
        return ok(HttpStatus.OK, wateringConfig);
    }

    @PostMapping("/watering/evaluate")
    public ResponseEntity<Map<String, Object>> evaluateWatering(@RequestBody Map<String, Object> body) {
        double moisture = num(body, "moisture", num(body, "soil_moisture_pct", 50));
        double threshold = ((Number) wateringConfig.getOrDefault("threshold", 40)).doubleValue();
        return ok(HttpStatus.OK, Map.of("moisture", moisture, "threshold", threshold, "shouldWater", moisture < threshold));
    }

    @PostMapping("/watering/settings")
    public ResponseEntity<Map<String, Object>> setWateringSettings(HttpServletRequest req,
                                                                   @RequestBody Map<String, Object> body) {
        String userUuid = (String) req.getAttribute("userUuid");
        if (userUuid == null) return err(401, "Authentication required");
        wateringConfig.putAll(body);

        String plantUuid = str(body, "plant_uuid");
        String plantName = str(body, "plant_name");
        if (!plantUuid.isEmpty() && !plantName.isEmpty()) {
            jdbc.update("UPDATE plants SET plant_name = ? WHERE uuid = ? AND user_uuid = ?",
                    plantName, plantUuid, userUuid);
        }
        return ok(HttpStatus.OK, wateringConfig);
    }

    @PostMapping("/wifi-broadcast")
    public ResponseEntity<Map<String, Object>> receiveBroadcast(@RequestBody Map<String, Object> body) {
        String code = str(body, "device_code");
        if (code.isEmpty()) return err(400, "device_code is required");
        Map<String, Object> entry = new LinkedHashMap<>(body);
        entry.put("last_seen", Instant.now().toString());
        broadcastDevices.put(code, entry);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("message", "Device broadcast received");
        res.put("data", entry);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/wifi-scan")
    public ResponseEntity<Map<String, Object>> scanWifiDevices() {
        return ok(HttpStatus.OK, new ArrayList<>(broadcastDevices.values()));
    }

    @PostMapping("/wifi-pair")
    public ResponseEntity<Map<String, Object>> pairWifiDevice(HttpServletRequest req,
                                                              @RequestBody Map<String, Object> body) {
        String authUserUuid = (String) req.getAttribute("userUuid");
        if (authUserUuid == null) return err(401, "Authentication required");
        if (Boolean.TRUE.equals(body.get("simulate_fail"))) {
            return err(503, "Failed to connect to Arduino (Handshake Timeout) or database connection lost.");
        }
        String reqUserUuid = str(body, "user_uuid");
        if (!reqUserUuid.isEmpty() && !reqUserUuid.equals(authUserUuid)) {
            return err(403, "User mismatch on device pairing request.");
        }
        String deviceCode = str(body, "device_code");
        if (deviceCode.isEmpty()) return err(400, "device_code is required");

        String deviceUuid = UUID.randomUUID().toString();
        String plantUuid = UUID.randomUUID().toString();
        String deviceName = str(body, "device_name").isEmpty() ? ("MiPlant Smart Pot " + deviceCode) : str(body, "device_name");
        String plantName = str(body, "plant_name").isEmpty() ? deviceName : str(body, "plant_name");

        String apiKey = generateApiKey();
        String description = str(body, "description");
        boolean hasApiKeyCol = true;
        try {
            jdbc.update("INSERT INTO devices (uuid, user_uuid, name, device_name, description, api_key) VALUES (?, ?, ?, ?, ?, ?)",
                    deviceUuid, authUserUuid, deviceCode, deviceName, description.isEmpty() ? null : description, apiKey);
        } catch (DataAccessException ex) {
            hasApiKeyCol = false;
            jdbc.update("INSERT INTO devices (uuid, device_code, device_name, ip_address, mac_address) VALUES (?, ?, ?, ?, ?)",
                    deviceUuid, deviceCode, deviceName, str(body, "ip_address"), str(body, "mac_address"));
        }
        jdbc.update("INSERT INTO plants (uuid, user_uuid, device_uuid, plant_name) VALUES (?, ?, ?, ?)",
                plantUuid, authUserUuid, deviceUuid, plantName);

        Map<String, Object> paired = new LinkedHashMap<>();
        paired.put("device_uuid", deviceUuid);
        paired.put("plant_uuid", plantUuid);
        paired.put("device_code", deviceCode);
        if (hasApiKeyCol) paired.put("api_key", apiKey);
        paired.put("device_name", deviceName);
        paired.put("plant_name", plantName);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("message", "Device paired and connected to database!");
        res.put("data", paired);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/wifi-info")
    public ResponseEntity<Map<String, Object>> getWifiInfo() {
        String ip = "127.0.0.1";
        try { ip = InetAddress.getLocalHost().getHostAddress(); } catch (Exception ignored) {}
        return ok(HttpStatus.OK, Map.of("host_ip", ip, "server", "java-spring-boot"));
    }

    private static final SecureRandom API_KEY_RNG = new SecureRandom();

    private static String generateApiKey() {
        byte[] bytes = new byte[24]; // 24 bytes -> 32 Base64URL chars
        API_KEY_RNG.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private Map<String, Object> findDeviceByApiKey(String key) {
        if (key == null || key.isBlank()) return null;
        try {
            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT * FROM devices WHERE api_key = ? LIMIT 1", key);
            return rows.isEmpty() ? null : rows.get(0);
        } catch (DataAccessException ex) {
            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT * FROM devices WHERE device_code = ? LIMIT 1", key);
            return rows.isEmpty() ? null : rows.get(0);
        }
    }

    private static String extractApiKey(HttpServletRequest req, Map<String, Object> body, String qApi, String qCode) {
        String h = req.getHeader("x-api-key");
        if (h != null && !h.isBlank()) return h.trim();
        if (body != null) {
            String ba = str(body, "api_key");
            if (!ba.isEmpty()) return ba;
            String bc = str(body, "device_code");
            if (!bc.isEmpty()) return bc;
        }
        if (qApi != null && !qApi.isBlank()) return qApi.trim();
        if (qCode != null && !qCode.isBlank()) return qCode.trim();
        return null;
    }

    private static String str(Map<String, Object> m, String k) {
        Object v = m.get(k);
        return v == null ? "" : String.valueOf(v).trim();
    }

    private static double num(Map<String, Object> m, String k, double fallback) {
        Object v = m.get(k);
        if (v instanceof Number n) return n.doubleValue();
        try { return v == null ? fallback : Double.parseDouble(String.valueOf(v)); } catch (Exception e) { return fallback; }
    }

    private static ResponseEntity<Map<String, Object>> ok(HttpStatus status, Object data) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("data", data);
        return ResponseEntity.status(status).body(res);
    }

    private static ResponseEntity<Map<String, Object>> err(int status, String msg) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", false);
        res.put("message", msg);
        return ResponseEntity.status(status).body(res);
    }
}
