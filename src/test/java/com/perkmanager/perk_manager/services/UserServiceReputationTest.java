package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.repository.MembershipRepository;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.PerkVoteRepository;
import com.perkmanager.perk_manager.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests that UserService reports a user's reputation from the vote totals
// (the repository is mocked, so no database is needed).
@ExtendWith(MockitoExtension.class)
class UserServiceReputationTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private PerkRepository perkRepository;

    @Mock
    private PerkVoteRepository voteRepository;

    @InjectMocks
    private UserService userService;

    // The score is whatever vote total the repository reports for that user.
    @Test
    void reputationIsTheVoteTotalForThatUser() {
        when(voteRepository.reputationOf(5L)).thenReturn(7L);

        assertEquals(7L, userService.reputationOf(5L));
    }

    // More downvotes than upvotes gives a negative score.
    @Test
    void reputationCanBeNegative() {
        when(voteRepository.reputationOf(5L)).thenReturn(-3L);

        assertEquals(-3L, userService.reputationOf(5L));
    }

    // A user with no perks (or no votes) has a score of zero.
    @Test
    void userWithNoPerksHasZeroReputation() {
        when(voteRepository.reputationOf(9L)).thenReturn(0L);

        assertEquals(0L, userService.reputationOf(9L));
    }

    // No user id (not logged in) gives zero and never touches the database.
    @Test
    void missingUserIdGivesZeroWithoutAQuery() {
        assertEquals(0L, userService.reputationOf(null));

        verify(voteRepository, never()).reputationOf(anyLong());
    }
}