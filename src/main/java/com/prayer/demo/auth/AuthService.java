package com.prayer.demo.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.prayer.demo.user.User;
import com.prayer.demo.user.UserMapper;
import com.prayer.demo.user.UserRepo;

@Service
public class AuthService {
    private final UserRepo userRepo;
    private final RefreshTokenRepo refreshTokenRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final long refreshTokenTtlMillis;

    public AuthService(
            UserRepo userRepo,
            RefreshTokenRepo refreshTokenRepo,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            @Value("${app.jwt.refresh-token-ttl-ms:604800000}") long refreshTokenTtlMillis) {
        if (refreshTokenTtlMillis < 1) {
            throw new IllegalArgumentException("Refresh-token TTL must be positive");
        }
        this.userRepo = userRepo;
        this.refreshTokenRepo = refreshTokenRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenTtlMillis = refreshTokenTtlMillis;
    }

    @Transactional
    public AuthResponseDTO login(String username, String password) {
        User user = userRepo.findByUsernameIgnoreCase(username.trim().toLowerCase(Locale.ROOT))
                .filter(account -> passwordEncoder.matches(password, account.getHashedPassword()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        return issueTokenPair(user);
    }

    @Transactional
    public AuthResponseDTO refresh(String rawRefreshToken) {
        RefreshToken oldToken = refreshTokenRepo.findByTokenHashForUpdate(hashToken(rawRefreshToken))
                .filter(token -> !token.isRevoked() && token.getExpiresAt().isAfter(Instant.now()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired"));

        oldToken.setRevoked(true);
        refreshTokenRepo.save(oldToken);
        return issueTokenPair(oldToken.getUser());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenRepo.findByTokenHashForUpdate(hashToken(rawRefreshToken))
                .filter(token -> !token.isRevoked())
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepo.save(token);
                });
    }

    private AuthResponseDTO issueTokenPair(User user) {
        String rawRefreshToken = createRefreshToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hashToken(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshTokenTtlMillis));
        refreshTokenRepo.save(refreshToken);

        return new AuthResponseDTO(
                "Bearer",
                jwtTokenService.createAccessToken(user),
                rawRefreshToken,
                user.isAdmin() ? "ADMIN" : "USER",
                jwtTokenService.getAccessTokenTtlSeconds(),
                UserMapper.toDTO(user));
    }

    private String createRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
