package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.controller.AuthController;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Sends real MVC requests through the services and repositories to the configured database. */
@SpringBootTest
@AutoConfigureMockMvc
// Keep each test's database writes isolated; Spring rolls them back after the test.
@Transactional
class UserServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserService userService;

    @Test
    void registrationLoginAndMembershipChangesPersistThroughTheWebFlow() throws Exception {
        String username = "it-" + UUID.randomUUID().toString().substring(0, 12);
        String password = "integration-pass";

        // Register through the website and confirm a user row was created.
        var registration = mockMvc.perform(post("/register")
                        .param("username", username)
                        .param("password", password)
                        .param("confirmPassword", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) registration.getRequest().getSession(false);
        Long userId = (Long) session.getAttribute(AuthController.SESSION_USER_ID);
        org.junit.jupiter.api.Assertions.assertNotNull(userId);
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ? AND username = ?", Integer.class, userId, username));

        // Log out, then verify login checks the stored password hash and starts a new session.
        mockMvc.perform(post("/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));
        var login = mockMvc.perform(post("/login")
                        .param("username", username)
                        .param("password", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andReturn();
        session = (MockHttpSession) login.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertNotNull(session);
        org.junit.jupiter.api.Assertions.assertEquals(userId,
                session.getAttribute(AuthController.SESSION_USER_ID),
                "The login request should leave the authenticated user in its session.");

        // Add a real membership to the signed-in user's profile.
        Long membershipId = jdbcTemplate.queryForObject(
                "SELECT id FROM memberships WHERE name = 'Air Miles'", Long.class);
        mockMvc.perform(post("/profile/memberships")
                        .session(session)
                        .param("membershipId", membershipId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        // Flush pending JPA changes so the SQL query can see the join-table row.
        // The test transaction still rolls back automatically when the test finishes.
        entityManager.flush();
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_memberships WHERE user_id = ? AND membership_id = ?",
                Integer.class, userId, membershipId));

        // Check that the profile page loads for this user, then remove the membership.
        mockMvc.perform(get("/profile").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("profileName", username));

        mockMvc.perform(post("/profile/memberships/{membershipId}/remove", membershipId).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));
        entityManager.flush();
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_memberships WHERE user_id = ? AND membership_id = ?",
                Integer.class, userId, membershipId));
    }

    @Test
    void perkApiAndSearchPageReadMigratedPerksFromTheDatabase() throws Exception {
        // The JSON API should return perks belonging to the selected membership.
        Long airMilesId = jdbcTemplate.queryForObject(
                "SELECT id FROM memberships WHERE name = 'Air Miles'", Long.class);

        mockMvc.perform(get("/api/perks").param("membershipId", airMilesId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].title").value("Free Domestic Flight"))
                .andExpect(jsonPath("$[0].membership.name").value("Air Miles"));

        // Visitors can also search the HTML page without being logged in.
        mockMvc.perform(get("/perks").param("q", "Domestic Flights"))
                .andExpect(status().isOk())
                .andExpect(view().name("perks"))
                .andExpect(model().attribute("loggedIn", false))
                .andExpect(model().attribute("rows", hasSize(2)));
    }

    @Test
    void signedInUserCanCreateAndVoteForPerkAndSeeItOnTheirProfile() throws Exception {
        String username = "perk-it-" + UUID.randomUUID().toString().substring(0, 10);
        String password = "integration-pass";
        Long membershipId = jdbcTemplate.queryForObject(
                "SELECT id FROM memberships WHERE name = 'Air Miles'", Long.class);

        // Registration signs the user in and provides the session used by later requests.
        var registration = mockMvc.perform(post("/register")
                        .param("username", username)
                        .param("password", password)
                        .param("confirmPassword", password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andReturn();
        MockHttpSession session = (MockHttpSession) registration.getRequest().getSession(false);
        Long userId = (Long) session.getAttribute(AuthController.SESSION_USER_ID);

        // The profile only shows perks from memberships the user has added.
        mockMvc.perform(post("/profile/memberships")
                        .session(session)
                        .param("membershipId", membershipId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"));

        // Submit a valid percentage perk through the same form endpoint used by the website.
        String title = "Integration perk " + UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/perks")
                        .session(session)
                        .param("title", title)
                        .param("productName", "Integration product")
                        .param("description", "Created through the integration test")
                        .param("discountType", "PERCENTAGE")
                        .param("discountValue", "15")
                        .param("membershipId", membershipId.toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perks"));

        // Flush before querying the new row with SQL; the surrounding test transaction
        // keeps it isolated and rolls it back after the test.
        entityManager.flush();
        Long perkId = jdbcTemplate.queryForObject(
                "SELECT id FROM perks WHERE title = ?", Long.class, title);
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM perks WHERE id = ? AND membership_id = ? AND discount_value = 15",
                Integer.class, perkId, membershipId));

        // Cast an upvote and confirm it was stored for this user and perk.
        mockMvc.perform(post("/perks/{perkId}/vote", perkId)
                        .session(session)
                        .param("value", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perks"));
        entityManager.flush();
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM perk_votes WHERE user_id = ? AND perk_id = ? AND vote_value = 1",
                Integer.class, userId, perkId));

        // The profile should show the membership's new perk, its score, and this user's vote.
        mockMvc.perform(get("/profile").session(session))
                .andExpect(status().isOk())
                .andExpect(view().name("profile"))
                .andExpect(model().attribute("profileName", username))
                .andExpect(model().attribute("memberships", hasSize(1)))
                .andExpect(model().attribute("perkRows", hasItem(
                        allOf(
                                hasProperty("perk", hasProperty("title", is(title))),
                                hasProperty("voteScore", is(1)),
                                hasProperty("myVote", is((short) 1))))));
    }

    @Test
    void adminCanPromoteUserAndManageMembershipPerksAndReportsThroughWebFlow() throws Exception {
        // Create a unique test administrator; do not rely on a public default credential.
        String bootstrapAdminUsername = "admin-it-" + UUID.randomUUID().toString().substring(0, 10);
        String bootstrapAdminPassword = "integration-admin-pass";
        var bootstrapAdmin = userService.register(
                bootstrapAdminUsername, bootstrapAdminPassword, bootstrapAdminPassword);
        userService.setAdminStatus(bootstrapAdmin.getId(), true);
        var adminLogin = mockMvc.perform(post("/login")
                        .param("username", bootstrapAdminUsername)
                        .param("password", bootstrapAdminPassword))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/profile"))
                .andReturn();
        MockHttpSession adminSession = (MockHttpSession) adminLogin.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertNotNull(adminSession);
        org.junit.jupiter.api.Assertions.assertEquals(true, adminSession.getAttribute(AuthController.SESSION_IS_ADMIN));
        mockMvc.perform(get("/admin").session(adminSession)).andExpect(status().isOk()).andExpect(view().name("admin"));

        // A normal account is blocked until an administrator promotes it.
        String username = "admin-it-" + UUID.randomUUID().toString().substring(0, 10);
        String password = "integration-pass";
        var registration = mockMvc.perform(post("/register").param("username", username)
                        .param("password", password).param("confirmPassword", password))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession userSession = (MockHttpSession) registration.getRequest().getSession(false);
        Long userId = (Long) userSession.getAttribute(AuthController.SESSION_USER_ID);
        mockMvc.perform(get("/admin").session(userSession)).andExpect(status().isForbidden());
        mockMvc.perform(post("/admin/users/{userId}/promote", userId).session(adminSession))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ? AND is_admin = TRUE", Integer.class, userId));

        // A fresh login reads the promoted role from the database and can reach admin pages.
        var promotedLogin = mockMvc.perform(post("/login").param("username", username).param("password", password))
                .andExpect(status().is3xxRedirection()).andReturn();
        MockHttpSession promotedSession = (MockHttpSession) promotedLogin.getRequest().getSession(false);
        org.junit.jupiter.api.Assertions.assertEquals(true,
                promotedSession.getAttribute(AuthController.SESSION_IS_ADMIN));
        mockMvc.perform(get("/admin").session(promotedSession)).andExpect(status().isOk());

        // The promoted administrator creates a membership used by a regular member's perk.
        String membershipName = "Admin integration " + UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/admin/memberships").session(promotedSession)
                        .param("name", membershipName).param("description", "Admin managed"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        Long membershipId = jdbcTemplate.queryForObject(
                "SELECT id FROM memberships WHERE name = ?", Long.class, membershipName);
        mockMvc.perform(post("/profile/memberships").session(userSession).param("membershipId", membershipId.toString()))
                .andExpect(status().is3xxRedirection());
        String title = "Admin pipeline perk " + UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/perks").session(userSession).param("title", title)
                        .param("productName", "Test product").param("description", "Original description")
                        .param("discountType", "PERCENTAGE").param("discountValue", "10")
                        .param("membershipId", membershipId.toString()))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        Long perkId = jdbcTemplate.queryForObject("SELECT id FROM perks WHERE title = ?", Long.class, title);

        // A user reports the perk; admins can inspect its reason totals and comments.
        mockMvc.perform(post("/perks/{perkId}/report", perkId).session(userSession)
                        .param("reason", "MISLEADING").param("comment", "The advertised amount is incorrect"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        mockMvc.perform(get("/admin/reports/perks/{perkId}", perkId).session(promotedSession))
                .andExpect(status().isOk()).andExpect(view().name("admin-perk-reports"))
                .andExpect(model().attribute("reports", hasSize(1)))
                .andExpect(model().attribute("reports", hasItem(
                        hasProperty("comment", is("The advertised amount is incorrect")))))
                .andExpect(model().attribute("reasonCounts", hasSize(1)));

        // Admin edits and removes the perk, then removes its membership.
        mockMvc.perform(post("/admin/perks/{perkId}", perkId).session(promotedSession)
                        .param("title", title).param("productName", "Test product")
                        .param("description", "Reviewed description").param("discountType", "PERCENTAGE")
                        .param("discountValue", "20").param("membershipId", membershipId.toString()))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        org.junit.jupiter.api.Assertions.assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM perks WHERE id = ? AND discount_value = 20", Integer.class, perkId));
        mockMvc.perform(post("/admin/perks/{perkId}/delete", perkId).session(promotedSession))
                .andExpect(status().is3xxRedirection());
        entityManager.clear();
        mockMvc.perform(post("/admin/memberships/{membershipId}/delete", membershipId).session(promotedSession))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        org.junit.jupiter.api.Assertions.assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM memberships WHERE id = ?", Integer.class, membershipId));
    }
}
