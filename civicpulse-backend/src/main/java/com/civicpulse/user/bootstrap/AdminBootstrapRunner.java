package com.civicpulse.user.bootstrap;

import com.civicpulse.config.CivicPulseProperties;
import com.civicpulse.user.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Creates the very first administrator from BOOTSTRAP_ADMIN_EMAIL / BOOTSTRAP_ADMIN_PASSWORD, but only when
 * no ADMIN exists yet. Nothing is hardcoded; with the variables unset nothing happens.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserService userService;
    private final CivicPulseProperties.Bootstrap bootstrap;

    public AdminBootstrapRunner(UserService userService, CivicPulseProperties properties) {
        this.userService = userService;
        this.bootstrap = properties.bootstrap();
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = bootstrap.adminEmail();
        String password = bootstrap.adminPassword();
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            return;
        }
        if (userService.adminExists()) {
            return;
        }
        if (password.length() < 12 || password.length() > 72) {
            log.error("BOOTSTRAP_ADMIN_PASSWORD must be 12-72 characters; first administrator was NOT created");
            return;
        }
        String name = (bootstrap.adminName() == null || bootstrap.adminName().isBlank())
                ? "CivicPulse Administrator" : bootstrap.adminName();
        userService.createBootstrapAdmin(email, password, name);
        log.info("Bootstrap administrator account created for {}", email.trim().toLowerCase());
    }
}
