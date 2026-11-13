package com.prayer.demo.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.prayer.demo.auth.RefreshTokenRepo;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepo userRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RefreshTokenRepo refreshTokenRepo;

    @InjectMocks
    private UserService userService;

    @Test
    void registrationNormalizesUserFieldsAndNeverGrantsAdmin() {
        UserRequestDTO request = new UserRequestDTO(
                " Alice ", " ALICE@example.com ", " Alice ", " Example ", "password123");
        when(userRepo.findByUsernameIgnoreCase("alice")).thenReturn(Optional.empty());
        when(userRepo.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("encoded-password");
        when(userRepo.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(42L);
            return saved;
        });

        UserResponseDTO response = userService.create(request);

        assertEquals(42L, response.getId());
        assertEquals("alice", response.getUsername());
        assertEquals("alice@example.com", response.getEmail());
        assertEquals("Alice", response.getFirstName());
        assertEquals("Example", response.getLastName());

        var savedUser = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepo).save(savedUser.capture());
        assertEquals("encoded-password", savedUser.getValue().getHashedPassword());
        assertFalse(savedUser.getValue().isAdmin());
    }

    @Test
    void registrationRejectsDuplicateUsername() {
        UserRequestDTO request = new UserRequestDTO(
                "alice", null, "Alice", "Example", "password123");
        User existing = new User();
        existing.setId(1L);
        when(userRepo.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(existing));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> userService.create(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void userCannotReadAnotherUsersProfile() {
        User target = new User();
        target.setId(42L);
        target.setUsername("alice");
        when(userRepo.findById(42L)).thenReturn(Optional.of(target));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> userService.getUser(42L, "bob", false));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatusCode());
    }
}
