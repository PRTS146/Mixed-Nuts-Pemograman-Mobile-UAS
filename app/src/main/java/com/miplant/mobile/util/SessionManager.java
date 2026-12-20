package com.miplant.mobile.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.miplant.mobile.model.UserProfile;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

public class SessionManager {
    private static final String PREF_NAME = "miplant_prefs_v1";
    private static final String KEY_USER = "user_profile";
    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_REMEMBER_TOKEN = "remember_token";
    private static final String KEY_FILTER_UI_MODE = "activity_filter_ui_mode";
    private static final String KEY_NOTIF_PREFS = "notification_prefs";
    private static final String KEY_WATERING_LOCKS = "watering_locks";
    private static final String KEY_WEATHER_CACHE = "weather_cache";

    public static final String FILTER_BOTTOM_SHEET = "bottomSheet";
    public static final String FILTER_INLINE = "inline";

    private static SessionManager instance;
    private final SharedPreferences prefs;
    private final Gson gson = new Gson();
    private UserProfile cachedProfile;

    private SessionManager(Context context) {
        Context appCtx = context.getApplicationContext();
        SharedPreferences created;
        try {
            MasterKey masterKey = new MasterKey.Builder(appCtx)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            created = EncryptedSharedPreferences.create(
                    appCtx,
                    PREF_NAME + "_enc",
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            Log.w("SessionManager", "EncryptedSharedPreferences unavailable, falling back", e);
            created = appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        }
        prefs = created;
    }

    public static void init(Context context) {
        if (instance == null) instance = new SessionManager(context);
    }

    public static SessionManager getInstance() { return instance; }

    public void saveSession(UserProfile user, String token, String rememberToken) {
        cachedProfile = user != null ? user.copy() : new UserProfile();
        SharedPreferences.Editor ed = prefs.edit();
        ed.putString(KEY_USER, gson.toJson(cachedProfile));
        if (token != null) ed.putString(KEY_TOKEN, token);
        if (rememberToken != null) ed.putString(KEY_REMEMBER_TOKEN, rememberToken);
        ed.apply();
    }

    public void saveUserProfile(UserProfile user) {
        cachedProfile = user != null ? user.copy() : new UserProfile();
        prefs.edit().putString(KEY_USER, gson.toJson(cachedProfile)).apply();
    }

    public UserProfile getUserProfile() {
        if (cachedProfile != null) return cachedProfile.copy();
        String raw = prefs.getString(KEY_USER, null);
        if (raw != null) {
            try {
                UserProfile p = gson.fromJson(raw, UserProfile.class);
                if (p != null) { cachedProfile = p; return p.copy(); }
            } catch (Exception ignored) {}
        }
        return new UserProfile();
    }

    public String getAuthToken() { return prefs.getString(KEY_TOKEN, null); }
    public String getRememberToken() { return prefs.getString(KEY_REMEMBER_TOKEN, null); }

    public boolean isLoggedIn() {
        UserProfile p = getUserProfile();
        return (getAuthToken() != null && !getAuthToken().isEmpty()) || (p.email != null && !p.email.isEmpty());
    }

    public void clearSession() {
        cachedProfile = new UserProfile();
        prefs.edit().remove(KEY_USER).remove(KEY_TOKEN).remove(KEY_REMEMBER_TOKEN)
                .remove(KEY_NOTIF_PREFS).remove(KEY_FILTER_UI_MODE)
                .remove(KEY_WATERING_LOCKS).remove(KEY_WEATHER_CACHE).apply();
    }

    public String getActivityFilterUiMode() { return prefs.getString(KEY_FILTER_UI_MODE, FILTER_BOTTOM_SHEET); }
    public void setActivityFilterUiMode(String mode) { prefs.edit().putString(KEY_FILTER_UI_MODE, mode).apply(); }

    public Map<String, Boolean> getNotificationPrefs() {
        Map<String, Boolean> defaults = new HashMap<>();
        defaults.put("pauseAll", false);
        defaults.put("snooze", false);
        defaults.put("wateringEvents", true);
        defaults.put("sensorTank", true);
        defaults.put("deviceErrors", true);
        defaults.put("growthCare", true);
        defaults.put("pushNotifications", true);
        String raw = prefs.getString(KEY_NOTIF_PREFS, null);
        if (raw != null) {
            try {
                Type type = new TypeToken<Map<String, Boolean>>() {}.getType();
                Map<String, Boolean> saved = gson.fromJson(raw, type);
                if (saved != null) defaults.putAll(saved);
            } catch (Exception ignored) {}
        }
        return defaults;
    }

    public void setNotificationPref(String key, boolean value) {
        Map<String, Boolean> map = getNotificationPrefs();
        map.put(key, value);
        prefs.edit().putString(KEY_NOTIF_PREFS, gson.toJson(map)).apply();
    }

    public String getWateringLocksJson() { return prefs.getString(KEY_WATERING_LOCKS, null); }
    public void saveWateringLocksJson(String json) {
        if (json == null) prefs.edit().remove(KEY_WATERING_LOCKS).apply();
        else prefs.edit().putString(KEY_WATERING_LOCKS, json).apply();
    }

    public String getWeatherCacheJson() { return prefs.getString(KEY_WEATHER_CACHE, null); }
    public void saveWeatherCacheJson(String json) {
        if (json != null) prefs.edit().putString(KEY_WEATHER_CACHE, json).apply();
    }
}