package com.miplant.mobile.util;

import java.util.regex.Pattern;

public final class InputSanitizer {
    public static final int EMAIL_MAX_LENGTH = 254;
    public static final int PASSWORD_MIN_LENGTH = 8;
    public static final int PASSWORD_MAX_LENGTH = 32;
    public static final int DISPLAY_NAME_MAX_LENGTH = 32;
    public static final int DEVICE_NAME_MAX_LENGTH = 64;
    public static final int DEVICE_CODE_MAX_LENGTH = 5;
    public static final int DEVICE_DESCRIPTION_MAX_LENGTH = 255;

    public static final Pattern PASSWORD_ALLOWED_PATTERN = Pattern.compile("^[\\x21-\\x7E]+$");
    public static final Pattern EMAIL_ALLOWED_CHARS_PATTERN = Pattern.compile("^[A-Za-z0-9@._+-]+$");
    public static final Pattern STRICT_EMAIL_PATTERN = Pattern.compile(
            "^(?!.*\\.\\.)[A-Za-z0-9](?:[A-Za-z0-9._+-]*[A-Za-z0-9])?@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,}$"
    );
    public static final Pattern SAFE_NAME_ALLOWED_PATTERN = Pattern.compile("^[A-Za-z0-9 _.'-]+$");
    public static final Pattern DEVICE_CODE_PATTERN = Pattern.compile("^[A-Z0-9]{2,5}$");

    private InputSanitizer() {}

    public static String sanitizeEmailInput(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^A-Za-z0-9@._+-]", "");
        return cleaned.length() > EMAIL_MAX_LENGTH ? cleaned.substring(0, EMAIL_MAX_LENGTH) : cleaned;
    }

    public static String sanitizePasswordInput(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^\\x21-\\x7E]", "");
        return cleaned.length() > PASSWORD_MAX_LENGTH ? cleaned.substring(0, PASSWORD_MAX_LENGTH) : cleaned;
    }

    public static String sanitizeDisplayNameInput(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^A-Za-z0-9 _.'-]", "");
        return cleaned.length() > DISPLAY_NAME_MAX_LENGTH ? cleaned.substring(0, DISPLAY_NAME_MAX_LENGTH) : cleaned;
    }

    public static String sanitizeDeviceNameInput(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("[^A-Za-z0-9 _.'-]", "");
        return cleaned.length() > DEVICE_NAME_MAX_LENGTH ? cleaned.substring(0, DEVICE_NAME_MAX_LENGTH) : cleaned;
    }

    public static String sanitizeDeviceCodeInput(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceAll("^#+", "").toUpperCase().replaceAll("[^A-Z0-9]", "");
        return cleaned.length() > DEVICE_CODE_MAX_LENGTH ? cleaned.substring(0, DEVICE_CODE_MAX_LENGTH) : cleaned;
    }

    public static String sanitizeDeviceDescriptionInput(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replace("\r\n", "\n").replace("\r", "\n").replaceAll("[^\\x20-\\x7E\\n]", "");
        return cleaned.length() > DEVICE_DESCRIPTION_MAX_LENGTH ? cleaned.substring(0, DEVICE_DESCRIPTION_MAX_LENGTH) : cleaned;
    }

    public static String toTitleCaseDisplayName(String input) {
        if (input == null) return "";
        String lower = input.toLowerCase();
        StringBuilder sb = new StringBuilder(lower.length());
        boolean capNext = true;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (capNext && c >= 'a' && c <= 'z') {
                sb.append(Character.toUpperCase(c));
                capNext = false;
            } else {
                sb.append(c);
                capNext = (c == ' ' || c == '-');
            }
        }
        return sb.toString();
    }

    public static String deriveDisplayNameFromEmail(String email) {
        if (email == null) return "";
        String[] parts = email.trim().split("@");
        String local = parts.length > 0 ? parts[0] : "";
        local = local.replaceAll("[._+-]+", " ").trim().replaceAll("\\s+", " ");
        if (local.isEmpty()) return "";
        return sanitizeDisplayNameInput(toTitleCaseDisplayName(local)).trim();
    }
}