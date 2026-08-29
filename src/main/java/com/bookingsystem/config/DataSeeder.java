package com.bookingsystem.config;

import com.bookingsystem.entity.Resource;
import com.bookingsystem.entity.Role;
import com.bookingsystem.entity.User;
import com.bookingsystem.repository.ResourceRepository;
import com.bookingsystem.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds baseline ADMIN/USER accounts and a few sample resources on startup so the
 * API is immediately usable for testing/demo purposes. Idempotent: only inserts
 * data when the respective tables are empty.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ResourceRepository resourceRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        seedUsers();
        seedResources();
    }

    private void seedUsers() {
        if (!userRepository.existsByUsername("admin")) {
            userRepository.save(User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("Admin@123"))
                    .email("admin@bookingsystem.local")
                    .role(Role.ADMIN)
                    .enabled(true)
                    .build());
            log.info("Seeded ADMIN user -> username: admin / password: Admin@123");
        }

        if (!userRepository.existsByUsername("user")) {
            userRepository.save(User.builder()
                    .username("user")
                    .password(passwordEncoder.encode("User@123"))
                    .email("user@bookingsystem.local")
                    .role(Role.USER)
                    .enabled(true)
                    .build());
            log.info("Seeded USER user -> username: user / password: User@123");
        }
    }

    private void seedResources() {
        if (resourceRepository.count() > 0) {
            return;
        }

        resourceRepository.save(Resource.builder()
                .name("Conference Room A")
                .type("ROOM")
                .description("Large conference room with projector and video conferencing")
                .location("Building 1, Floor 3")
                .capacity(20)
                .available(true)
                .build());

        resourceRepository.save(Resource.builder()
                .name("Conference Room B")
                .type("ROOM")
                .description("Small meeting room")
                .location("Building 1, Floor 2")
                .capacity(6)
                .available(true)
                .build());

        resourceRepository.save(Resource.builder()
                .name("Company Sedan #1")
                .type("VEHICLE")
                .description("4-seater sedan for local trips")
                .location("Parking Garage, Level 1")
                .capacity(4)
                .available(true)
                .build());

        resourceRepository.save(Resource.builder()
                .name("Projector - Epson EX3280")
                .type("EQUIPMENT")
                .description("Portable projector for presentations")
                .location("IT Storage Room")
                .capacity(null)
                .available(true)
                .build());

        log.info("Seeded 4 sample resources");
    }
}
