package com.miplant.server.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {
    private static final Set<String> PROTECTED_IOT = Set.of(
            "/api/iot/water",
            "/api/iot/watering/settings",
            "/api/iot/wifi-pair"
    );

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (!requiresAuth(path)) {
            chain.doFilter(request, response);
            return;
        }

        String header = request.getHeader("Authorization");
        String token = (header != null && header.startsWith("Bearer ")) ? header.substring(7).trim() : null;
        if (token == null || token.isEmpty()) {
            writeUnauthorized(response, "Authentication token is required.");
            return;
        }

        try {
            Claims claims = jwtUtil.parseToken(token);
            String uuid = claims.get("uuid", String.class);
            if (uuid == null || uuid.isBlank()) {
                writeUnauthorized(response, "Invalid session token format.");
                return;
            }
            request.setAttribute("userUuid", uuid);
            Object email = claims.get("email");
            if (email != null) {
                request.setAttribute("userEmail", String.valueOf(email));
            }
            chain.doFilter(request, response);
        } catch (Exception e) {
            writeUnauthorized(response, "Invalid or expired session token.");
        }
    }

    private boolean requiresAuth(String path) {
        if (path == null || !path.startsWith("/api/")) return false;
        if (path.startsWith("/api/auth/") || path.equals("/api/me") || path.startsWith("/api/weather")) {
            return false;
        }
        if (path.startsWith("/api/iot/")) {
            return PROTECTED_IOT.contains(path);
        }
        return path.startsWith("/api/logs")
                || path.startsWith("/api/chart")
                || path.startsWith("/api/table")
                || path.startsWith("/api/notifications")
                || path.startsWith("/api/activity")
                || path.startsWith("/api/devices")
                || path.startsWith("/api/memos");
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"success\":false,\"message\":\"" + message + "\"}");
    }
}
