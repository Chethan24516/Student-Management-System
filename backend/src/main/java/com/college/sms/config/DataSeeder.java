package com.college.sms.config;

import com.college.sms.model.*;
import com.college.sms.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;

@Configuration
public class DataSeeder {
    @Bean
    CommandLineRunner seedAdmin(UserRepository users, PasswordEncoder encoder,
                                @Value("${app.admin.email}") String email,
                                @Value("${app.admin.password}") String password) {
        return args -> {
            String normalizedEmail = email.trim().toLowerCase();
            var existing = users.findByEmail(normalizedEmail);
            if (Arrays.asList(args).contains("--reset-admin-password")) {
                User admin = existing.orElseThrow(() ->
                        new IllegalStateException("Cannot reset password: configured admin account does not exist."));
                if (admin.getRole() != Role.ADMIN) {
                    throw new IllegalStateException("Cannot reset password: configured account is not an admin.");
                }
                admin.setPassword(encoder.encode(password));
                users.save(admin);
                System.out.println(">>> Admin password reset for: " + normalizedEmail);
            } else if (existing.isEmpty()) {
                User u = new User();
                u.setEmail(normalizedEmail);
                u.setPassword(encoder.encode(password));
                u.setRole(Role.ADMIN);
                u.setEnabled(true);
                users.save(u);
                System.out.println(">>> Default admin created: " + normalizedEmail);
            }
        };
    }
}
