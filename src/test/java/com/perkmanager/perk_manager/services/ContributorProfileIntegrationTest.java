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

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Checks the contributor features against the real database: the author of a perk is recorded,
// reputation only counts votes from other users, and the profile and user pages show the result.
@SpringBootTest
@AutoConfigureMockMvc
// Each test's database writes are rolled back afterwards.
@Transactional
class ContributorProfileIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    // Helper: registers a new user through the website and returns their logged-in session.
    private MockHttpSession register(String prefix) throws Exception {
        String username = prefix + UUID.randomUUID().toString().substring(0, 10);
        var result = mockMvc.perform(post("/register")
                        .param("username", username)
                        .param("password", "integration-pass")
                        .param("confirmPassword", "integration-pass"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    // Helper: the id of the user a session belongs to.
    private Long userIdOf(MockHttpSession session) {
        return (Long) session.getAttribute(AuthController.SESSION_USER_ID);
    }

    // A posted perk stores its author, the author's own vote is ignored, another user's vote counts,
    // and both the user page and the profile page show the reputation and the posted perk.
    @Test
    void postedPerkRecordsItsAuthorAndOnlyOtherUsersVotesBuildReputation() throws Exception {
        MockHttpSession author = register("author-");
        MockHttpSession voter = register("voter-");
        Long authorId = userIdOf(author);
        Long membershipId = jdbcTemplate.queryForObject(
                "SELECT id FROM memberships WHERE name = 'Air Miles'", Long.class);

        // The author posts a perk through the website form.
        String title = "Reputation perk " + UUID.randomUUID().toString().substring(0, 8);
        mockMvc.perform(post("/perks")
                        .session(author)
                        .param("title", title)
                        .param("productName", "Integration product")
                        .param("discountType", "PERCENTAGE")
                        .param("discountValue", "15")
                        .param("membershipId", membershipId.toString()))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        Long perkId = jdbcTemplate.queryForObject(
                "SELECT id FROM perks WHERE title = ?", Long.class, title);

        // The database records who posted it.
        assertEquals(authorId, jdbcTemplate.queryForObject(
                "SELECT created_by FROM perks WHERE id = ?", Long.class, perkId));

        // The author upvotes their own perk: it counts toward the perk's score but not their reputation.
        mockMvc.perform(post("/perks/{perkId}/vote", perkId).session(author).param("value", "1"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        mockMvc.perform(get("/users/{id}", authorId))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reputation", is(0L)));

        // Another user upvotes it: reputation goes to 1 and the perk's score to 2.
        mockMvc.perform(post("/perks/{perkId}/vote", perkId).session(voter).param("value", "1"))
                .andExpect(status().is3xxRedirection());
        entityManager.flush();
        mockMvc.perform(get("/users/{id}", authorId))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reputation", is(1L)))
                .andExpect(model().attribute("postedPerks", hasItem(allOf(
                        hasProperty("title", is(title)),
                        hasProperty("score", is(2L))))));

        // The author's own profile page shows the same reputation and the posted perk.
        mockMvc.perform(get("/profile").session(author))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reputation", is(1L)))
                .andExpect(model().attribute("postedPerks", hasSize(1)));
    }

    // A brand new user has no reputation, no badge and no posted perks.
    @Test
    void newUserHasZeroReputationNoBadgeAndNoPostedPerks() throws Exception {
        MockHttpSession user = register("new-");

        mockMvc.perform(get("/users/{id}", userIdOf(user)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("reputation", is(0L)))
                .andExpect(model().attribute("badge", nullValue()))
                .andExpect(model().attribute("postedPerks", hasSize(0)));
    }
}