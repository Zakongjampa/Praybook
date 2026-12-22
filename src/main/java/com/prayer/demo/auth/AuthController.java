package com.prayer.demo.auth;

import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import com.prayer.demo.user.UserRequestDTO;
import com.prayer.demo.user.UserResponseDTO;
import com.prayer.demo.user.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@RestController
@Tag(name = "Authentication", description = "Register and authenticate user accounts.")
public class AuthController {
    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/api/v1/auth/signup")
    @Operation(summary = "Sign up", description =
            "Input: username (3–50 characters), firstName, lastName, password (8–72 characters), and optional email. "
                    + "Public signups always receive the USER role. Admin accounts are provisioned separately. "
                    + "Output: 201 and a profile containing id, username, email, firstName, and lastName.")
    public ResponseEntity<UserResponseDTO> signup(@Valid @RequestBody UserRequestDTO request) {
        UserResponseDTO created = userService.create(request);
        var location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/admin/users/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/api/v1/auth/login")
    @Operation(summary = "Log in", description =
            "Input: required username and password. Output: accessToken, refreshToken, role, tokenType, expiresIn, "
                    + "and user profile.")
    public ResponseEntity<AuthResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        return ResponseEntity.ok(authService.login(request.getUsername(), request.getPassword()));
    }

    @PostMapping("/api/v1/auth/refresh")
    @Operation(summary = "Refresh tokens", description =
            "Input: required refreshToken. Output: a new access/refresh token pair and the user's current role; "
                    + "the supplied refresh token is invalidated.")
    public ResponseEntity<AuthResponseDTO> refresh(@Valid @RequestBody RefreshTokenRequestDTO request) {
        return ResponseEntity.ok(authService.refresh(request.getRefreshToken()));
    }

    @PostMapping("/api/v1/auth/logout")
    @Operation(summary = "Log out", description =
            "Input: required refreshToken. Output: 204 No Content; revokes that refresh token.")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequestDTO request) {
        authService.logout(request.getRefreshToken());
        return ResponseEntity.noContent().build();
    }
}
