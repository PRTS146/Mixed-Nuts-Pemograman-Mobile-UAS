package com.miplant.mobile.network;

import android.util.Log;
import com.google.gson.JsonObject;
import com.miplant.mobile.BuildConfig;
import com.miplant.mobile.util.SessionManager;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.URLEncoder;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import okhttp3.ResponseBody;
import org.json.JSONObject;
import retrofit2.Call;
import retrofit2.Response;

/**
 * REST API client mirroring server routes.
 * Core auth, plant list, delete, and manual watering routes execute via Retrofit + Gson.
 */
public final class RestApi {
    private static final String SERVER_ROOT = BuildConfig.API_BASE_URL.replaceAll("/api/?$", "");

    private RestApi() {}

    private static String bearerHeader() {
        String token = ApiClient.getAuthToken();
        if ((token == null || token.isEmpty()) && SessionManager.getInstance() != null) {
            token = SessionManager.getInstance().getAuthToken();
        }
        return (token != null && !token.isEmpty()) ? "Bearer " + token : null;
    }

    private static String executeRetrofit(String method, String path, Call<JsonObject> call) throws IOException {
        try {
            Response<JsonObject> resp = call.execute();
            if (!resp.isSuccessful()) {
                int code = resp.code();
                String raw = "";
                try (ResponseBody eb = resp.errorBody()) {
                    if (eb != null) raw = eb.string();
                }
                String detail = (code >= 500)
                        ? "Server error, please try again later"
                        : "Request failed";
                try {
                    JSONObject errObj = new JSONObject(raw);
                    if (errObj.has("message") && !errObj.isNull("message")) {
                        detail = errObj.getString("message");
                    } else if (errObj.has("error") && !errObj.isNull("error")) {
                        detail = errObj.getString("error");
                    }
                } catch (Exception ignored) { }
                String msg = "HTTP " + code + ": " + detail;
                Log.e("ApiClient", method + " " + path + " -> " + msg);
                throw new ApiClient.ApiException(code, msg);
            }
            JsonObject body = resp.body();
            return body != null ? body.toString() : "";
        } catch (SocketTimeoutException e) {
            Log.e("ApiClient", "Timeout on " + method + " " + path, e);
            throw new ApiClient.ApiException(408, "Connection timed out. Please check your connection.", e);
        }
    }

    // ==================== HEALTH ====================
    public static String checkHealth() throws IOException {
        return ApiClient.requestSync("GET", SERVER_ROOT + "/health", null, null);
    }

    // ==================== AUTH (/api/auth/*) ====================
    public static String signUp(String email, String password, String displayName, String resetCode) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("display_name", displayName);
        if (resetCode != null) body.put("reset_code", resetCode);
        return executeRetrofit("POST", "/auth/signup", RetrofitClient.getApiService().signUp(body));
    }

    public static String signIn(String email, String password, boolean rememberMe) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("rememberMe", rememberMe);
        return executeRetrofit("POST", "/auth/signin", RetrofitClient.getApiService().signIn(body));
    }

    public static String logout() throws IOException {
        return ApiClient.requestSync("POST", "/auth/logout", new JSONObject(), null);
    }

    public static String getMe() throws IOException {
        return ApiClient.requestSync("GET", "/auth/remember-me", null, null);
    }

    public static String verifyRememberMe(String rememberToken) throws IOException {
        try {
            JSONObject body = new JSONObject();
            body.put("token", rememberToken);
            return ApiClient.requestSync("POST", "/auth/remember-me", body,
                    Collections.singletonMap("Authorization", "Bearer " + rememberToken));
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String googleMobileAuth(String idToken) throws IOException {
        try {
            JSONObject body = new JSONObject();
            body.put("idToken", idToken);
            return ApiClient.requestSync("POST", "/auth/google/mobile", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String forgotPassword(String email, int codeLength) throws IOException {
        try {
            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("codeLength", codeLength);
            body.put("platform", "mobile");
            return ApiClient.requestSync("POST", "/auth/forgot-password", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String verifyResetToken(String email, String token) throws IOException {
        try {
            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("token", token);
            body.put("code", token);
            return ApiClient.requestSync("POST", "/auth/verify-reset-token", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String resetPassword(String email, String token, String newPassword) throws IOException {
        try {
            JSONObject body = new JSONObject();
            body.put("email", email);
            body.put("token", token);
            body.put("code", token);
            body.put("password", newPassword);
            body.put("newPassword", newPassword);
            return ApiClient.requestSync("POST", "/auth/reset-password", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String updateDisplayName(String uuid, String email, String displayName) throws IOException {
        try {
            JSONObject body = new JSONObject();
            if (uuid != null && !uuid.isEmpty()) body.put("uuid", uuid);
            body.put("email", email);
            body.put("display_name", displayName);
            return ApiClient.requestSync("PUT", "/auth/display-name", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String updateAvatar(String uuid, String email, String avatarUrl) throws IOException {
        try {
            JSONObject body = new JSONObject();
            if (uuid != null && !uuid.isEmpty()) body.put("uuid", uuid);
            body.put("email", email);
            body.put("avatar_url", avatarUrl != null ? avatarUrl : JSONObject.NULL);
            return ApiClient.requestSync("PUT", "/auth/avatar", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String updatePassword(String uuid, String email, String newPassword) throws IOException {
        try {
            JSONObject body = new JSONObject();
            if (uuid != null && !uuid.isEmpty()) body.put("uuid", uuid);
            body.put("email", email);
            body.put("password", newPassword);
            return ApiClient.requestSync("PUT", "/auth/password", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    // ==================== IOT (/api/iot/*) ====================
    public static String getDeviceData(String deviceCode) throws IOException {
        return getDeviceData(deviceCode, null);
    }

    public static String getDeviceData(String deviceCode, String apiKey) throws IOException {
        String key = (apiKey != null && !apiKey.trim().isEmpty()) ? apiKey.trim() : deviceCode;
        return ApiClient.requestSync("GET", "/iot/device-data?device_code=" + enc(deviceCode), null,
                Collections.singletonMap("x-api-key", key));
    }

    public static String triggerManualWatering(String plantUuid, String deviceCode, int durationSec) throws IOException {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("plant_uuid", plantUuid);
        if (deviceCode != null) body.put("device_code", deviceCode);
        body.put("duration_seconds", durationSec);
        return executeRetrofit("POST", "/iot/water",
                RetrofitClient.getApiService().triggerWatering(bearerHeader(), body));
    }

    public static String getWateringStatus() throws IOException {
        return ApiClient.requestSync("GET", "/iot/watering/status", null, null);
    }

    public static String evaluateWatering(double moisture) throws IOException {
        try {
            JSONObject body = new JSONObject();
            body.put("moisture", moisture);
            return ApiClient.requestSync("POST", "/iot/watering/evaluate", body, null);
        } catch (IOException e) { throw e; } catch (Exception e) { throw new IOException(e.getMessage(), e); }
    }

    public static String updateWateringSettings(JSONObject settingsBody) throws IOException {
        return ApiClient.requestSync("POST", "/iot/watering/settings", settingsBody, null);
    }

    public static String scanWifiDevices() throws IOException {
        return ApiClient.requestSync("GET", "/iot/wifi-scan", null, null);
    }

    public static String pairWifiDevice(JSONObject pairBody) throws IOException {
        return ApiClient.requestSync("POST", "/iot/wifi-pair", pairBody, null);
    }

    public static String getWifiInfo() throws IOException {
        return ApiClient.requestSync("GET", "/iot/wifi-info", null, null);
    }

    // ==================== LOGS (/api/logs/*) ====================
    public static String listPlants() throws IOException {
        return executeRetrofit("GET", "/logs/plants",
                RetrofitClient.getApiService().getPlants(bearerHeader()));
    }

    public static String deletePlant(String plantUuid) throws IOException {
        return executeRetrofit("DELETE", "/logs/plants/" + plantUuid,
                RetrofitClient.getApiService().deletePlant(bearerHeader(), plantUuid));
    }

    public static String getPlantCalendar(String plantUuid, int year, int month) throws IOException {
        return ApiClient.requestSync("GET", "/logs/" + enc(plantUuid) + "/calendar?year=" + year + "&month=" + month, null, null);
    }

    public static String getPlantDayLogs(String plantUuid, String date, String startTime, String endTime) throws IOException {
        Map<String, String> q = new LinkedHashMap<>();
        if (date != null) q.put("date", date);
        if (startTime != null) q.put("startTime", startTime);
        if (endTime != null) q.put("endTime", endTime);
        return ApiClient.requestSync("GET", "/logs/" + enc(plantUuid) + "/day" + buildQuery(q), null, null);
    }

    public static String getPlantAllLogs(String plantUuid) throws IOException {
        return ApiClient.requestSync("GET", "/logs/" + enc(plantUuid) + "/all", null, null);
    }

    // ==================== CHART & TABLE (/api/chart/*, /api/table/*) ====================
    public static String getPlantChart(String plantUuid, String date, String startTime, String endTime) throws IOException {
        Map<String, String> q = new LinkedHashMap<>();
        if (date != null) q.put("date", date);
        if (startTime != null) q.put("startTime", startTime);
        if (endTime != null) q.put("endTime", endTime);
        return ApiClient.requestSync("GET", "/chart/" + enc(plantUuid) + buildQuery(q), null, null);
    }

    public static String getPlantTable(String plantUuid, String date, String startTime, String endTime) throws IOException {
        Map<String, String> q = new LinkedHashMap<>();
        if (date != null) q.put("date", date);
        if (startTime != null) q.put("startTime", startTime);
        if (endTime != null) q.put("endTime", endTime);
        return ApiClient.requestSync("GET", "/table/" + enc(plantUuid) + buildQuery(q), null, null);
    }

    public static String getPlantLatestSnapshot(String plantUuid) throws IOException {
        return ApiClient.requestSync("GET", "/table/" + enc(plantUuid) + "/latest", null, null);
    }

    // ==================== NOTIFICATIONS (/api/notifications) ====================
    public static String getNotifications(String eventType, String deviceCode, String timePeriod,
                                          String calendarDate, String search) throws IOException {
        Map<String, String> q = new LinkedHashMap<>();
        if (eventType != null) q.put("eventType", eventType);
        if (deviceCode != null) q.put("deviceCode", deviceCode);
        if (timePeriod != null) q.put("timePeriod", timePeriod);
        if (calendarDate != null) q.put("calendarDate", calendarDate);
        if (search != null) q.put("search", search);
        return ApiClient.requestSync("GET", "/notifications" + buildQuery(q), null, null);
    }

    // ==================== WEATHER (/api/weather/*) ====================
    public static String getWeather(Double lat, Double lng) throws IOException {
        Map<String, String> q = new LinkedHashMap<>();
        if (lat != null && lng != null) {
            q.put("lat", String.valueOf(lat));
            q.put("lng", String.valueOf(lng));
        }
        return ApiClient.requestSync("GET", "/weather" + buildQuery(q), null, null);
    }

    public static String reverseGeocode(double lat, double lng) throws IOException {
        return ApiClient.requestSync("GET", "/weather/location/reverse?lat=" + lat + "&lng=" + lng, null, null);
    }

    public static String searchPlaces(String query) throws IOException {
        return ApiClient.requestSync("GET", "/weather/location/search?q=" + enc(query), null, null);
    }

    private static String enc(String v) throws IOException {
        return URLEncoder.encode(v == null ? "" : v, "UTF-8");
    }

    private static String buildQuery(Map<String, String> params) throws IOException {
        if (params.isEmpty()) return "";
        StringBuilder sb = new StringBuilder("?");
        boolean first = true;
        for (Map.Entry<String, String> e : params.entrySet()) {
            if (!first) sb.append("&");
            sb.append(enc(e.getKey())).append("=").append(enc(e.getValue()));
            first = false;
        }
        return sb.toString();
    }
}