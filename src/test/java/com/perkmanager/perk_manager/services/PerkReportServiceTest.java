package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.*;
import com.perkmanager.perk_manager.repository.PerkReportRepository;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PerkReportServiceTest {
    private PerkReportRepository reports;
    private PerkRepository perks;
    private UserRepository users;
    private PerkReportService service;
    private User user;
    private Perk perk;

    // Each test uses isolated mocks to focus on the report service's validation and lookup behavior.
    @BeforeEach void setUp() {
        reports = mock(PerkReportRepository.class);
        perks = mock(PerkRepository.class);
        users = mock(UserRepository.class);
        service = new PerkReportService(reports, perks, users);
        user = new User("reporter", "hash");
        perk = new Perk("Deal", "Product", DiscountType.PERCENTAGE, new Membership("Gold", null));
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(perks.findById(2L)).thenReturn(Optional.of(perk));
    }

    // A valid report should reference the selected user and perk and normalize surrounding whitespace.
    @Test void savesReportAndTrimsOptionalComment() {
        service.reportPerk(1L, 2L, PerkReportReason.MISLEADING, "  wrong offer  ");
        verify(reports).save(argThat(r -> r.getPerk() == perk && r.getUser() == user
                && r.getReason() == PerkReportReason.MISLEADING && r.getComment().equals("wrong offer")));
    }

    // Whitespace-only optional comments should be stored as null.
    @Test void blankCommentBecomesNull() {
        service.reportPerk(1L, 2L, PerkReportReason.OTHER, "  ");
        verify(reports).save(argThat(r -> r.getComment() == null));
    }

    // Reports require a reason, prevent duplicate reports by one user, and cap comment length.
    @Test void rejectsMissingReasonDuplicateAndTooLongComment() {
        assertThrows(IllegalArgumentException.class, () -> service.reportPerk(1L, 2L, null, null));
        when(reports.existsByPerkIdAndUserId(2L, 1L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.reportPerk(1L, 2L, PerkReportReason.OTHER, null));
        when(reports.existsByPerkIdAndUserId(2L, 1L)).thenReturn(false);
        assertThrows(IllegalArgumentException.class,
                () -> service.reportPerk(1L, 2L, PerkReportReason.OTHER, "x".repeat(2001)));
        verify(reports, never()).save(any());
    }

    // Submissions referencing an account or perk that cannot be found should fail clearly.
    @Test void rejectsMissingReporterOrPerk() {
        when(users.findById(9L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.reportPerk(9L, 2L, PerkReportReason.OTHER, null));
        when(users.findById(1L)).thenReturn(Optional.of(user));
        when(perks.findById(9L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.reportPerk(1L, 9L, PerkReportReason.OTHER, null));
    }

    // Existing-report lookups feed the UI, with empty inputs handled without querying the repository.
    @Test void reportsAndReportedIdsDelegateToRepository() {
        when(reports.findReportedPerkIds(1L, List.of(2L, 3L))).thenReturn(Set.of(2L));
        assertEquals(Set.of(2L), service.reportedPerkIds(1L, List.of(2L, 3L)));
        assertTrue(service.reportedPerkIds(null, List.of(2L)).isEmpty());
        assertTrue(service.reportedPerkIds(1L, List.of()).isEmpty());
        verify(reports, never()).findReportedPerkIds(any(), eq(List.of()));
    }

    // The admin detail view should list report reasons from most to least common.
    @Test void reasonCountsAreSortedByFrequency() {
        PerkReport high = new PerkReport(perk, user, PerkReportReason.MISLEADING, null);
        PerkReport low = new PerkReport(perk, user, PerkReportReason.OTHER, "comment");
        when(reports.findByPerkIdOrderByReportedAtDesc(2L)).thenReturn(
                List.of(high, high, low));
        assertEquals(List.of(new PerkReportReasonCount(PerkReportReason.MISLEADING, 2L),
                        new PerkReportReasonCount(PerkReportReason.OTHER, 1L)),
                service.reasonCountsForPerk(2L));
    }
}
