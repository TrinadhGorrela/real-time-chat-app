package com.chatapp.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        String secret = Base64.getEncoder().encodeToString(
                "0123456789abcdef0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        ReflectionTestUtils.setField(jwtUtil, "secret", secret);
    }

    @Test
    void validatesFileTokenForMatchingFilename() {
        String token = jwtUtil.generateFileToken("user@example.com", "file.png");

        assertTrue(jwtUtil.validateFileToken(token, "file.png"));
        assertFalse(jwtUtil.validateFileToken(token, "other.png"));
    }

    @Test
    void validatesAccessToken() {
        String token = jwtUtil.generateToken("user@example.com");

        assertTrue(jwtUtil.validateToken(token, "user@example.com"));
        assertFalse(jwtUtil.validateToken(token, "other@example.com"));
        assertFalse(jwtUtil.validateFileToken(token, "file.png"));
    }

    @Test
    void rejectsFileTokenAsAccessToken() {
        String fileToken = jwtUtil.generateFileToken("user@example.com", "file.png");

        assertFalse(jwtUtil.isTokenValid(fileToken));
        assertFalse(jwtUtil.validateToken(fileToken, "user@example.com"));
    }
}
