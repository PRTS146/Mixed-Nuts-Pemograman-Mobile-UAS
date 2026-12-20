package com.miplant.mobile.service;

import com.miplant.mobile.model.UserProfile;
import com.miplant.mobile.network.ApiClient;
import com.miplant.mobile.network.RestApi;
import com.miplant.mobile.network.ServiceCallback;
import com.miplant.mobile.util.InputSanitizer;
import com.miplant.mobile.util.SessionManager;
import org.json.JSONObject;
import java.util.Random;
import java.util.regex.Pattern;

public final class AuthService {
    private static final Pattern RESET_INPUT_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{4,32}$");
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[!@#$%^&*()_+=\\-{}\\[\\]:;\"'<>,.?/\\\\|]");

    public static class AuthResult {
        public final UserProfile user;
        public final boolean isNewUser;
        public final String token, rememberToken;
        public AuthResult(UserProfile user, boolean isNewUser, String token, String rememberToken) {
            this.user = user; this.isNewUser = isNewUser; this.token = token; this.rememberToken = rememberToken;
        }
    }

    private AuthService() {}

    public static String validateEmail(String email) {
        String trimmed = email != null ? email.trim() : "";
        if (trimmed.isEmpty()) return "Please enter your email address.";
        if (trimmed.length() > InputSanitizer.EMAIL_MAX_LENGTH) return "Email address must be 254 characters or fewer.";
        if (!InputSanitizer.EMAIL_ALLOWED_CHARS_PATTERN.matcher(trimmed).matches()) return "Email address contains unsupported characters.";
        if (!InputSanitizer.STRICT_EMAIL_PATTERN.matcher(trimmed).matches()) return "Please enter a valid email address (e.g. name@example.com).";
        return null;
    }

    public static String validatePassword(String password) {
        if (password == null || password.isEmpty()) return "Please enter your password.";
        if (password.length() > InputSanitizer.PASSWORD_MAX_LENGTH) return "Password must be 32 characters or fewer.";
        if (!InputSanitizer.PASSWORD_ALLOWED_PATTERN.matcher(password).matches()) return "Password cannot contain spaces or unsupported characters.";
        if (password.length() < InputSanitizer.PASSWORD_MIN_LENGTH || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*"))
            return "Password must be at least 8 characters and include a letter and a number.";
        return null;
    }

    public static String validateStrongPassword(String password) {
        if (password.length() < 8 || password.length() > 32) return "Password must be between 8 and 32 characters.";
        if (!password.matches(".*[A-Z].*")) return "Password must include at least one uppercase letter.";
        if (!password.matches(".*[a-z].*")) return "Password must include at least one lowercase letter.";
        if (!password.matches(".*\\d.*")) return "Password must include at least one number.";
        if (!SPECIAL_CHAR_PATTERN.matcher(password).find()) return "Password must include at least one special character.";
        return null;
    }

    public static String validateLoginCredentials(String email, String password) {
        String te = email != null ? email.trim() : "";
        if (te.isEmpty() && (password == null || password.isEmpty())) return "Please fill in your email and password.";
        String eErr = validateEmail(te);
        return eErr != null ? eErr : validatePassword(password);
    }

    public static String validateSignUpCredentials(String email, String password, String confirmPassword) {
        String base = validateLoginCredentials(email, password);
        if (base != null) return base;
        String strong = validateStrongPassword(password);
        if (strong != null) return strong;
        if (confirmPassword == null || confirmPassword.isEmpty()) return "Please confirm your password.";
        if (!password.equals(confirmPassword)) return "Passwords do not match.";
        return null;
    }

    public static String validatePasswordResetPair(String newPass, String confirmPass) {
        if ((newPass == null || newPass.isEmpty()) && (confirmPass == null || confirmPass.isEmpty()))
            return "Please enter and confirm your new password.";
        String err = validatePassword(newPass);
        if (err != null) return err;
        if (confirmPass == null || confirmPass.isEmpty()) return "Please confirm your new password.";
        if (!newPass.equals(confirmPass)) return "Passwords do not match.";
        return null;
    }

    public static void loginWithEmail(String email, String password, boolean rememberMe, ServiceCallback<AuthResult> cb) {
        String err = validateLoginCredentials(email, password);
        if (err != null) { cb.onError(err); return; }
        String normEmail = email.trim().toLowerCase();
        ApiClient.runAsync(() -> {
            try {
                String raw = RestApi.signIn(normEmail, password, rememberMe);
                AuthResult result = parseAuthResponse(raw, normEmail, false);
                if (result.token != null) ApiClient.setAuthToken(result.token);
                SessionManager.getInstance().saveSession(result.user, result.token, rememberMe ? result.rememberToken : null);
                ApiClient.postMain(() -> cb.onSuccess(result));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Unable to sign in."));
            }
        });
    }

    public static void signUpWithEmail(String email, String password, String confirmPassword, ServiceCallback<AuthResult> cb) {
        String err = validateSignUpCredentials(email, password, confirmPassword);
        if (err != null) { cb.onError(err); return; }
        String normEmail = email.trim().toLowerCase();
        String dn = InputSanitizer.deriveDisplayNameFromEmail(normEmail);
        String finalName = dn.isEmpty() ? "MiPlant User" : dn;
        String resetCode = String.valueOf(100000 + new Random().nextInt(900000));
        ApiClient.runAsync(() -> {
            try {
                String raw = RestApi.signUp(normEmail, password, finalName, resetCode);
                AuthResult result = parseAuthResponse(raw, normEmail, true);
                if (result.token != null) ApiClient.setAuthToken(result.token);
                SessionManager.getInstance().saveSession(result.user, result.token, result.rememberToken);
                ApiClient.postMain(() -> cb.onSuccess(result));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Unable to create account."));
            }
        });
    }

    public static void googleMobileAuth(String idToken, ServiceCallback<AuthResult> cb) {
        ApiClient.runAsync(() -> {
            try {
                String raw = RestApi.googleMobileAuth(idToken);
                AuthResult result = parseAuthResponse(raw, "", false);
                if (result.token != null) ApiClient.setAuthToken(result.token);
                SessionManager.getInstance().saveSession(result.user, result.token, result.rememberToken);
                ApiClient.postMain(() -> cb.onSuccess(result));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Google sign-in failed."));
            }
        });
    }

    public static void verifyRememberMe(String rememberToken, ServiceCallback<AuthResult> cb) {
        ApiClient.runAsync(() -> {
            try {
                String raw = RestApi.verifyRememberMe(rememberToken);
                AuthResult result = parseAuthResponse(raw, "", false);
                String tok = result.token != null ? result.token : rememberToken;
                ApiClient.setAuthToken(tok);
                SessionManager.getInstance().saveSession(result.user, tok, result.rememberToken != null ? result.rememberToken : tok);
                ApiClient.postMain(() -> cb.onSuccess(result));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Session expired."));
            }
        });
    }

    public static void fetchCurrentUser(ServiceCallback<UserProfile> cb) {
        ApiClient.runAsync(() -> {
            try {
                String raw = RestApi.getMe();
                AuthResult res = parseAuthResponse(raw, SessionManager.getInstance().getUserProfile().email, false);
                SessionManager.getInstance().saveUserProfile(res.user);
                ApiClient.postMain(() -> cb.onSuccess(res.user));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to refresh profile."));
            }
        });
    }

    public static void requestPasswordResetOtp(String email, ServiceCallback<Integer> cb) {
        String err = validateEmail(email);
        if (err != null) { cb.onError(err); return; }
        String normEmail = email.trim().toLowerCase();
        ApiClient.runAsync(() -> {
            try {
                String raw = RestApi.forgotPassword(normEmail, 4);
                int exp = 60;
                try {
                    JSONObject o = new JSONObject(raw);
                    JSONObject d = o.optJSONObject("data") != null ? o.getJSONObject("data") : o;
                    exp = d.optInt("expiresInSec", 60);
                } catch (Exception ignored) {}
                int finalExp = exp;
                ApiClient.postMain(() -> cb.onSuccess(finalExp));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Unable to send reset code."));
            }
        });
    }

    public static void verifyPasswordResetOtp(String email, String otpCode, ServiceCallback<Boolean> cb) {
        String err = validateEmail(email);
        if (err != null) { cb.onError(err); return; }
        String trimmed = otpCode != null ? otpCode.trim() : "";
        if (trimmed.isEmpty()) { cb.onError("Please enter the verification code."); return; }
        if (!RESET_INPUT_PATTERN.matcher(trimmed).matches()) { cb.onError("Please enter a valid verification code."); return; }
        String normEmail = email.trim().toLowerCase();
        ApiClient.runAsync(() -> {
            try {
                RestApi.verifyResetToken(normEmail, trimmed);
                ApiClient.postMain(() -> cb.onSuccess(true));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Invalid verification code."));
            }
        });
    }

    public static void resetPassword(String email, String newPass, String confirmPass, String otpCode, ServiceCallback<Boolean> cb) {
        String eErr = validateEmail(email); if (eErr != null) { cb.onError(eErr); return; }
        String pErr = validatePasswordResetPair(newPass, confirmPass); if (pErr != null) { cb.onError(pErr); return; }
        String normEmail = email.trim().toLowerCase(), code = otpCode != null ? otpCode.trim() : "";
        ApiClient.runAsync(() -> {
            try {
                RestApi.resetPassword(normEmail, code, newPass);
                ApiClient.postMain(() -> cb.onSuccess(true));
            } catch (Exception e) {
                ApiClient.postMain(() -> cb.onError(e.getMessage() != null ? e.getMessage() : "Failed to reset password."));
            }
        });
    }

    public static void logout() {
        ApiClient.runAsync(() -> { try { RestApi.logout(); } catch (Exception ignored) {} });
        ApiClient.setAuthToken(null);
        SessionManager.getInstance().clearSession();
    }

    private static AuthResult parseAuthResponse(String raw, String fallbackEmail, boolean defaultIsNew) throws Exception {
        JSONObject res = raw != null && !raw.isEmpty() ? new JSONObject(raw) : new JSONObject();
        JSONObject payload = res.optJSONObject("data") != null ? res.getJSONObject("data") : res;
        String token = firstNonEmpty(payload, "token", "accessToken", "remember_token", "rememberToken");
        String rem = firstNonEmpty(payload, "remember_token", "rememberToken", "token");
        boolean isNew = payload.has("isNewUser") ? payload.optBoolean("isNewUser", defaultIsNew) : defaultIsNew;
        JSONObject rawUser = payload.optJSONObject("user") != null ? payload.getJSONObject("user") : payload;
        String email = rawUser.optString("email", fallbackEmail).trim().toLowerCase();
        String name = firstNonEmpty(rawUser, "displayName", "display_name", "name");
        name = (name == null || name.isEmpty()) ? InputSanitizer.deriveDisplayNameFromEmail(email)
                : InputSanitizer.toTitleCaseDisplayName(name.trim().replaceAll("\\s+", " "));
        String id = firstNonEmpty(rawUser, "id", "uuid", "user_id");
        String av = firstNonEmpty(rawUser, "avatarUrl", "avatar_url");
        boolean unread = rawUser.optBoolean("hasUnreadNotifications", rawUser.optBoolean("has_unread_notifications", false));
        return new AuthResult(new UserProfile(id != null ? id : "", name, email, av, unread), isNew, token, rem);
    }

    private static String firstNonEmpty(JSONObject o, String... keys) {
        if (o == null) return null;
        for (String k : keys) if (o.has(k) && !o.isNull(k)) { String v = o.optString(k, "").trim(); if (!v.isEmpty() && !"null".equalsIgnoreCase(v)) return v; }
        return null;
    }
}