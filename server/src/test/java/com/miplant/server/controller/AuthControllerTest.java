package com.miplant.server.controller;

import com.miplant.server.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthControllerTest {
    private JdbcTemplate jdbc;
    private AuthController controller;

    @BeforeEach
    void setUp() {
        jdbc = mock(JdbcTemplate.class);
        JwtUtil jwtUtil = mock(JwtUtil.class);
        controller = new AuthController(jdbc, jwtUtil);
    }

    @Test
    void signUp_rejectsInvalidEmail() {
        ResponseEntity<Map<String, Object>> res = controller.signUp(Map.of(
                "email", "not-an-email",
                "password", "Strong@123"
        ));
        assertEquals(400, res.getStatusCode().value());
    }

    @Test
    void signUp_rejectsWeakPassword() {
        ResponseEntity<Map<String, Object>> res = controller.signUp(Map.of(
                "email", "user@example.com",
                "password", "weak"
        ));
        assertEquals(400, res.getStatusCode().value());
    }

    @Test
    void signUp_rejectsDuplicateEmail() {
        when(jdbc.queryForList(anyString(), eq("dup@example.com")))
                .thenReturn(List.of(Map.of("uuid", "existing-uuid")));
        ResponseEntity<Map<String, Object>> res = controller.signUp(Map.of(
                "email", "dup@example.com",
                "password", "Strong@123"
        ));
        assertEquals(409, res.getStatusCode().value());
    }

    @Test
    @SuppressWarnings("unchecked")
    void forgotPassword_generatesCodeWithoutSmtp() {
        ResponseEntity<Map<String, Object>> mobileRes = controller.forgotPassword(Map.of(
                "email", "user@example.com",
                "platform", "mobile"
        ));
        assertEquals(200, mobileRes.getStatusCode().value());
        Map<String, Object> mobileData = (Map<String, Object>) mobileRes.getBody().get("data");
        assertEquals(4, mobileData.get("codeLength"));
        assertEquals(false, mobileData.get("emailSent"));

        ResponseEntity<Map<String, Object>> webRes = controller.forgotPassword(Map.of(
                "email", "web@example.com"
        ));
        assertEquals(200, webRes.getStatusCode().value());
        Map<String, Object> webData = (Map<String, Object>) webRes.getBody().get("data");
        assertEquals(6, webData.get("codeLength"));
    }

    @Test
    void verifyResetToken_rejectsWrongCode() {
        controller.forgotPassword(Map.of("email", "user@example.com", "platform", "mobile"));
        ResponseEntity<Map<String, Object>> res = controller.verifyResetToken(Map.of(
                "email", "user@example.com",
                "code", "0000"
        ));
        assertEquals(400, res.getStatusCode().value());
    }

    @Test
    void resetPassword_rejectsWeakPassword() {
        ResponseEntity<Map<String, Object>> res = controller.resetPassword(Map.of(
                "email", "user@example.com",
                "code", "1234",
                "newPassword", "short"
        ));
        assertEquals(400, res.getStatusCode().value());
    }
}