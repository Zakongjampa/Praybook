package com.prayer.demo.auth;

import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.prayer.demo.user.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.io.DecodingException;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtTokenService {
    private final SecretKey signingKey;
    private final long accessTokenTtlMillis;

    public JwtTokenService(
            @Value("${app.jwt.secret}") String base64Secret,
            @Value("${app.jwt.access-token-ttl-ms:900000}") long accessTokenTtlMillis) {
        if (base64Secret == null || base64Secret.isBlank()) {
            throw new IllegalArgumentException(
                    "JWT_SECRET is required. Set it to a Base64-encoded random key of at least 32 bytes.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(base64Secret);
        } catch (DecodingException exception) {
            throw new IllegalArgumentException(
                    "JWT_SECRET must be valid Base64 encoding of a random key of at least 32 bytes.", exception);
        }
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "JWT_SECRET must decode to at least 32 bytes. Generate one with: openssl rand -base64 32");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        if (accessTokenTtlMillis < 1_000) {
            throw new IllegalArgumentException(
                    "JWT access-token TTL must be at least 1000 milliseconds because JWT dates use second precision");
        }
        this.accessTokenTtlMillis = accessTokenTtlMillis;
    }

    public String createAccessToken(User user) {
        Instant now = Instant.now();
        Date issuedAt = Date.from(now);
        Date expiration = Date.from(now.plusMillis(accessTokenTtlMillis));
        return Jwts.builder()
                .setSubject(user.getUsername())
                .claim("token_type", "access")
                .claim("roles", user.isAdmin() ? "ROLE_ADMIN" : "ROLE_USER")
                .setIssuedAt(issuedAt)
                .setExpiration(expiration)
                .signWith(signingKey)
                .compact();
    }

    public String getUsername(String token) {
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
        if (!"access".equals(claims.get("token_type", String.class))) {
            throw new IllegalArgumentException("Token is not an access token");
        }
        return claims.getSubject();
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtlMillis / 1000;
    }
}
