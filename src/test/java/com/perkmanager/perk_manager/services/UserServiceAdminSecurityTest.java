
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
        // Arrange: create a system with exactly one administrator.
        User admin = new User("first-admin", "hash", true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.countByAdminTrue()).thenReturn(1L);

        // Act and assert: demoting the only administrator must be rejected.
        assertThrows(IllegalArgumentException.class,
                () -> userService.setAdminStatus(1L, false));

        // Confirm the administrator still has admin privileges.
        assertTrue(admin.isAdmin());
    }

    @Test
    void canDemoteAnAdministratorWhenAnotherAdministratorRemains() {
        // Arrange: two administrators exist, so one can safely be demoted.
        User admin = new User("second-admin", "hash", true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(admin));
        when(userRepository.countByAdminTrue()).thenReturn(2L);

        // Act: demote the selected administrator.
        userService.setAdminStatus(2L, false);

        // Confirm the selected account is no longer an administrator.
        assertFalse(admin.isAdmin());
    }

    @Test
    void provisionsFirstAdministratorWithHashedEnvironmentPassword() {
        // Arrange: no administrator currently exists and the username is available.
        when(userRepository.countByAdminTrue()).thenReturn(0L);
        when(userRepository.findByUsername("initial-admin")).thenReturn(Optional.empty());
        when(userRepository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act: provision the first administrator using the supplied credentials.
        boolean provisioned = userService.provisionInitialAdministratorAccount(
                "Initial-Admin", "secure-integration-password");

        assertTrue(provisioned);

        // Capture the saved user so its role, username, and password storage can be checked.
        var captor = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());

        User saved = captor.getValue();

        // Verify that the username is normalized and administrator privileges are enabled.
        assertEquals("initial-admin", saved.getUsername());
        assertTrue(saved.isAdmin());

        // Verify that the password is stored as a hash rather than plaintext.
        assertNotEquals("secure-integration-password", saved.getPasswordHash());
        assertTrue(PasswordHasher.matches(
                "secure-integration-password", saved.getPasswordHash()));
    }

    @Test
    void skipsBootstrapWhenAnAdministratorAlreadyExists() {
        // Arrange: an administrator already exists in the database.
        when(userRepository.countByAdminTrue()).thenReturn(1L);

        // Act: attempt to provision another initial administrator.
        boolean provisioned = userService.provisionInitialAdministratorAccount(
                "another-admin", "secure-integration-password");

        // Confirm that bootstrap is skipped and no additional user is created.
        assertFalse(provisioned);
        verify(userRepository, never()).findByUsername(any());
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void rejectsWeakBootstrapCredentials() {
        // Arrange: no administrator exists yet.
        when(userRepository.countByAdminTrue()).thenReturn(0L);

        // Act and assert: a short password must be rejected.
        assertThrows(IllegalArgumentException.class,
                () -> userService.provisionInitialAdministratorAccount(
                        "initial-admin", "short"));

        // Confirm that invalid credentials never result in a saved administrator.
        verify(userRepository, never()).saveAndFlush(any(User.class));
    }
}
