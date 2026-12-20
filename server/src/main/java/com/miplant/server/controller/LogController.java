package com.miplant.server.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
public class LogController {
    private final JdbcTemplate jdbc;

    public LogController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping({"/api/logs/plants", "/api/devices"})
    public ResponseEntity<Map<String, Object>> listPlants(HttpServletRequest req) {
        String userUuid = (String) req.getAttribute("userUuid");
        List<Map<String, Object>> rows;
        try {
            rows = jdbc.queryForList(
                    "SELECT p.uuid AS plant_uuid, p.name AS plant_name, d.uuid AS device_uuid, d.name AS device_code, d.api_key, d.device_name, d.description " +
                            "FROM plants p LEFT JOIN devices d ON p.device_uuid = d.uuid WHERE p.user_uuid = ?",
                    userUuid);
        } catch (org.springframework.dao.DataAccessException ex) {
            rows = jdbc.queryForList(
                    "SELECT p.uuid AS plant_uuid, p.name AS plant_name, d.uuid AS device_uuid, d.name AS device_code, d.device_name, d.description " +
                            "FROM plants p LEFT JOIN devices d ON p.device_uuid = d.uuid WHERE p.user_uuid = ?",
                    userUuid);
        }
        return ok(rows);
    }

    @DeleteMapping({"/api/logs/plants/{plantUuid}", "/api/logs/{plantUuid}", "/api/devices/{plantUuid}"})
    public ResponseEntity<Map<String, Object>> deletePlant(HttpServletRequest req, @PathVariable String plantUuid) {
        String userUuid = (String) req.getAttribute("userUuid");
        int deleted = jdbc.update("DELETE FROM plants WHERE uuid = ? AND user_uuid = ?", plantUuid, userUuid);
        if (deleted == 0) return err(404, "Plant not found");
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("message", "Device and plant deleted successfully");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/api/logs/{plantUuid}/calendar")
    public ResponseEntity<Map<String, Object>> getCalendar(HttpServletRequest req,
                                                           @PathVariable String plantUuid,
                                                           @RequestParam(required = false) Integer year,
                                                           @RequestParam(required = false) Integer month) {
        String userUuid = (String) req.getAttribute("userUuid");
        if (findOwnedPlant(plantUuid, userUuid) == null) return err(404, "Plant not found");

        LocalDate now = LocalDate.now();
        int y = year != null ? year : now.getYear();
        int m = month != null ? month : now.getMonthValue();
        List<Map<String, Object>> summary = jdbc.queryForList(
                "SELECT DATE(recorded_at) AS log_date, COUNT(*) AS reading_count " +
                        "FROM sensor_readings WHERE plant_uuid = ? AND YEAR(recorded_at) = ? AND MONTH(recorded_at) = ? " +
                        "GROUP BY DATE(recorded_at) ORDER BY log_date ASC",
                plantUuid, y, m);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("year", y);
        res.put("month", m);
        res.put("data", summary);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/api/logs/{plantUuid}/day")
    public ResponseEntity<Map<String, Object>> getDayDetail(HttpServletRequest req,
                                                            @PathVariable String plantUuid,
                                                            @RequestParam(required = false) String date,
                                                            @RequestParam(defaultValue = "00:00:00") String startTime,
                                                            @RequestParam(defaultValue = "23:59:59") String endTime) {
        String userUuid = (String) req.getAttribute("userUuid");
        Map<String, Object> plant = findOwnedPlant(plantUuid, userUuid);
        if (plant == null) return err(404, "Plant not found");

        String targetDate = (date != null && !date.isBlank()) ? date : LocalDate.now().toString();
        List<Map<String, Object>> readings = jdbc.queryForList(
                "SELECT * FROM sensor_readings WHERE plant_uuid = ? AND recorded_at BETWEEN ? AND ? ORDER BY recorded_at ASC",
                plantUuid, targetDate + " " + startTime, targetDate + " " + endTime);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("plant", plant);
        data.put("date", targetDate);
        data.put("readings", readings);
        return ok(data);
    }

    @GetMapping("/api/logs/{plantUuid}/all")
    public ResponseEntity<Map<String, Object>> getAllHistory(HttpServletRequest req, @PathVariable String plantUuid) {
        String userUuid = (String) req.getAttribute("userUuid");
        Map<String, Object> plant = findOwnedPlant(plantUuid, userUuid);
        if (plant == null) return err(404, "Plant not found");

        List<Map<String, Object>> readings = jdbc.queryForList(
                "SELECT * FROM sensor_readings WHERE plant_uuid = ? ORDER BY recorded_at ASC", plantUuid);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("plant", plant);
        data.put("readings", readings);
        return ok(data);
    }

    @GetMapping("/api/memos")
    public ResponseEntity<Map<String, Object>> getMemos() {
        return ok(jdbc.queryForList("SELECT *, description AS content FROM memos ORDER BY created_at DESC"));
    }

    @PostMapping("/api/memos")
    public ResponseEntity<Map<String, Object>> saveMemo(@RequestBody Map<String, Object> body) {
        String id = body.get("uuid") != null ? String.valueOf(body.get("uuid")) : UUID.randomUUID().toString();
        String title = String.valueOf(body.getOrDefault("title", "Memo"));
        String content = String.valueOf(body.getOrDefault("description", body.getOrDefault("content", "")));
        jdbc.update("INSERT INTO memos (uuid, title, description) VALUES (?, ?, ?) ON DUPLICATE KEY UPDATE title = VALUES(title), description = VALUES(description)",
                id, title, content);
        return getMemos();
    }

    @DeleteMapping("/api/memos/{memoId}")
    public ResponseEntity<Map<String, Object>> deleteMemo(@PathVariable String memoId) {
        jdbc.update("DELETE FROM memos WHERE uuid = ?", memoId);
        return getMemos();
    }

    @DeleteMapping("/api/memos")
    public ResponseEntity<Map<String, Object>> deleteMemosBatch(@RequestBody Map<String, Object> body) {
        Object raw = body.get("ids");
        if (raw instanceof List<?> ids) {
            for (Object id : ids) jdbc.update("DELETE FROM memos WHERE uuid = ?", String.valueOf(id));
        }
        return getMemos();
    }

    private Map<String, Object> findOwnedPlant(String plantUuid, String userUuid) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM plants WHERE uuid = ? AND user_uuid = ? LIMIT 1", plantUuid, userUuid);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private static ResponseEntity<Map<String, Object>> ok(Object data) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("data", data);
        return ResponseEntity.ok(res);
    }

    private static ResponseEntity<Map<String, Object>> err(int code, String msg) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", false);
        res.put("message", msg);
        return ResponseEntity.status(code).body(res);
    }
}
