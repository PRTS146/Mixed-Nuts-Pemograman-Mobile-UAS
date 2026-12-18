package com.miplant.server.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
public class ChartTableController {
    private final JdbcTemplate jdbc;

    public ChartTableController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/api/chart/{plantUuid}")
    public ResponseEntity<Map<String, Object>> getChart(HttpServletRequest req,
                                                        @PathVariable String plantUuid,
                                                        @RequestParam(required = false) String date,
                                                        @RequestParam(defaultValue = "00:00:00") String startTime,
                                                        @RequestParam(defaultValue = "23:59:59") String endTime) {
        String userUuid = (String) req.getAttribute("userUuid");
        List<Map<String, Object>> owned = jdbc.queryForList(
                "SELECT uuid FROM plants WHERE uuid = ? AND user_uuid = ? LIMIT 1", plantUuid, userUuid);
        if (owned.isEmpty()) return err(404, "Plant not found");

        String targetDate = (date != null && !date.isBlank()) ? date : LocalDate.now().toString();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT soil_moisture_pct, air_humidity_pct, air_temp_c, plant_height_cm, recorded_at " +
                        "FROM sensor_readings WHERE plant_uuid = ? AND recorded_at BETWEEN ? AND ? ORDER BY recorded_at ASC",
                plantUuid, targetDate + " " + startTime, targetDate + " " + endTime);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("date", targetDate);
        data.put("points", rows);
        return ok(data);
    }

    @GetMapping("/api/table/{plantUuid}/latest")
    public ResponseEntity<Map<String, Object>> getLatest(@PathVariable String plantUuid) {
        List<Map<String, Object>> plants = jdbc.queryForList(
                "SELECT * FROM plants WHERE uuid = ? LIMIT 1", plantUuid);
        if (plants.isEmpty()) return err(404, "Plant not found");

        List<Map<String, Object>> latest = jdbc.queryForList(
                "SELECT * FROM sensor_readings WHERE plant_uuid = ? ORDER BY recorded_at DESC LIMIT 1", plantUuid);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("plant", plants.get(0));
        data.put("latest", latest.isEmpty() ? null : latest.get(0));
        return ok(data);
    }

    @GetMapping("/api/table/{plantUuid}")
    public ResponseEntity<Map<String, Object>> getTable(@PathVariable String plantUuid,
                                                        @RequestParam(required = false) String date,
                                                        @RequestParam(defaultValue = "00:00:00") String startTime,
                                                        @RequestParam(defaultValue = "23:59:59") String endTime) {
        String targetDate = (date != null && !date.isBlank()) ? date : LocalDate.now().toString();
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT * FROM sensor_readings WHERE plant_uuid = ? AND recorded_at BETWEEN ? AND ? ORDER BY recorded_at DESC",
                plantUuid, targetDate + " " + startTime, targetDate + " " + endTime);
        return ok(rows);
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
