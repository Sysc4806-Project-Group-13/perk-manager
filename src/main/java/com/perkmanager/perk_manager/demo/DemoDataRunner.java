package com.perkmanager.perk_manager.demo;

import com.perkmanager.perk_manager.utility.PasswordHasher;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adds safe, repeatable demo accounts and activity only when the demo-data
 * Spring profile is explicitly enabled. Passwords are supplied out of band;
 * no demo password is committed to source control.
 */
@Component
@Profile("demo-data")
public class DemoDataRunner implements ApplicationRunner {

    private static final String CONTRIBUTOR_USERNAME = "demo-contributor";
    private static final String VOTER_USERNAME = "demo-voter";

    private final JdbcTemplate jdbcTemplate;
    private final Environment environment;

    public DemoDataRunner(JdbcTemplate jdbcTemplate, Environment environment) {
        this.jdbcTemplate = jdbcTemplate;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String password = environment.getProperty("PERK_DEMO_PASSWORD");
        if (password == null || password.length() < 8 || password.length() > 100) {
            throw new IllegalStateException(
                    "The demo-data profile requires PERK_DEMO_PASSWORD (8 to 100 characters). " +
                    "Set it as an environment variable; do not commit it.");
        }

        long contributorId = ensureDemoUser(CONTRIBUTOR_USERNAME, password);
        long voterId = ensureDemoUser(VOTER_USERNAME, password);

        addMembership(contributorId, "Costco");
        addMembership(contributorId, "CAA");
        addMembership(voterId, "Costco");
        addMembership(voterId, "Scene+");

        // Link the contributor to the demo perks once. Existing authors are preserved.
        jdbcTemplate.update("""
                UPDATE perks
                   SET created_by = ?
                 WHERE title IN ('Costco Grocery Savings', 'Complimentary Rotisserie Chicken',
                                 'CAA Hotel Booking Credit', 'Scene+ Streaming Rental Credit')
                   AND created_by IS NULL
                """, contributorId);

        // A second account supplies sample community activity. The composite primary key
        // makes the insert idempotent if the demo profile is started again.
        jdbcTemplate.update("""
                INSERT INTO perk_votes (user_id, perk_id, vote_value)
                SELECT ?, id, 1
                  FROM perks
                 WHERE title IN ('Costco Grocery Savings', 'CAA Hotel Booking Credit')
                ON CONFLICT (user_id, perk_id) DO NOTHING
                """, voterId);
    }

    private long ensureDemoUser(String username, String password) {
        // If the account already exists, retain its current password and role.
        // Only newly-created demo accounts receive the environment-supplied password.
        jdbcTemplate.update("""
                INSERT INTO users (username, password_hash, is_admin)
                VALUES (?, ?, FALSE)
                ON CONFLICT (username) DO NOTHING
                """, username, PasswordHasher.hash(password));

        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE username = ?", Long.class, username);
        if (id == null) {
            throw new IllegalStateException("Could not create or find demo account " + username);
        }
        return id;
    }

    private void addMembership(long userId, String membershipName) {
        jdbcTemplate.update("""
                INSERT INTO user_memberships (user_id, membership_id)
                SELECT ?, id FROM memberships WHERE name = ?
                ON CONFLICT (user_id, membership_id) DO NOTHING
                """, userId, membershipName);
    }
}
