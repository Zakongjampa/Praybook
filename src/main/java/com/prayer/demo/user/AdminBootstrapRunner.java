package com.prayer.demo.user;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.admin.bootstrap.enabled", havingValue = "true")
public class AdminBootstrapRunner implements ApplicationRunner {
    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String firstName;
    private final String lastName;
    private final String password;

    public AdminBootstrapRunner(
            UserRepo userRepo,
            PasswordEncoder passwordEncoder,
            org.springframework.core.env.Environment environment) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.username = required(environment, "ADMIN_BOOTSTRAP_USERNAME");
        this.firstName = required(environment, "ADMIN_BOOTSTRAP_FIRST_NAME");
        this.lastName = required(environment, "ADMIN_BOOTSTRAP_LAST_NAME");
        this.password = requiredSecret(environment, "ADMIN_BOOTSTRAP_PASSWORD");

        if (username.length() < 3 || username.length() > 50) {
            throw new IllegalArgumentException("ADMIN_BOOTSTRAP_USERNAME must be 3 to 50 characters");
        }
        if (firstName.length() > 100 || lastName.length() > 100) {
            throw new IllegalArgumentException("Admin first and last names must not exceed 100 characters");
        }
        if (password.codePointCount(0, password.length()) < 16
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "ADMIN_BOOTSTRAP_PASSWORD must be at least 16 characters and no more than 72 UTF-8 bytes");
        }
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepo.countAdmins() > 0) {
            throw new IllegalStateException("Admin bootstrap refused: an admin account already exists");
        }

        String normalizedUsername = username.trim().toLowerCase(Locale.ROOT);
        if (userRepo.findByUsernameIgnoreCase(normalizedUsername).isPresent()) {
            throw new IllegalStateException("Admin bootstrap refused: the requested username is already in use");
        }

        User admin = new User();
        admin.setUsername(normalizedUsername);
        admin.setFirstName(firstName);
        admin.setLastName(lastName);
        admin.setHashedPassword(passwordEncoder.encode(password));
        admin.setAdmin(true);
        userRepo.save(admin);
    }

    private static String required(org.springframework.core.env.Environment environment, String name) {
        String value = environment.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required when admin bootstrap is enabled");
        }
        return value.trim();
    }

    private static String requiredSecret(org.springframework.core.env.Environment environment, String name) {
        String value = environment.getProperty(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " is required when admin bootstrap is enabled");
        }
        return value;
    }
}
