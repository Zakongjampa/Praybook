package com.prayer.demo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.prayer.demo.user.User;

class JwtTokenServiceTest {
    private final JwtTokenService jwtTokenService = new JwtTokenService(
            "dGVzdC1qd3QtaG1hYy1zaGEyNTYta2V5LW11c3QtYmUtMzItYnl0ZXM=", 900_000);

    @Test
    void accessTokenCanBeVerifiedAndProvidesItsSubject() {
        User user = new User();
        user.setUsername("alice");
        user.setAdmin(false);

        String token = jwtTokenService.createAccessToken(user);

        assertEquals("alice", jwtTokenService.getUsername(token));
    }

    @Test
    void missingSecretHasAnActionableConfigurationError() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> new JwtTokenService("", 900_000));

        assertTrue(exception.getMessage().contains("JWT_SECRET is required"));
    }

    @Test
    void shortSecretHasAnActionableConfigurationError() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> new JwtTokenService("c2hvcnQ=", 900_000));

        assertTrue(exception.getMessage().contains("at least 32 bytes"));
    }
}
