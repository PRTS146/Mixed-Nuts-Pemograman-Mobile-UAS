package com.miplant.server.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;

@Component
public class JwtUtil {
    private final SecretKey key;

    public JwtUtil(@Value("${app.jwt-secret}") String secret) {
        byte[] raw = secret.getBytes(StandardCharsets.UTF_8);
        byte[] padded = raw.length < 32 ? Arrays.copyOf(raw, 32) : raw;
        this.key = Keys.hmacShaKeyFor(padded);
    }

    public String generateToken(String uuid, String email, long ttlMs) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .claim("uuid", uuid)
                .claim("email", email)
                .issuedAt(new Date(now))
                .expiration(new Date(now + ttlMs))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
