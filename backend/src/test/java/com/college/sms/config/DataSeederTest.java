package com.college.sms.config;

import com.college.sms.model.Role;
import com.college.sms.model.User;
import com.college.sms.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class DataSeederTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final DataSeeder seeder = new DataSeeder();

    @Test
    void resetsExistingAdminPasswordOnlyWithExplicitFlag() throws Exception {
        User admin = userWithRole(Role.ADMIN);
        when(users.findByEmail("admin@college.edu")).thenReturn(Optional.of(admin));
        when(encoder.encode("new-password")).thenReturn("encoded-password");

        CommandLineRunner runner = seeder.seedAdmin(users, encoder, "admin@college.edu", "new-password");
        runner.run("--reset-admin-password");

        assertEquals("encoded-password", admin.getPassword());
        verify(users).save(admin);
    }

    @Test
    void leavesExistingPasswordUnchangedWithoutExplicitFlag() throws Exception {
        User admin = userWithRole(Role.ADMIN);
        when(users.findByEmail("admin@college.edu")).thenReturn(Optional.of(admin));

        CommandLineRunner runner = seeder.seedAdmin(users, encoder, "admin@college.edu", "new-password");
        runner.run();

        assertEquals("existing-password", admin.getPassword());
        verify(users, never()).save(any(User.class));
    }

    @Test
    void refusesToResetNonAdminAccount() {
        when(users.findByEmail("admin@college.edu")).thenReturn(Optional.of(userWithRole(Role.STUDENT)));

        CommandLineRunner runner = seeder.seedAdmin(users, encoder, "admin@college.edu", "new-password");

        assertThrows(IllegalStateException.class, () -> runner.run("--reset-admin-password"));
        verify(users, never()).save(any(User.class));
    }

    private User userWithRole(Role role) {
        User user = new User();
        user.setEmail("admin@college.edu");
        user.setPassword("existing-password");
        user.setRole(role);
        user.setEnabled(true);
        return user;
    }
}
