package com.perkmanager.perk_manager.services;

import java.time.Instant;

public record ReportedPerkSummary(Long perkId,
                                 String title,
                                 String membershipName,
                                 Long reportCount,
                                 Instant latestReportAt) { }
