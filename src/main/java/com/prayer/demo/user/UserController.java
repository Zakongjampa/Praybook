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

import jakarta.validation.Valid;

@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@RestController
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping({"/api/v1/users", "/user"})
    public ResponseEntity<UserResponseDTO> createUser(@Valid @RequestBody UserRequestDTO request) {
        UserResponseDTO created = service.create(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping({"/api/v1/users", "/user"})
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
    public ResponseEntity<UserResponseDTO> getCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(service.getCurrentUser(authentication.getName()));
    }

    @PutMapping("/api/v1/users/me")
    public ResponseEntity<UserResponseDTO> updateCurrentUser(
            @Valid @RequestBody UserUpdateRequestDTO request,
            Authentication authentication) {
        String username = authentication.getName();
        return ResponseEntity.ok(service.updateUser(
                service.getCurrentUserId(username), request, username, false));
    }

    @PatchMapping("/api/v1/users/me/password")
    public ResponseEntity<Void> updateCurrentPassword(
            @Valid @RequestBody UserPasswordUpdateDTO request,
            Authentication authentication) {
        String username = authentication.getName();
        service.updatePassword(service.getCurrentUserId(username), request, username);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/api/v1/users/me")
    public ResponseEntity<Void> deleteCurrentUser(Authentication authentication) {
        String username = authentication.getName();
        service.deleteUser(service.getCurrentUserId(username), username, false);
        return ResponseEntity.noContent().build();
    }

    @GetMapping({"/api/v1/users/{id}", "/user/{id}"})
    public ResponseEntity<UserResponseDTO> getUserById(
            @PathVariable Long id,
            Authentication authentication) {
        return ResponseEntity.ok(service.getUser(id, authentication.getName(), isAdmin(authentication)));
    }

    @PutMapping({"/api/v1/users/{id}", "/user/{id}"})
    public ResponseEntity<UserResponseDTO> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequestDTO request,
            Authentication authentication) {
        return ResponseEntity.ok(service.updateUser(
                id, request, authentication.getName(), isAdmin(authentication)));
    }

    @PatchMapping({"/api/v1/users/{id}/password", "/user/{id}/password"})
    public ResponseEntity<Void> updatePassword(
            @PathVariable Long id,
            @Valid @RequestBody UserPasswordUpdateDTO request,
            Authentication authentication) {
        service.updatePassword(id, request, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping({"/api/v1/users/{id}", "/user/{id}"})
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            Authentication authentication) {
        service.deleteUser(id, authentication.getName(), isAdmin(authentication));
        return ResponseEntity.noContent().build();
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
    }
}
