package com.perkmanager.perk_manager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "perk_reports", uniqueConstraints = {
        @UniqueConstraint(name = "uq_perk_reports_user_perk", columnNames = {"user_id", "perk_id"})
})
public class PerkReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "perk_id", nullable = false)
    private Perk perk;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 50)
    private PerkReportReason reason;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "reported_at", nullable = false)
    private Instant reportedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PerkReportStatus status = PerkReportStatus.OPEN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    protected PerkReport() { }

    public PerkReport(Perk perk, User user, PerkReportReason reason, String comment) {
        this.perk = perk;
        this.user = user;
        this.reason = reason;
        this.comment = comment;
    }

    @PrePersist
    void setReportedAtIfMissing() {
        if (reportedAt == null) reportedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Perk getPerk() { return perk; }
    public User getUser() { return user; }
    public PerkReportReason getReason() { return reason; }
    public String getComment() { return comment; }
    public Instant getReportedAt() { return reportedAt; }
    public PerkReportStatus getStatus() { return status; }
    public User getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }

    public void dismiss(User reviewer) {
        if (status != PerkReportStatus.OPEN) {
            throw new IllegalStateException("Only open reports can be dismissed.");
        }
        status = PerkReportStatus.DISMISSED;
        reviewedBy = reviewer;
        reviewedAt = Instant.now();
    }
}
