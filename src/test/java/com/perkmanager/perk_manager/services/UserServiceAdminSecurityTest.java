package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.User;
import com.perkmanager.perk_manager.repository.MembershipRepository;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.PerkVoteRepository;
import com.perkmanager.perk_manager.repository.UserRepository;
import com.perkmanager.perk_manager.utility.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceAdminSecurityTest {

    @Mock private UserRepository userRepository;
    @Mock private MembershipRepository membershipRepository;
    @Mock private PerkRepository perkRepository;
    @Mock private PerkVoteRepository voteRepository;
    @InjectMocks private UserService userService;

    @Test
    void cannotDemoteTheOnlyAdministrator() {
        User admin = new User("first-admin", "hash", true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.countByAdminTrue()).thenReturn(1L);

        assertThrows(IllegalArgumentException.class, () -> userService.setAdminStatus(1L, false));
        assertTrue(admin.isAdmin());
    }

    @Test
    void canDemoteAnAdministratorWhenAnotherAdministratorRemains() {
        User admin = new User("second-admin", "hash", true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(userRepository.countByAdminTrue()).thenReturn(2L);

        userService.setAdminStatus(2L, false);
        assertFalse(admin.isAdmin());
    }

    @Test
    void provisionsFirstAdministratorWithHashedEnvironmentPassword() {
        when(userRepository.countByAdminTrue()).thenReturn(0L);
        when(userRepository.findByUsername("initial-admin")).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        boolean provisioned = userService.provisionInitialAdministratorAccount(
                "Initial-Admin", "secure-integration-password");

        assertTrue(provisioned);
        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        User saved = captor.getValue();
        assertEquals("initial-admin", saved.getUsername());
        assertTrue(saved.isAdmin());
        assertNotEquals("secure-integration-password", saved.getPasswordHash());
        assertTrue(PasswordHasher.matches("secure-integration-password", saved.getPasswordHash()));
    }

    @Test
    void skipsBootstrapWhenAnAdministratorAlreadyExists() {
        when(userRepository.countByAdminTrue()).thenReturn(1L);

        boolean provisioned = userService.provisionInitialAdministratorAccount(
                "another-admin", "secure-integration-password");

        assertFalse(provisioned);
        verify(userRepository, never()).findByUsername(any());
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsWeakBootstrapCredentials() {
        when(userRepository.countByAdminTrue()).thenReturn(0L);
        assertThrows(IllegalArgumentException.class,
                () -> userService.provisionInitialAdministratorAccount("initial-admin", "short"));
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }
}
