package com.miplant.mobile.service;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import androidx.core.content.ContextCompat;
import com.google.gson.Gson;
import com.miplant.mobile.model.WeatherForecast;
import com.miplant.mobile.network.ApiClient;
import com.miplant.mobile.network.RestApi;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.util.SessionManager;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class WeatherService {
    private static final double DEFAULT_LAT = 1.1301;
    private static final double DEFAULT_LNG = 104.0529;
    private static final Gson gson = new Gson();
    private WeatherService() {}

    public static WeatherForecast getCached() {
        String raw = SessionManager.getInstance().getWeatherCacheJson();
        if (raw == null) return null;
        try { return gson.fromJson(raw, WeatherForecast.class); } catch (Exception e) { return null; }
    }

    public static void loadCurrentWeather(Context context, ServiceCallback<WeatherForecast> cb) {
        ApiClient.runAsync(() -> {
            double lat = DEFAULT_LAT, lng = DEFAULT_LNG;
            String locSource = "fallback", locLabel = "";

            try {
                boolean fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
                boolean coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
                if (fine || coarse) {
                    LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
                    if (lm != null) {
                        Location best = null;
                        for (String p : lm.getProviders(true)) {
                            Location l = lm.getLastKnownLocation(p);
                            if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                        }
                        if (best != null) { lat = best.getLatitude(); lng = best.getLongitude(); locSource = "gps"; }
                    }
                }
            } catch (Exception ignored) {}

            if ("fallback".equals(locSource)) {
                try {
                    JSONObject obj = new JSONObject(ApiClient.getUrlSync("https://get.geojs.io/v1/ip/geo.json", 4));
                    double pLat = obj.optDouble("latitude", Double.NaN), pLng = obj.optDouble("longitude", Double.NaN);
                    if (!Double.isNaN(pLat) && !Double.isNaN(pLng)) {
                        lat = pLat; lng = pLng;
                        locLabel = obj.optString("city", obj.optString("region", "")).trim();
                    }
                } catch (Exception ignored) {}
            }

            if (locLabel.isEmpty()) {
                try {
                    String bdcUrl = String.format(Locale.US, "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.4f&longitude=%.4f&localityLanguage=id", lat, lng);
                    JSONObject bdc = new JSONObject(ApiClient.getUrlSync(bdcUrl, 4));
                    String city = bdc.optString("city", bdc.optString("locality", bdc.optString("principalSubdivision", ""))).trim();
                    locLabel = city.replaceAll("^(?:Kota|Kabupaten|Kecamatan)\\s+", "").trim();
                } catch (Exception ignored) {}
            }
            if (locLabel.isEmpty()) {
                try {
                    JSONObject rev = new JSONObject(RestApi.reverseGeocode(lat, lng));
                    JSONObject d = rev.optJSONObject("data") != null ? rev.getJSONObject("data") : rev;
                    locLabel = d.optString("city", "").trim();
                } catch (Exception ignored) {}
            }
            if (locLabel.isEmpty()) locLabel = "Batam";

            // 1. Primary: Open-Meteo
            WeatherForecast f = fetchOpenMeteo(lat, lng, locSource, locLabel);
            // 2. Secondary: VPS REST /api/weather?lat=&lng=
            if (f == null || !"live".equals(f.source)) {
                f = fetchBackendWeather(lat, lng, locSource, locLabel);
            }

            if (f != null && "live".equals(f.source)) {
                SessionManager.getInstance().saveWeatherCacheJson(gson.toJson(f));
                WeatherForecast finalF = f;
                ApiClient.postMain(() -> cb.onSuccess(finalF));
                return;
            }
            WeatherForecast cached = getCached();
            if (cached != null) ApiClient.postMain(() -> cb.onSuccess(cached));
            else {
                WeatherForecast empty = new WeatherForecast();
                empty.locationLabel = locLabel;
                ApiClient.postMain(() -> cb.onSuccess(empty));
            }
        });
    }

    private static WeatherForecast fetchBackendWeather(double lat, double lng, String locSource, String locLabel) {
        try {
            JSONObject root = new JSONObject(RestApi.getWeather(lat, lng));
            JSONObject d = root.optJSONObject("data") != null ? root.getJSONObject("data") : root;
            WeatherForecast f = new WeatherForecast();
            f.source = "live"; f.locationSource = locSource;
            f.locationLabel = d.optString("city", d.optString("locationLabel", locLabel));
            f.fetchedAt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(new Date());
            JSONObject cur = d.optJSONObject("current") != null ? d.getJSONObject("current") : d;
            f.current.dateLabel = WeatherForecast.formatDate(new Date());
            f.current.tempC = (int) Math.round(cur.optDouble("tempC", cur.optDouble("temperature", cur.optDouble("temp", 28))));
            f.current.humidityPct = (int) Math.round(cur.optDouble("humidityPct", cur.optDouble("humidity", 70)));
            f.current.windSpeedMs = Math.round(cur.optDouble("windSpeedMs", cur.optDouble("windSpeed", 2.0)) * 10.0) / 10.0;
            f.current.rainChancePct = (int) Math.round(cur.optDouble("rainChancePct", cur.optDouble("rainChance", 20)));
            f.current.condition = cur.optString("condition", "partly");
            return f;
        } catch (Exception e) { return null; }
    }

    private static WeatherForecast fetchOpenMeteo(double lat, double lng, String locSource, String locLabel) {
        try {
            String url = String.format(Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&hourly=temperature_2m,precipitation_probability,weather_code&wind_speed_unit=ms&timezone=auto&forecast_days=2",
                    lat, lng);
            JSONObject root = new JSONObject(ApiClient.getUrlSync(url, 6));
            JSONObject cur = root.optJSONObject("current"), hourly = root.optJSONObject("hourly");
            if (hourly == null) return null;
            JSONArray times = hourly.optJSONArray("time"), temps = hourly.optJSONArray("temperature_2m");
            JSONArray rains = hourly.optJSONArray("precipitation_probability"), codes = hourly.optJSONArray("weather_code");
            if (times == null || temps == null) return null;

            WeatherForecast f = new WeatherForecast();
            f.source = "live"; f.locationSource = locSource; f.locationLabel = locLabel;
            f.fetchedAt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(new Date());
            String todayPrefix = (cur != null && cur.optString("time", "").contains("T"))
                    ? cur.optString("time").split("T")[0]
                    : new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            int currentHour = 12, currentRain = 0;
            if (cur != null && cur.optString("time", "").contains("T")) {
                try { currentHour = Integer.parseInt(cur.optString("time").split("T")[1].substring(0, 2)); } catch (Exception ignored) {}
            }
            int count = Math.min(times.length(), temps.length());
            for (int i = 0; i < count; i++) {
                String iso = times.optString(i, "");
                int h24 = i % 24;
                if (iso.contains("T")) try { h24 = Integer.parseInt(iso.split("T")[1].substring(0, 2)); } catch (Exception ignored) {}
                WeatherForecast.HourlyPoint pt = new WeatherForecast.HourlyPoint("wx-" + iso, iso, h24,
                        WeatherForecast.formatHourLabel(h24), (int) Math.round(temps.optDouble(i, 0)),
                        WeatherForecast.mapWmoCode(codes != null ? codes.optInt(i, 3) : 3));
                if (iso.startsWith(todayPrefix)) {
                    f.today.add(pt);
                    if (h24 == currentHour && rains != null) currentRain = rains.optInt(i, 0);
                } else if (f.tomorrow.size() < 24) f.tomorrow.add(pt);
            }
            f.current.dateLabel = WeatherForecast.formatDate(new Date());
            if (cur != null) {
                f.current.tempC = (int) Math.round(cur.optDouble("temperature_2m", 0));
                f.current.condition = WeatherForecast.mapWmoCode(cur.optInt("weather_code", 2));
                f.current.windSpeedMs = Math.round(cur.optDouble("wind_speed_10m", 0) * 10.0) / 10.0;
                f.current.humidityPct = (int) Math.round(cur.optDouble("relative_humidity_2m", 0));
                f.current.rainChancePct = Math.max(0, Math.min(100, currentRain));
            }
            return f;
        } catch (Exception e) { return null; }
    }
}