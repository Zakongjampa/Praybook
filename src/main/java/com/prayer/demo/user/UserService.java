package com.prayer.demo.user;

import java.util.Locale;
import java.util.Objects;

import com.prayer.demo.auth.RefreshTokenRepo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepo refreshTokenRepo;

    public UserService(UserRepo repo, PasswordEncoder encoder, RefreshTokenRepo refreshTokenRepo) {
        this.userRepo = repo;
        this.passwordEncoder = encoder;
        this.refreshTokenRepo = refreshTokenRepo;
    }

    @Transactional
    public UserResponseDTO create(UserRequestDTO request) {
        String username = normalizeUsername(request.getUsername());
        String email = normalizeEmail(request.getEmail());
        ensureUsernameAvailable(username, null);
        ensureEmailAvailable(email, null);

        User user = UserMapper.toEntity(request);
        user.setUsername(username);
        user.setEmail(email);
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setHashedPassword(passwordEncoder.encode(request.getPassword()));
        user.setAdmin(false);
        return UserMapper.toDTO(userRepo.save(user));
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getUser(Long id, String requesterUsername, boolean admin) {
        User user = getUserOrThrow(id);
        ensureCanAccess(user, requesterUsername, admin);
        return UserMapper.toDTO(user);
    }

    @Transactional(readOnly = true)
    public UserResponseDTO getCurrentUser(String username) {
        return userRepo.findByUsernameIgnoreCase(username)
                .map(UserMapper::toDTO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional(readOnly = true)
    public Long getCurrentUserId(String username) {
        return userRepo.findByUsernameIgnoreCase(username)
                .map(User::getId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    @Transactional(readOnly = true)
    public Page<UserResponseDTO> getAllUsers(Pageable pageable) {
        return userRepo.findAll(pageable).map(UserMapper::toDTO);
    }

    @Transactional
    public UserResponseDTO updateUser(
            Long id,
            UserUpdateRequestDTO request,
            String requesterUsername,
            boolean admin) {
        User user = getUserOrThrow(id);
        ensureCanAccess(user, requesterUsername, admin);

        String username = normalizeUsername(request.getUsername());
        String email = normalizeEmail(request.getEmail());
        ensureUsernameAvailable(username, id);
        ensureEmailAvailable(email, id);

        user.setUsername(username);
        user.setEmail(email);
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        return UserMapper.toDTO(userRepo.save(user));
    }

    @Transactional
    public void deleteUser(Long id, String requesterUsername, boolean admin) {
        User user = getUserOrThrow(id);
        ensureCanAccess(user, requesterUsername, admin);
        userRepo.delete(user);
    }

    @Transactional
    public void updatePassword(Long id, UserPasswordUpdateDTO request, String requesterUsername) {
        User user = getUserOrThrow(id);
        ensureCanAccess(user, requesterUsername, false);
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getHashedPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        user.setHashedPassword(passwordEncoder.encode(request.getNewPassword()));
        refreshTokenRepo.revokeAllByUserId(id);
    }

    private User getUserOrThrow(Long id) {
        return userRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void ensureCanAccess(User target, String requesterUsername, boolean admin) {
        if (!admin && !target.getUsername().equalsIgnoreCase(requesterUsername)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this user");
        }
    }

    private void ensureUsernameAvailable(String username, Long currentUserId) {
        userRepo.findByUsernameIgnoreCase(username).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), currentUserId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username is already in use");
            }
        });
    }

    private void ensureEmailAvailable(String email, Long currentUserId) {
        if (email == null) {
            return;
        }
        userRepo.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), currentUserId)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
            }
        });
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
