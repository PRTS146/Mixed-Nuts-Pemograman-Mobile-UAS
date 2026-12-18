package com.miplant.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${app.weatherapi-key:}")
    private String weatherApiKey;
    @Value("${app.locationiq-key:}")
    private String locationIqKey;
    @Value("${app.greenhouse-lat:1.1301}")
    private String defaultLat;
    @Value("${app.greenhouse-lng:104.0529}")
    private String defaultLng;

    @GetMapping({"", "/"})
    public ResponseEntity<Map<String, Object>> getWeather(@RequestParam(required = false) String lat,
                                                          @RequestParam(required = false) String lng) {
        String targetLat = (lat != null && !lat.isBlank()) ? lat : defaultLat;
        String targetLng = (lng != null && !lng.isBlank()) ? lng : defaultLng;

        try {
            if (!weatherApiKey.isBlank()) {
                String url = "https://api.weatherapi.com/v1/current.json?key=" + enc(weatherApiKey)
                        + "&q=" + enc(targetLat + "," + targetLng);
                HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() == 200) {
                    JsonNode root = mapper.readTree(r.body());
                    Map<String, Object> data = new LinkedHashMap<>();
                    data.put("city", root.path("location").path("name").asText("Batam"));
                    data.put("tempC", root.path("current").path("temp_c").asDouble(28));
                    data.put("humidityPct", root.path("current").path("humidity").asInt(70));
                    data.put("windSpeedMs", Math.round((root.path("current").path("wind_kph").asDouble(7.2) / 3.6) * 10.0) / 10.0);
                    data.put("condition", root.path("current").path("condition").path("text").asText("Partly cloudy"));
                    return ok(data);
                }
            }
        } catch (Exception ignored) {}

        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("city", "Batam");
        fallback.put("tempC", 28);
        fallback.put("humidityPct", 70);
        fallback.put("windSpeedMs", 2.0);
        fallback.put("rainChancePct", 20);
        fallback.put("condition", "partly");
        return ok(fallback);
    }

    @GetMapping("/location/reverse")
    public ResponseEntity<Map<String, Object>> reverseGeocode(@RequestParam(required = false) String lat,
                                                              @RequestParam(required = false) String lng) {
        String targetLat = (lat != null && !lat.isBlank()) ? lat : defaultLat;
        String targetLng = (lng != null && !lng.isBlank()) ? lng : defaultLng;
        try {
            if (!locationIqKey.isBlank()) {
                String url = "https://us1.locationiq.com/v1/reverse?key=" + enc(locationIqKey)
                        + "&lat=" + enc(targetLat) + "&lon=" + enc(targetLng) + "&format=json";
                HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() == 200) {
                    JsonNode addr = mapper.readTree(r.body()).path("address");
                    String city = addr.path("city").asText(addr.path("town").asText(addr.path("county").asText("Batam")));
                    return ok(Map.of("city", city, "isFallback", false));
                }
            }
        } catch (Exception ignored) {}
        return ok(Map.of("city", "Batam (Offline Default)", "isFallback", true));
    }

    @GetMapping("/location/search")
    public ResponseEntity<Map<String, Object>> searchPlaces(@RequestParam(required = false) String q) {
        if (q == null || q.isBlank()) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("success", false);
            err.put("message", "Query parameter q is required");
            return ResponseEntity.badRequest().body(err);
        }
        try {
            if (!locationIqKey.isBlank()) {
                String url = "https://us1.locationiq.com/v1/search?key=" + enc(locationIqKey)
                        + "&q=" + enc(q) + "&format=json&limit=5";
                HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(url)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                if (r.statusCode() == 200) {
                    return ok(mapper.readTree(r.body()));
                }
            }
        } catch (Exception ignored) {}
        return ok(List.of());
    }

    private static String enc(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }

    private static ResponseEntity<Map<String, Object>> ok(Object data) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("data", data);
        return ResponseEntity.ok(res);
    }
}
