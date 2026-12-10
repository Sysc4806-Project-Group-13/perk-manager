
package com.perkmanager.perk_manager.database;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class AdminBootstrapMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void publicSeedAccountsAreDisabledAfterV10() {
        // Verify that the legacy sample accounts still exist after
        // the database migrations have been applied.
        Integer seededAccounts = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE lower(username) IN ('admin', 'username')",
                Integer.class);

        assertEquals(2, seededAccounts,
                "The V4/V6 public sample accounts should be present on a migrated database");

        // Check that neither legacy account can still use its original
        // publicly known password hash.
        Integer enabledPublicAccounts = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM users
                 WHERE lower(username) IN ('admin', 'username')
                   AND password_hash <> 'DISABLED_PUBLIC_SEED_ACCOUNT'
                """, Integer.class);

        assertEquals(0, enabledPublicAccounts,
                "V10 must disable the known public seed passwords");

        // Ensure the old admin account no longer has administrator privileges.
        Integer adminFlags = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE lower(username) = 'admin' AND is_admin = TRUE",
                Integer.class);

        assertEquals(0, adminFlags,
                "V10 must remove administrator privileges from the legacy admin account");
    }
}
