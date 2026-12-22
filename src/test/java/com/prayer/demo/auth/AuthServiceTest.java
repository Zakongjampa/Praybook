package com.prayer.demo.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.prayer.demo.user.User;
import com.prayer.demo.user.UserRepo;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private UserRepo userRepo;
    @Mock
    private RefreshTokenRepo refreshTokenRepo;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtTokenService jwtTokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepo, refreshTokenRepo, passwordEncoder, jwtTokenService, 604_800_000);
    }

    @Test
    void loginIssuesBearerAccessAndRefreshTokens() {
        User user = user();
        when(userRepo.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hashed-password")).thenReturn(true);
        when(jwtTokenService.createAccessToken(user)).thenReturn("signed-access-token");
        when(jwtTokenService.getAccessTokenTtlSeconds()).thenReturn(900L);

        AuthResponseDTO response = authService.login(" Alice ", "password");

        assertEquals("Bearer", response.getTokenType());
        assertEquals("signed-access-token", response.getAccessToken());
        assertEquals("USER", response.getRole());
        assertEquals(900L, response.getExpiresIn());
        assertEquals("alice", response.getUser().getUsername());
        ArgumentCaptor<RefreshToken> storedToken = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepo).save(storedToken.capture());
        assertNotEquals(response.getRefreshToken(), storedToken.getValue().getTokenHash());
        assertEquals(user, storedToken.getValue().getUser());
    }

    @Test
    void refreshRotatesRefreshTokenAndReturnsNewAccessToken() throws Exception {
        User user = user();
        user.setAdmin(true);
        String rawRefreshToken = "existing-refresh-token";
        RefreshToken oldToken = new RefreshToken();
        oldToken.setUser(user);
        oldToken.setTokenHash(hash(rawRefreshToken));
        oldToken.setExpiresAt(Instant.now().plusSeconds(3600));
        when(refreshTokenRepo.findByTokenHashForUpdate(hash(rawRefreshToken)))
                .thenReturn(Optional.of(oldToken));
        when(jwtTokenService.createAccessToken(user)).thenReturn("new-access-token");
        when(jwtTokenService.getAccessTokenTtlSeconds()).thenReturn(900L);

        AuthResponseDTO response = authService.refresh(rawRefreshToken);

        assertEquals("new-access-token", response.getAccessToken());
        assertEquals("ADMIN", response.getRole());
        assertNotEquals(rawRefreshToken, response.getRefreshToken());
        org.junit.jupiter.api.Assertions.assertTrue(oldToken.isRevoked());
        verify(refreshTokenRepo, org.mockito.Mockito.times(2)).save(any(RefreshToken.class));
    }

    @Test
    void refreshRejectsUnknownRefreshToken() {
        when(refreshTokenRepo.findByTokenHashForUpdate(any())).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> authService.refresh("unknown"));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    private User user() {
        User user = new User();
        user.setId(7L);
        user.setUsername("alice");
        user.setHashedPassword("hashed-password");
        return user;
    }

    private String hash(String token) throws Exception {
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
    }
}
