package com.perkmanager.perk_manager.bootstrap;

import com.perkmanager.perk_manager.services.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Securely provisions the initial administrator from deployment environment
 * variables. No administrator password is stored in source control or in a
 * Flyway migration.
 */
@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserService userService;
    private final String username;
    private final String password;

    public AdminBootstrapRunner(
            UserService userService,
            @Value("${perkmanager.admin.bootstrap.username:}") String username,
            @Value("${perkmanager.admin.bootstrap.password:}") String password) {
        this.userService = userService;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean usernameConfigured = username != null && !username.isBlank();
        boolean passwordConfigured = password != null && !password.isBlank();

        if (!usernameConfigured && !passwordConfigured) {
            log.info("No initial administrator bootstrap credentials configured; skipping admin bootstrap.");
            return;
        }
        if (!usernameConfigured || !passwordConfigured) {
            throw new IllegalStateException(
                    "Configure both APP_ADMIN_BOOTSTRAP_USERNAME and APP_ADMIN_BOOTSTRAP_PASSWORD, or neither.");
        }

        boolean created = userService.provisionInitialAdministratorAccount(username, password);
        if (created) {
            log.info("Initial administrator account has been provisioned.");
        } else {
            log.info("An administrator already exists; initial administrator bootstrap was skipped.");
        }
    }
}
