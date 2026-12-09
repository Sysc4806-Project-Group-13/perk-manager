package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.form.PerkForm;
import com.perkmanager.perk_manager.model.DiscountType;
import com.perkmanager.perk_manager.model.Membership;
import com.perkmanager.perk_manager.model.Perk;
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

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Unit tests for PerkService.createPerk and the perk author (created_by) link.
// The repositories are mocks, so these tests run without a database.
@ExtendWith(MockitoExtension.class)
class PerkServiceCreatePerkTest {

    // Mocked repositories, so no real database is used
    @Mock
    private PerkRepository perkRepository;

    @Mock
    private MembershipRepository membershipRepository;

    @Mock
    private PerkVoteRepository voteRepository;

    @Mock
    private UserRepository userRepository;

    // The service under test, built with the mocks above
    @InjectMocks
    private PerkService perkService;

    // Builds a valid form (10% off groceries) for the given membership id,
    // so each test only needs to change what it is actually testing.
    private PerkForm validForm(Long membershipId) {
        PerkForm form = new PerkForm();
        form.setTitle("10% off");
        form.setProductName("Groceries");
        form.setDiscountType(DiscountType.PERCENTAGE);
        form.setDiscountValue(new BigDecimal("10"));
        form.setMembershipId(membershipId);
        return form;
    }

    // When a creator id is given, the saved perk should point to that user.
    // This is what lets us count votes on a user's perks later (reputation).
    @Test
    void createPerkRecordsTheUserWhoPostedIt() {
        // Arrange: a valid form, an existing membership, and an existing user with id 7.
        // Everything is built before stubbing, because stubbing inside another
        // when(...) call throws an UnfinishedStubbingException.
        Membership membership = new Membership();
        User author = new User("alex", "hash");
        PerkForm form = validForm(1L);
        when(membershipRepository.findById(1L)).thenReturn(Optional.of(membership));
        when(userRepository.findById(7L)).thenReturn(Optional.of(author));
        when(perkRepository.save(any(Perk.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act: create the perk as user 7.
        Perk saved = perkService.createPerk(form, 7L);

        // Assert: the author on the saved perk is that user.
        assertEquals(author, saved.getCreatedBy());
    }

    // The old one-argument createPerk must still work and leave the author empty.
    // Existing callers and tests keep working, and seeded perks have no author either.
    @Test
    void createPerkWithoutACreatorLeavesTheAuthorEmpty() {
        // Arrange: a valid form and an existing membership, but no creator.
        Membership membership = new Membership();
        PerkForm form = validForm(1L);
        when(membershipRepository.findById(1L)).thenReturn(Optional.of(membership));
        when(perkRepository.save(any(Perk.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act: create the perk the old way, with no creator.
        Perk saved = perkService.createPerk(form);

        // Assert: no author is set, and the user table was never queried.
        assertNull(saved.getCreatedBy());
        verify(userRepository, never()).findById(any());
    }

    // If the creator id does not match any user (for example a stale session),
    // the perk must be rejected and nothing may be saved.
    @Test
    void createPerkRejectsAnUnknownCreator() {
        // Arrange: a valid form and membership, but user 99 does not exist.
        Membership membership = new Membership();
        PerkForm form = validForm(1L);
        when(membershipRepository.findById(1L)).thenReturn(Optional.of(membership));
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        // Act and assert: creating the perk as user 99 throws an error.
        assertThrows(IllegalArgumentException.class, () -> perkService.createPerk(form, 99L));

        // Assert: nothing was saved to the database.
        verify(perkRepository, never()).save(any(Perk.class));
    }
}