package com.perkmanager.perk_manager.repository;

import com.perkmanager.perk_manager.model.PerkReport;
import com.perkmanager.perk_manager.model.PerkReportStatus;
import com.perkmanager.perk_manager.services.ReportedPerkSummary;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface PerkReportRepository extends JpaRepository<PerkReport, Long> {

    boolean existsByPerkIdAndUserId(Long perkId, Long userId);

    @Query("select r.perk.id from PerkReport r where r.user.id = :userId and r.perk.id in :perkIds")
    Set<Long> findReportedPerkIds(@Param("userId") Long userId, @Param("perkIds") Collection<Long> perkIds);

    @Query("""
            select new com.perkmanager.perk_manager.services.ReportedPerkSummary(
                p.id, p.title, m.name, count(r.id), max(r.reportedAt))
            from PerkReport r
            join r.perk p
            join p.membership m
            where r.status = :status
            group by p.id, p.title, m.name
            order by count(r.id) desc, max(r.reportedAt) desc
            """)
    List<ReportedPerkSummary> findReportedPerkSummaries(@Param("status") PerkReportStatus status);

    @EntityGraph(attributePaths = {"user", "reviewedBy"})
    List<PerkReport> findByPerkIdOrderByReportedAtDesc(Long perkId);
}
