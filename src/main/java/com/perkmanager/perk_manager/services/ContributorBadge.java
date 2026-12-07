package com.perkmanager.perk_manager.services;

// Contributor badges earned from reputation. Ordered highest first,
// so the first match in forReputation is the best badge the user has earned.
public enum ContributorBadge {
    GOLD("Gold contributor", 50),
    SILVER("Silver contributor", 20),
    BRONZE("Bronze contributor", 5);

    private final String label;
    private final long minReputation;

    ContributorBadge(String label, long minReputation) {
        this.label = label;
        this.minReputation = minReputation;
    }

    public String getLabel() { return label; }
    public long getMinReputation() { return minReputation; }

    // The highest badge this reputation has earned, or null if it has not reached Bronze yet
    public static ContributorBadge forReputation(long reputation) {
        for (ContributorBadge badge : values()) {
            if (reputation >= badge.minReputation) {
                return badge;
            }
        }
        return null;
    }
}