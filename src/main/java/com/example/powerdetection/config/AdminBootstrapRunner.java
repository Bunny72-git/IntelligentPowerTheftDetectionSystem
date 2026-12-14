package com.example.powerdetection.config;

import com.example.powerdetection.entity.AppUser;
import com.example.powerdetection.entity.UserRole;
import com.example.powerdetection.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.email:}") String adminEmail,
            @Value("${app.bootstrap-admin.password:}") String adminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        if (adminEmail.isBlank() && adminPassword.isBlank()) {
            return;
        }
        if (adminEmail.isBlank() || adminPassword.isBlank() || adminPassword.length() < 12) {
            throw new IllegalStateException(
                    "Configure both bootstrap administrator variables and use a password of at least 12 characters.");
        }
        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        var existingUser = userRepository.findByEmail(normalizedEmail);
        if (existingUser.isPresent()) {
            if (existingUser.get().getRole() != UserRole.ADMIN) {
                throw new IllegalStateException(
                        "The configured bootstrap administrator email belongs to a non-administrator account.");
            }
            return;
        }
        AppUser administrator = new AppUser();
        administrator.setEmail(normalizedEmail);
        administrator.setPasswordHash(passwordEncoder.encode(adminPassword));
        administrator.setRole(UserRole.ADMIN);
        userRepository.save(administrator);
    }
}
