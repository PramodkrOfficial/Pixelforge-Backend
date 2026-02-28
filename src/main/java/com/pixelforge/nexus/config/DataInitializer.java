package com.pixelforge.nexus.config;

import com.pixelforge.nexus.model.User;
import com.pixelforge.nexus.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")      private String adminEmail;
    @Value("${app.admin.password}")   private String adminPassword;
    @Value("${app.admin.first-name}") private String adminFirstName;
    @Value("${app.admin.last-name}")  private String adminLastName;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail(adminEmail)) {
            var admin = new User();
            admin.setEmail(adminEmail);
            admin.setPassword(passwordEncoder.encode(adminPassword));
            admin.setFirstName(adminFirstName);
            admin.setLastName(adminLastName);
            admin.setRole(User.Role.ADMIN);
            admin.setActive(true);
            userRepository.save(admin);
            log.info("✅  Default admin created → {}", adminEmail);
        } else {
            log.info("ℹ️   Admin already exists, skipping seed.");
        }
    }
}
