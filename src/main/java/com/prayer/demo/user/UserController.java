package com.prayer.demo.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@RestController
@Tag(name = "Users", description = "Signup, manage your own account, and admin user management.")
@SecurityRequirement(name = "bearerAuth")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @GetMapping("/api/v1/users")
    @Operation(summary = "List users (admin)", description =
            "Inputs: optional page (default 0) and size (default 20, maximum 100). "
                    + "Output: a page of user profiles; requires an admin bearer token.")
    public Page<UserResponseDTO> getUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be between 1 and 100");
        }
        return service.getAllUsers(PageRequest.of(page, size, Sort.by("id").ascending()));
    }

    @GetMapping("/api/v1/users/me")
    @Operation(summary = "Get my profile", description =
            "Verifies the bearer access token and returns the authenticated user's id, username, email, first name, "
                    + "and last name. Returns 401 if the token is missing, invalid, or expired.")
    public ResponseEntity<UserResponseDTO> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(service.getCurrentUser(authentication.getName()));
    }

    @PutMapping("/api/v1/users/me")
    @Operation(summary = "Update my profile", description =
            "Input: required JSON username, firstName, lastName, and optional email. "
                    + "Output: the updated profile. Requires a bearer token.")
    public ResponseEntity<UserResponseDTO> updateCurrentUser(
            @Valid @RequestBody UserUpdateRequestDTO request,
            Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.updateUser(
                service.getCurrentUserId(username), request, username, false));
    }

    @PatchMapping("/api/v1/users/me/password")
    @Operation(summary = "Change my password", description =
            "Input: required currentPassword and newPassword (8–72 characters). "
                    + "Output: 204 No Content. Revokes refresh tokens.")
    public ResponseEntity<Void> updateCurrentPassword(
            @Valid @RequestBody UserPasswordUpdateDTO request,
            Authentication authentication) {
        String username = authentication.getName();
        service.updatePassword(service.getCurrentUserId(username), request, username);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/users/me")
    @Operation(summary = "Delete my account", description =
            "Input: no body; uses the bearer token. Output: 204 No Content.")
    public ResponseEntity<Void> deleteCurrentUser(Authentication authentication) {
        String username = authentication.getName();
        service.deleteUser(service.getCurrentUserId(username), username, false);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/v1/admin/users/{id}")
    @Operation(summary = "Get a user by ID (admin)", description =
            "Input: user id in the path. Output: the user's public profile fields. Requires an admin bearer token.")
    public ResponseEntity<UserResponseDTO> getUserById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(service.getUser(id, authentication.getName(), true));
    }

    @PutMapping("/api/v1/admin/users/{id}")
    @Operation(summary = "Update a user by ID (admin)", description =
            "Input: user id in the path and required JSON username, firstName, lastName, and optional email. "
                    + "Output: the updated profile. Requires an admin bearer token.")
    public ResponseEntity<UserResponseDTO> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.ok(service.updateUser(
                id, request, authentication.getName(), true));
    }

    @DeleteMapping("/api/v1/admin/users/{id}")
    @Operation(summary = "Delete a user by ID (admin)", description =
            "Input: user id in the path. Output: 204 No Content. Requires an admin bearer token.")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            Authentication authentication) {
        service.deleteUser(id, authentication.getName(), true);
        return ResponseEntity.noContent().build();
    }
}
