package com.hellollm.config;

import com.hellollm.model.entity.User;
import com.hellollm.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
@Order(0)
public class DemoUserInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserInitializer.class);

    public static final String DEMO_USERNAME = "__demo_user__";
    public static final String DEMO_EMAIL = "demo@hello-llm.local";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoUserInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public static final String ADMIN_USERNAME = "admin";
    public static final String ADMIN_EMAIL = "admin@hello-llm.local";

    @Override
    public void run(String... args) {
        User demo = userRepository.findByUsername(DEMO_USERNAME);
        if (demo == null) {
            User user = new User();
            user.setUuid(UUID.randomUUID().toString());
            user.setUsername(DEMO_USERNAME);
            user.setEmail(DEMO_EMAIL);
            user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
            user.setDefaultModel("gpt-3.5-turbo");
            user.setDefaultTemperature(new java.math.BigDecimal("0.70"));
            user.setStatus(1);
            LocalDateTime now = LocalDateTime.now();
            user.setCreatedAt(now);
            user.setUpdatedAt(now);

            userRepository.insert(user);
            log.info("Demo user created (id={}, username={})", user.getId(), user.getUsername());
        } else {
            log.debug("Demo user already exists (id={})", demo.getId());
        }

        User admin = userRepository.findByUsername(ADMIN_USERNAME);
        if (admin == null) {
            User adminUser = new User();
            adminUser.setUuid(UUID.randomUUID().toString());
            adminUser.setUsername(ADMIN_USERNAME);
            adminUser.setEmail(ADMIN_EMAIL);
            adminUser.setPasswordHash(passwordEncoder.encode("admin123"));
            adminUser.setDefaultModel("gpt-3.5-turbo");
            adminUser.setDefaultTemperature(new java.math.BigDecimal("0.70"));
            adminUser.setStatus(1);
            LocalDateTime now = LocalDateTime.now();
            adminUser.setCreatedAt(now);
            adminUser.setUpdatedAt(now);

            userRepository.insert(adminUser);
            log.info("Admin user created (id={}, username={})", adminUser.getId(), adminUser.getUsername());
        } else {
            log.debug("Admin user already exists (id={})", admin.getId());
        }
    }
}
