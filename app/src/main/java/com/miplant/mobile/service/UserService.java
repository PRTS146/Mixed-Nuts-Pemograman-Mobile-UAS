package com.miplant.mobile.service;

import com.miplant.mobile.model.UserProfile;
import com.miplant.mobile.network.ApiClient;
import com.miplant.mobile.network.RestApi;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.util.InputSanitizer;
import com.miplant.mobile.util.SessionManager;
import java.net.URL;

public final class UserService {
    private UserService() {}

    public static String validateDisplayName(String value) {
        String collapsed = value != null ? value.trim().replaceAll("\\s+", " ") : "";
        String formatted = InputSanitizer.toTitleCaseDisplayName(collapsed);
        if (formatted.isEmpty()) return "Please enter a display name before submitting.";
        if (formatted.length() > InputSanitizer.DISPLAY_NAME_MAX_LENGTH) return "Display name must be 32 characters or fewer.";
        if (!InputSanitizer.SAFE_NAME_ALLOWED_PATTERN.matcher(formatted).matches())
            return "Display name may only contain letters, numbers, spaces, and - _ . ' characters.";
        return null;
    }

    public static String validateAvatarUrl(String value) {
        String trimmed = value != null ? value.trim() : "";
        if (trimmed.isEmpty()) return null;
        if (trimmed.length() > 255) return "Image URL must be 255 characters or fewer.";
        try {
            URL u = new URL(trimmed);
            if ((!"http".equalsIgnoreCase(u.getProtocol()) && !"https".equalsIgnoreCase(u.getProtocol())) || u.getHost() == null || u.getHost().isEmpty())
                return "Image URL must start with http:// or https://.";
        } catch (Exception e) { return "Please enter a valid http:// or https:// image URL."; }
        return null;
    }

    public static void updateDisplayName(String newName, ServiceCallback<UserProfile> cb) {
        String err = validateDisplayName(newName);
        if (err != null) { cb.onError(err); return; }
        String formatted = InputSanitizer.toTitleCaseDisplayName(newName.trim().replaceAll("\\s+", " "));
        UserProfile cur = SessionManager.getInstance().getUserProfile();
        ApiClient.runAsync(() -> {
            try {
                RestApi.updateDisplayName(cur.id, cur.email, formatted);
                cur.displayName = formatted;
                SessionManager.getInstance().saveUserProfile(cur);
                ApiClient.postMain(() -> cb.onSuccess(cur));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to update display name."));
            }
        });
    }

    public static void updatePassword(String newPass, ServiceCallback<Boolean> cb) {
        String err = AuthService.validatePassword(newPass);
        if (err != null) { cb.onError(err); return; }
        UserProfile cur = SessionManager.getInstance().getUserProfile();
        ApiClient.runAsync(() -> {
            try {
                RestApi.updatePassword(cur.id, cur.email, newPass);
                ApiClient.postMain(() -> cb.onSuccess(true));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to update password."));
            }
        });
    }

    public static void updateAvatarUrl(String rawUrl, ServiceCallback<UserProfile> cb) {
        String err = validateAvatarUrl(rawUrl);
        if (err != null) { cb.onError(err); return; }
        String norm = (rawUrl != null && !rawUrl.trim().isEmpty()) ? rawUrl.trim() : null;
        UserProfile cur = SessionManager.getInstance().getUserProfile();
        ApiClient.runAsync(() -> {
            try { RestApi.updateAvatar(cur.id, cur.email, norm); } catch (Exception ignored) {}
            cur.avatarUrl = norm;
            SessionManager.getInstance().saveUserProfile(cur);
            ApiClient.postMain(() -> cb.onSuccess(cur));
        });
    }
}