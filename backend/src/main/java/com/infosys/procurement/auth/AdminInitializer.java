package com.infosys.procurement.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.auto-create:true}")
    private boolean autoCreate;

    @Value("${admin.initial-email:admin@procura.com}")
    private String adminEmail;

    @Value("${admin.initial-password:Password123!}")
    private String configuredPassword;

    public AdminInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private record DemoUser(String email, String name, Role role) {}

    @Override
    public void run(String... args) {
        if (!autoCreate) {
            log.info("Automatic initial admin creation is disabled by configuration (admin.auto-create=false).");
            return;
        }

        String password = (configuredPassword != null && !configuredPassword.isBlank())
                ? configuredPassword
                : "Password123!";

        List<DemoUser> demoUsers = List.of(
            new DemoUser(adminEmail, "System Administrator", Role.ROLE_ADMIN),
            new DemoUser("sarah@procura.com", "Sarah Jenkins", Role.ROLE_EMPLOYEE),
            new DemoUser("david@procura.com", "David Kim", Role.ROLE_APPROVER),
            new DemoUser("marcus@procura.com", "Marcus Vance", Role.ROLE_PROCUREMENT)
        );

        for (DemoUser demo : demoUsers) {
            userRepository.findByEmail(demo.email()).ifPresentOrElse(existing -> {
                existing.setPasswordHash(passwordEncoder.encode(password));
                existing.setActive(true);
                userRepository.save(existing);
                log.info("Synchronized credentials for account: {}", demo.email());
            }, () -> {
                User user = new User(
                        demo.email(),
                        passwordEncoder.encode(password),
                        demo.name(),
                        demo.role(),
                        true
                );
                userRepository.save(user);
                log.info("Created account: {} ({})", demo.email(), demo.role());
            });
        }

        log.info("================================================================================");
        log.info("DEMO & ADMIN ACCOUNTS READY:");
        log.info("Default Password: {}", password);
        log.info("  - Administrator:          {}", adminEmail);
        log.info("  - Employee (Sarah):       sarah@procura.com");
        log.info("  - Approver (David):       david@procura.com");
        log.info("  - Procurement (Marcus):   marcus@procura.com");
        log.info("================================================================================");
    }
}
