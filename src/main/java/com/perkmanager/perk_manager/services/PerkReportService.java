package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.Perk;
import com.perkmanager.perk_manager.model.PerkReport;
import com.perkmanager.perk_manager.model.PerkReportReason;
import com.perkmanager.perk_manager.model.PerkReportStatus;
import com.perkmanager.perk_manager.model.User;
import com.perkmanager.perk_manager.repository.PerkReportRepository;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class PerkReportService {
    private static final int MAX_COMMENT_LENGTH = 2000;

    private final PerkReportRepository reportRepository;
    private final PerkRepository perkRepository;
    private final UserRepository userRepository;

    public PerkReportService(PerkReportRepository reportRepository,
                             PerkRepository perkRepository,
                             UserRepository userRepository) {
        this.reportRepository = reportRepository;
        this.perkRepository = perkRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void reportPerk(Long userId, Long perkId, PerkReportReason reason, String comment) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("A valid signed-in user is required to report a perk.");
        }
        if (perkId == null || perkId <= 0) {
            throw new IllegalArgumentException("Select a valid perk to report.");
        }
        if (reason == null) {
            throw new IllegalArgumentException("Choose a reason for reporting this perk.");
        }
        String normalizedComment = comment == null || comment.isBlank() ? null : comment.trim();
        if (normalizedComment != null && normalizedComment.length() > MAX_COMMENT_LENGTH) {
            throw new IllegalArgumentException("Report comments cannot exceed 2,000 characters.");
        }
        if (reportRepository.existsByPerkIdAndUserId(perkId, userId)) {
            throw new IllegalArgumentException("You have already reported this perk.");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Your account could not be found."));
        Perk perk = perkRepository.findById(perkId)
                .orElseThrow(() -> new IllegalArgumentException("That perk no longer exists."));
        reportRepository.save(new PerkReport(perk, user, reason, normalizedComment));
    }

    @Transactional(readOnly = true)
    public Set<Long> reportedPerkIds(Long userId, Collection<Long> perkIds) {
        if (userId == null || perkIds == null || perkIds.isEmpty()) return Set.of();
        return reportRepository.findReportedPerkIds(userId, perkIds);
    }

    @Transactional(readOnly = true)
    public List<ReportedPerkSummary> reportedPerks() {
        return reportRepository.findReportedPerkSummaries(PerkReportStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public Perk findPerk(Long perkId) {
        return perkRepository.findById(perkId)
                .orElseThrow(() -> new IllegalArgumentException("That perk no longer exists."));
    }

    @Transactional(readOnly = true)
    public List<PerkReport> reportsForPerk(Long perkId) {
        return reportRepository.findByPerkIdOrderByReportedAtDesc(perkId);
    }

    @Transactional(readOnly = true)
    public List<PerkReportReasonCount> reasonCountsForPerk(Long perkId) {
        Map<PerkReportReason, Long> counts = reportsForPerk(perkId).stream()
                .filter(report -> report.getStatus() == PerkReportStatus.OPEN)
                .collect(Collectors.groupingBy(PerkReport::getReason, Collectors.counting()));
        return Stream.of(PerkReportReason.values())
                .filter(counts::containsKey)
                .map(reason -> new PerkReportReasonCount(reason, counts.get(reason)))
                .sorted(Comparator.comparing(PerkReportReasonCount::count).reversed())
                .toList();
    }

    @Transactional
    public Long dismissReport(Long reportId, Long adminId) {
        PerkReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("That report no longer exists."));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new IllegalArgumentException("Your account could not be found."));
        if (!admin.isAdmin()) {
            throw new IllegalArgumentException("Administrator access is required to dismiss reports.");
        }
        try {
            report.dismiss(admin);
        } catch (IllegalStateException e) {
            throw new IllegalArgumentException("That report has already been dismissed.");
        }
        return report.getPerk().getId();
    }
}
