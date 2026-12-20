package com.miplant.server.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.miplant.server.security.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@RestController
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");
    private static final Pattern SPECIAL_PATTERN = Pattern.compile("[!@#$%^&*()_+=\\-{}\\[\\]:;\"'<>,.?/\\\\|]");
    private static final long TOKEN_TTL_MS = 30L * 24 * 60 * 60 * 1000;
    private static final long RESET_TTL_MS = 15L * 60 * 1000;

    private final JdbcTemplate jdbc;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build();
    private final SecureRandom random = new SecureRandom();
    private final Map<String, ResetEntry> resetTokens = new ConcurrentHashMap<>();

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String mailFrom;
    @Value("${app.google.client-id:}")
    private String googleClientId;
    @Value("${app.google.callback-url:}")
    private String googleCallbackUrl;
    @Value("${app.google.expo-client-id:}")
    private String googleExpoClientId;
    @Value("${app.google.android-java-client-id:}")
    private String googleAndroidJavaClientId;
    @Value("${app.google.mobile-client-ids:}")
    private String googleMobileClientIds;
    @Value("${app.frontend-url:https://miplant.praktikumlullabye.my.id}")
    private String frontendUrl;

    private record ResetEntry(String code, long expiresAt) {}

    public AuthController(JdbcTemplate jdbc, JwtUtil jwtUtil) {
        this.jdbc = jdbc;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping({"/api/auth/signup", "/api/auth/register"})
    public ResponseEntity<Map<String, Object>> signUp(@RequestBody Map<String, Object> body) {
        String email = str(body, "email").toLowerCase();
        String password = str(body, "password");
        if (email.isEmpty() || password.isEmpty()) {
            return err(400, "Please enter a valid email address and password.");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return err(400, "Please enter a valid email address.");
        }
        String pwdError = checkPasswordCriteria(password);
        if (pwdError != null) return err(400, pwdError);

        String displayName = firstNonEmpty(body, "display_name", "displayName", "fullName");
        if (displayName.isEmpty()) displayName = deriveDisplayName(email);

        List<Map<String, Object>> existing = jdbc.queryForList(
                "SELECT uuid FROM users WHERE email = ? LIMIT 1", email);
        if (!existing.isEmpty()) {
            return err(409, "An account with this email already exists.");
        }

        String uuid = UUID.randomUUID().toString();
        String hash = passwordEncoder.encode(password);
        jdbc.update("INSERT INTO users (uuid, email, password_hash, display_name) VALUES (?, ?, ?, ?)",
                uuid, email, hash, displayName);

        return ok(HttpStatus.CREATED, "Account created successfully.",
                buildAuthPayload(uuid, email, displayName, null, true));
    }

    @PostMapping({"/api/auth/signin", "/api/auth/login"})
    public ResponseEntity<Map<String, Object>> signIn(@RequestBody Map<String, Object> body) {
        String email = str(body, "email").toLowerCase();
        String password = str(body, "password");
        if (email.isEmpty() || password.isEmpty()) {
            return err(400, "Please enter your email and password.");
        }
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return err(400, "Please enter a valid email address.");
        }

        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT uuid, email, password_hash, display_name, avatar_url FROM users WHERE email = ? LIMIT 1", email);
        if (rows.isEmpty()) return err(401, "Invalid email or password.");

        Map<String, Object> row = rows.get(0);
        String hash = String.valueOf(row.getOrDefault("password_hash", ""));
        if (hash.isEmpty() || !passwordEncoder.matches(password, hash)) {
            return err(401, "Invalid email or password.");
        }

        String uuid = String.valueOf(row.get("uuid"));
        String displayName = String.valueOf(row.getOrDefault("display_name", deriveDisplayName(email)));
        String avatarUrl = row.get("avatar_url") != null ? String.valueOf(row.get("avatar_url")) : null;
        return ok(HttpStatus.OK, "Signed in successfully.",
                buildAuthPayload(uuid, email, displayName, avatarUrl, false));
    }

    @PostMapping("/api/auth/logout")
    public ResponseEntity<Map<String, Object>> logout() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("message", "Signed out successfully.");
        return ResponseEntity.ok(res);
    }

    @RequestMapping(value = {"/api/auth/remember-me", "/api/auth/me", "/api/me"},
            method = {RequestMethod.GET, RequestMethod.POST})
    public ResponseEntity<Map<String, Object>> verifyRememberMe(
            HttpServletRequest request,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestParam(required = false) String token) {
        String resolved = extractBearer(request);
        if (resolved == null && body != null) {
            String bt = str(body, "token");
            if (!bt.isEmpty()) resolved = bt;
        }
        if (resolved == null && token != null && !token.isBlank()) {
            resolved = token.trim();
        }
        if (resolved == null) return err(401, "Authentication token is required.");

        try {
            Claims claims = jwtUtil.parseToken(resolved);
            String uuid = claims.get("uuid", String.class);
            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT uuid, email, display_name, avatar_url FROM users WHERE uuid = ? LIMIT 1", uuid);
            if (rows.isEmpty()) return err(401, "User not found.");
            Map<String, Object> r = rows.get(0);
            String email = String.valueOf(r.get("email"));
            String name = String.valueOf(r.getOrDefault("display_name", deriveDisplayName(email)));
            String avatar = r.get("avatar_url") != null ? String.valueOf(r.get("avatar_url")) : null;
            return ok(HttpStatus.OK, "Active session verified.",
                    buildAuthPayload(uuid, email, name, avatar, false));
        } catch (Exception e) {
            return err(401, "Invalid or expired session token.");
        }
    }

    @PostMapping({"/api/auth/forgot-password", "/api/auth/forgot-check"})
    public ResponseEntity<Map<String, Object>> forgotPassword(@RequestBody Map<String, Object> body) {
        String email = str(body, "email").toLowerCase();
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            return err(400, "Please enter a valid email address.");
        }
        int len = ("mobile".equalsIgnoreCase(str(body, "platform")) || "4".equals(str(body, "codeLength"))) ? 4 : 6;
        int min = (int) Math.pow(10, len - 1);
        int range = (int) Math.pow(10, len) - min;
        String code = String.valueOf(min + random.nextInt(range));
        resetTokens.put(email, new ResetEntry(code, System.currentTimeMillis() + RESET_TTL_MS));

        boolean emailSent = sendOtpEmail(email, code);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("email", email);
        data.put("expiresInSec", 60);
        data.put("codeLength", len);
        data.put("emailSent", emailSent);
        String msg = emailSent
                ? "Verification code sent to your email."
                : "Verification code generated (SMTP not configured on server).";
        return ok(HttpStatus.OK, msg, data);
    }

    private boolean sendOtpEmail(String toEmail, String code) {
        if (mailSender == null || mailFrom == null || mailFrom.isBlank()) {
            log.info("SMTP not configured; skipping email dispatch for {}", toEmail);
            return false;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailFrom);
            msg.setTo(toEmail);
            msg.setSubject("MiPlant Password Reset Code");
            msg.setText("Your MiPlant verification code is: " + code + "\n\nThis code expires in 15 minutes.");
            mailSender.send(msg);
            return true;
        } catch (Exception e) {
            log.warn("SMTP send failed for {}: {}", toEmail, e.getMessage());
            return false;
        }
    }

    @PostMapping({"/api/auth/verify-reset-token", "/api/auth/verify-reset-code"})
    public ResponseEntity<Map<String, Object>> verifyResetToken(@RequestBody Map<String, Object> body) {
        String email = str(body, "email").toLowerCase();
        String code = firstNonEmpty(body, "code", "token");
        if (email.isEmpty() || code.isEmpty()) {
            return err(400, "Email and verification code are required.");
        }
        ResetEntry entry = resetTokens.get(email);
        if (entry == null || entry.expiresAt() < System.currentTimeMillis() || !entry.code().equals(code)) {
            return err(400, "Invalid or expired verification code.");
        }
        return ok(HttpStatus.OK, "Verification code confirmed.", Map.of("verified", true));
    }

    @PostMapping({"/api/auth/reset-password", "/api/auth/reset-password-code"})
    public ResponseEntity<Map<String, Object>> resetPassword(@RequestBody Map<String, Object> body) {
        String email = str(body, "email").toLowerCase();
        String code = firstNonEmpty(body, "code", "token");
        String newPassword = firstNonEmpty(body, "newPassword", "password");
        if (email.isEmpty() || code.isEmpty() || newPassword.isEmpty()) {
            return err(400, "Email, verification code, and new password are required.");
        }
        String pwdError = checkPasswordCriteria(newPassword);
        if (pwdError != null) return err(400, pwdError);

        ResetEntry entry = resetTokens.get(email);
        if (entry == null || entry.expiresAt() < System.currentTimeMillis() || !entry.code().equals(code)) {
            return err(400, "Invalid or expired verification code.");
        }
        int updated = jdbc.update("UPDATE users SET password_hash = ? WHERE email = ?",
                passwordEncoder.encode(newPassword), email);
        if (updated == 0) return err(404, "User not found.");
        resetTokens.remove(email);
        return ok(HttpStatus.OK, "Password updated successfully.", Map.of("updated", true));
    }

    @PutMapping("/api/auth/display-name")
    public ResponseEntity<Map<String, Object>> updateDisplayName(HttpServletRequest request,
                                                                 @RequestBody Map<String, Object> body) {
        String newName = firstNonEmpty(body, "display_name", "displayName");
        if (newName.isEmpty()) return err(400, "Display name is required.");
        String uuid = resolveUserUuid(request, body);
        if (uuid == null) return err(401, "Unable to identify user.");

        jdbc.update("UPDATE users SET display_name = ? WHERE uuid = ?", newName, uuid);
        return ok(HttpStatus.OK, "Display name updated.", fetchUserSummary(uuid));
    }

    @PutMapping("/api/auth/avatar")
    public ResponseEntity<Map<String, Object>> updateAvatar(HttpServletRequest request,
                                                            @RequestBody Map<String, Object> body) {
        Object raw = body.containsKey("avatar_url") ? body.get("avatar_url") : body.get("avatarUrl");
        String url = raw == null ? null : String.valueOf(raw).trim();
        if (url != null && url.isEmpty()) url = null;
        if (url != null) {
            if (url.length() > 500) return err(400, "Avatar URL must be 500 characters or fewer.");
            try {
                URI parsed = URI.create(url);
                String scheme = parsed.getScheme();
                if ((!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) || parsed.getHost() == null) {
                    return err(400, "Avatar URL must start with http:// or https://.");
                }
            } catch (Exception e) {
                return err(400, "Please provide a valid http:// or https:// image URL.");
            }
        }
        String uuid = resolveUserUuid(request, body);
        if (uuid == null) return err(401, "Unable to identify user.");

        jdbc.update("UPDATE users SET avatar_url = ? WHERE uuid = ?", url, uuid);
        String msg = url != null ? "Profile photo saved." : "Profile photo reset to default.";
        return ok(HttpStatus.OK, msg, fetchUserSummary(uuid));
    }

    @PutMapping("/api/auth/password")
    public ResponseEntity<Map<String, Object>> updatePassword(HttpServletRequest request,
                                                              @RequestBody Map<String, Object> body) {
        String newPassword = firstNonEmpty(body, "password", "newPassword");
        if (newPassword.isEmpty()) return err(400, "New password is required.");
        String pwdError = checkPasswordCriteria(newPassword);
        if (pwdError != null) return err(400, pwdError);

        String uuid = resolveUserUuid(request, body);
        if (uuid == null) return err(401, "Unable to identify user.");
        jdbc.update("UPDATE users SET password_hash = ? WHERE uuid = ?", passwordEncoder.encode(newPassword), uuid);
        return ok(HttpStatus.OK, "Password updated.", fetchUserSummary(uuid));
    }

    @PutMapping("/api/auth/reset-code")
    public ResponseEntity<Map<String, Object>> updateResetCode() {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("message", "6-digit email verification code flow is active.");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/api/auth/google")
    public ResponseEntity<?> googleRedirect(@RequestParam(required = false) String state,
                                            @RequestParam(required = false) String format,
                                            @RequestParam(name = "poll_session", required = false) String pollSession) {
        if (pollSession != null && !pollSession.isBlank()) {
            return ok(HttpStatus.OK, "Session status.", Map.of("status", "pending"));
        }
        if (googleClientId.isBlank()) {
            return err(400, "GOOGLE_CLIENT_ID is not configured.");
        }
        String url = "https://accounts.google.com/o/oauth2/v2/auth?response_type=code"
                + "&client_id=" + enc(googleClientId)
                + "&redirect_uri=" + enc(googleCallbackUrl)
                + "&scope=" + enc("openid email profile")
                + (state != null && !state.isBlank() ? "&state=" + enc(state) : "");
        if ("json".equalsIgnoreCase(format)) {
            return ok(HttpStatus.OK, "Google auth URL ready.", Map.of("url", url));
        }
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }

    @GetMapping("/api/auth/google/callback")
    public ResponseEntity<Void> googleCallback(@RequestParam(required = false) String error) {
        String target = frontendUrl + (error != null ? "?google_error=" + enc(error) : "");
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target)).build();
    }

    @PostMapping("/api/auth/google/mobile")
    public ResponseEntity<Map<String, Object>> googleMobileAuth(@RequestBody Map<String, Object> body) {
        String idToken = str(body, "idToken");
        if (idToken.isEmpty()) return err(400, "idToken is required.");
        try {
            HttpRequest req = HttpRequest.newBuilder(
                            URI.create("https://oauth2.googleapis.com/tokeninfo?id_token=" + enc(idToken)))
                    .GET().timeout(Duration.ofSeconds(6)).build();
            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() != 200) return err(401, "Invalid Google ID token.");

            JsonNode info = mapper.readTree(resp.body());
            String aud = info.path("aud").asText("");
            if (!allowedGoogleAudiences().contains(aud)) {
                return err(401, "Google token audience mismatch.");
            }
            String email = info.path("email").asText("").toLowerCase();
            if (email.isEmpty()) return err(401, "Google account email missing.");
            String displayName = info.path("name").asText(deriveDisplayName(email));
            String picture = info.path("picture").asText(null);

            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT uuid, display_name, avatar_url FROM users WHERE email = ? LIMIT 1", email);
            boolean isNew = rows.isEmpty();
            String uuid;
            if (isNew) {
                uuid = UUID.randomUUID().toString();
                jdbc.update("INSERT INTO users (uuid, email, password_hash, display_name, avatar_url) VALUES (?, ?, ?, ?, ?)",
                        uuid, email, passwordEncoder.encode(UUID.randomUUID().toString()), displayName, picture);
            } else {
                uuid = String.valueOf(rows.get(0).get("uuid"));
                displayName = String.valueOf(rows.get(0).getOrDefault("display_name", displayName));
                if (rows.get(0).get("avatar_url") != null) picture = String.valueOf(rows.get(0).get("avatar_url"));
            }
            return ok(HttpStatus.OK, "Google sign in successful.",
                    buildAuthPayload(uuid, email, displayName, picture, isNew));
        } catch (Exception e) {
            return err(401, "Google auth failed: " + e.getMessage());
        }
    }

    private Set<String> allowedGoogleAudiences() {
        Set<String> set = new HashSet<>();
        for (String s : Arrays.asList(googleClientId, googleExpoClientId, googleAndroidJavaClientId)) {
            if (s != null && !s.isBlank()) set.add(s.trim());
        }
        if (googleMobileClientIds != null && !googleMobileClientIds.isBlank()) {
            for (String s : googleMobileClientIds.split(",")) {
                if (!s.isBlank()) set.add(s.trim());
            }
        }
        return set;
    }

    private Map<String, Object> buildAuthPayload(String uuid, String email, String displayName,
                                                 String avatarUrl, boolean isNewUser) {
        String token = jwtUtil.generateToken(uuid, email, TOKEN_TTL_MS);
        Map<String, Object> user = new LinkedHashMap<>();
        user.put("uuid", uuid);
        user.put("id", uuid);
        user.put("email", email);
        user.put("display_name", displayName);
        user.put("displayName", displayName);
        user.put("avatar_url", avatarUrl);
        user.put("avatarUrl", avatarUrl);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("remember_token", token);
        data.put("isNewUser", isNewUser);
        data.put("user", user);
        return data;
    }

    private Map<String, Object> fetchUserSummary(String uuid) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT uuid, email, display_name, avatar_url FROM users WHERE uuid = ? LIMIT 1", uuid);
        if (rows.isEmpty()) return Map.of("uuid", uuid);
        Map<String, Object> r = rows.get(0);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("uuid", r.get("uuid"));
        out.put("email", r.get("email"));
        out.put("display_name", r.get("display_name"));
        out.put("avatar_url", r.get("avatar_url"));
        return out;
    }

    private String resolveUserUuid(HttpServletRequest req, Map<String, Object> body) {
        String bodyUuid = str(body, "uuid");
        if (!bodyUuid.isEmpty()) return bodyUuid;
        String bearer = extractBearer(req);
        if (bearer != null) {
            try { return jwtUtil.parseToken(bearer).get("uuid", String.class); } catch (Exception ignored) {}
        }
        String email = str(body, "email").toLowerCase();
        if (!email.isEmpty()) {
            List<Map<String, Object>> rows = jdbc.queryForList(
                    "SELECT uuid FROM users WHERE email = ? LIMIT 1", email);
            if (!rows.isEmpty()) return String.valueOf(rows.get(0).get("uuid"));
        }
        return null;
    }

    private String checkPasswordCriteria(String pwd) {
        StringBuilder sb = new StringBuilder();
        if (pwd.length() < 8 || pwd.length() > 32) sb.append("- Length (8-32 chars) requirement not met.\n");
        if (!pwd.matches(".*[A-Z].*")) sb.append("- Uppercase requirement not met.\n");
        if (!pwd.matches(".*[a-z].*")) sb.append("- Lowercase requirement not met.\n");
        if (!pwd.matches(".*\\d.*")) sb.append("- Digit requirement not met.\n");
        if (!SPECIAL_PATTERN.matcher(pwd).find()) sb.append("- Special Key requirement not met.\n");
        return sb.length() == 0 ? null : sb.toString().trim();
    }

    private static String extractBearer(HttpServletRequest req) {
        String h = req.getHeader("Authorization");
        return (h != null && h.startsWith("Bearer ")) ? h.substring(7).trim() : null;
    }

    private static String deriveDisplayName(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : "MiPlant User";
    }

    private static String str(Map<String, Object> m, String key) {
        Object v = m.get(key);
        return v == null ? "" : String.valueOf(v).trim();
    }

    private static String firstNonEmpty(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            String v = str(m, k);
            if (!v.isEmpty()) return v;
        }
        return "";
    }

    private static String enc(String v) {
        return URLEncoder.encode(v == null ? "" : v, StandardCharsets.UTF_8);
    }

    private static ResponseEntity<Map<String, Object>> ok(HttpStatus status, String msg, Object data) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("message", msg);
        res.put("data", data);
        return ResponseEntity.status(status).body(res);
    }

    private static ResponseEntity<Map<String, Object>> err(int code, String msg) {
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", false);
        res.put("message", msg);
        return ResponseEntity.status(code).body(res);
    }
}