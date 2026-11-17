package com.prayer.demo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.prayer.demo.user.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;

class JwtTokenServiceTest {
    private static final String TEST_SECRET = "dGVzdC1qd3QtaG1hYy1zaGEyNTYta2V5LW11c3QtYmUtMzItYnl0ZXM=";
    private final JwtTokenService jwtTokenService = new JwtTokenService(
            TEST_SECRET, 900_000);

    @Test
    void accessTokenCanBeVerifiedAndProvidesItsSubject() {
        User user = new User();
        user.setUsername("alice");
        user.setAdmin(false);

        Instant beforeIssue = Instant.now();
        String token = jwtTokenService.createAccessToken(user);
        Instant afterIssue = Instant.now();

        assertEquals("alice", jwtTokenService.getUsername(token));

        Claims claims = parseClaims(token);
        Instant issuedAt = claims.getIssuedAt().toInstant();
        Instant expiresAt = claims.getExpiration().toInstant();
        assertTrue(!issuedAt.isBefore(beforeIssue.minusSeconds(1)));
        assertTrue(!issuedAt.isAfter(afterIssue));
        assertTrue(expiresAt.isAfter(issuedAt));
        assertEquals(900, expiresAt.getEpochSecond() - issuedAt.getEpochSecond());
    }

    @Test
    void accessTokenTtlMustCoverJwtDatePrecision() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> new JwtTokenService(TEST_SECRET, 999));

        assertTrue(exception.getMessage().contains("at least 1000 milliseconds"));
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

    private Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(TEST_SECRET)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
