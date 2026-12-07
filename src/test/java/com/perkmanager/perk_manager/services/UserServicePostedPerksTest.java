package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.Membership;
import com.perkmanager.perk_manager.model.Perk;
import com.perkmanager.perk_manager.model.PerkVote;
import com.perkmanager.perk_manager.model.User;
import com.perkmanager.perk_manager.repository.MembershipRepository;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.PerkVoteRepository;
import com.perkmanager.perk_manager.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Tests the list of perks a user has posted (repositories are mocked, no database needed).
@ExtendWith(MockitoExtension.class)
class UserServicePostedPerksTest {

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

    // Helper: a fake perk with an id, a title and a membership name.
    private Perk perk(Long id, String title, String membershipName) {
        Perk perk = mock(Perk.class);
        Membership membership = mock(Membership.class);
        when(perk.getId()).thenReturn(id);
        when(perk.getTitle()).thenReturn(title);
        when(perk.getMembership()).thenReturn(membership);
        when(membership.getName()).thenReturn(membershipName);
        return perk;
    }

    // Each entry shows the perk's title, its membership and the total of its votes (2 up, 1 down = 1).
    @Test
    void postedPerksShowTitleMembershipAndVoteScore() {
        Perk perk = perk(12L, "10% off", "Visa");
        PerkVote up1 = new PerkVote(mock(User.class), perk, (short) 1);
        PerkVote up2 = new PerkVote(mock(User.class), perk, (short) 1);
        PerkVote down = new PerkVote(mock(User.class), perk, (short) -1);
        when(perkRepository.findByCreatedByIdOrderByIdDesc(5L)).thenReturn(List.of(perk));
        when(voteRepository.findByPerkIdIn(List.of(12L))).thenReturn(List.of(up1, up2, down));

        List<PostedPerkSummary> result = userService.postedPerksOf(5L);

        assertEquals(1, result.size());
        assertEquals("10% off", result.get(0).getTitle());
        assertEquals("Visa", result.get(0).getMembershipName());
        assertEquals(1L, result.get(0).getScore());
    }

    // A perk nobody has voted on has a score of zero.
    @Test
    void perkWithNoVotesHasScoreZero() {
        Perk perk = perk(7L, "Free coffee", "Scene+");
        when(perkRepository.findByCreatedByIdOrderByIdDesc(5L)).thenReturn(List.of(perk));

        List<PostedPerkSummary> result = userService.postedPerksOf(5L);

        assertEquals(0L, result.get(0).getScore());
    }

    // The list keeps the order the repository gives (newest first).
    @Test
    void postedPerksKeepTheNewestFirstOrder() {
        Perk newer = perk(2L, "Newer perk", "Visa");
        Perk older = perk(1L, "Older perk", "Visa");
        when(perkRepository.findByCreatedByIdOrderByIdDesc(5L)).thenReturn(List.of(newer, older));

        List<PostedPerkSummary> result = userService.postedPerksOf(5L);

        assertEquals("Newer perk", result.get(0).getTitle());
        assertEquals("Older perk", result.get(1).getTitle());
    }

    // A user who posted nothing gets an empty list, and no votes are looked up.
    @Test
    void userWhoPostedNothingGetsAnEmptyList() {
        when(perkRepository.findByCreatedByIdOrderByIdDesc(5L)).thenReturn(List.of());

        List<PostedPerkSummary> result = userService.postedPerksOf(5L);

        assertTrue(result.isEmpty());
        verify(voteRepository, never()).findByPerkIdIn(any());
    }
}