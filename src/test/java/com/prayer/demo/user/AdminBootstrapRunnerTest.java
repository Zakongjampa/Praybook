package com.prayer.demo.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.DefaultApplicationArguments;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapRunnerTest {
    @Mock
    private UserRepo userRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private Environment environment;

    @Test
    void createsAdminWithEncodedPasswordWhenNoAdminExists() throws Exception {
        when(environment.getProperty("ADMIN_BOOTSTRAP_USERNAME")).thenReturn("  RootAdmin ");
        when(environment.getProperty("ADMIN_BOOTSTRAP_FIRST_NAME")).thenReturn("System");
        when(environment.getProperty("ADMIN_BOOTSTRAP_LAST_NAME")).thenReturn("Administrator");
        when(environment.getProperty("ADMIN_BOOTSTRAP_PASSWORD")).thenReturn("a-long-secret-password");
        when(userRepo.countAdmins()).thenReturn(0L);
        when(userRepo.findByUsernameIgnoreCase("rootadmin")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("a-long-secret-password")).thenReturn("bcrypt-hash");

        AdminBootstrapRunner runner = new AdminBootstrapRunner(userRepo, passwordEncoder, environment);
        runner.run(new DefaultApplicationArguments());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepo).save(userCaptor.capture());
        User created = userCaptor.getValue();
        assertEquals("rootadmin", created.getUsername());
        assertEquals("bcrypt-hash", created.getHashedPassword());
        assertTrue(created.isAdmin());
        assertFalse(created.getHashedPassword().equals("a-long-secret-password"));
    }

    @Test
    void refusesToRunWhenAnAdminAlreadyExists() throws Exception {
        when(environment.getProperty("ADMIN_BOOTSTRAP_USERNAME")).thenReturn("rootadmin");
        when(environment.getProperty("ADMIN_BOOTSTRAP_FIRST_NAME")).thenReturn("System");
        when(environment.getProperty("ADMIN_BOOTSTRAP_LAST_NAME")).thenReturn("Administrator");
        when(environment.getProperty("ADMIN_BOOTSTRAP_PASSWORD")).thenReturn("a-long-secret-password");
        when(userRepo.countAdmins()).thenReturn(1L);

        AdminBootstrapRunner runner = new AdminBootstrapRunner(userRepo, passwordEncoder, environment);

        assertThrows(IllegalStateException.class, () -> runner.run(new DefaultApplicationArguments()));
        verify(userRepo, never()).save(any(User.class));
    }
}
