package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.repository.MembershipRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class MembershipServiceValidationTest {

    @Mock private MembershipRepository membershipRepository;
    @InjectMocks private MembershipService membershipService;

    @Test
    void rejectsMembershipDescriptionsLongerThanTwoThousandCharacters() {
        assertThrows(IllegalArgumentException.class,
                () -> membershipService.createMembership("Valid name", "D".repeat(2001)));
        verify(membershipRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
