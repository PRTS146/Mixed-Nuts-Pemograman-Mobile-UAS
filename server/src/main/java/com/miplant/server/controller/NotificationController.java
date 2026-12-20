package com.miplant.server.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

@RestController
public class NotificationController {
    private final JdbcTemplate jdbc;

    public NotificationController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping({"/api/notifications", "/api/notifications/", "/api/activity", "/api/activity/", "/api/activity-logs"})
    public ResponseEntity<Map<String, Object>> getActivities(
            HttpServletRequest req,
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) String deviceCode,
            @RequestParam(required = false) String timePeriod,
            @RequestParam(required = false) String calendarDate,
            @RequestParam(required = false) String search) {
        String userUuid = (String) req.getAttribute("userUuid");
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT w.uuid AS id, 'watering' AS eventType, p.plant_name AS deviceName, " +
                        "w.duration_seconds, w.created_at AS timestamp " +
                        "FROM watering_events w JOIN plants p ON w.plant_uuid = p.uuid " +
                        "WHERE p.user_uuid = ? ORDER BY w.created_at DESC LIMIT 100",
                userUuid);

        String q = search != null ? search.trim().toLowerCase() : "";
        List<Map<String, Object>> filtered = new ArrayList<>();
        for (Map<String, Object> r : rows) {
            if (eventType != null && !eventType.isBlank() && !"all".equalsIgnoreCase(eventType)
                    && !eventType.equalsIgnoreCase(String.valueOf(r.get("eventType")))) continue;
            if (!q.isEmpty() && !String.valueOf(r.getOrDefault("deviceName", "")).toLowerCase().contains(q)) continue;
            filtered.add(r);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("data", filtered);
        return ResponseEntity.ok(res);
    }
}
