package com.perkmanager.perk_manager.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Tests which badge each reputation score earns, including the exact threshold values.
class ContributorBadgeTest {

    // Below Bronze (5) there is no badge, and a negative score has none either.
    @Test
    void belowBronzeEarnsNoBadge() {
        assertNull(ContributorBadge.forReputation(0));
        assertNull(ContributorBadge.forReputation(4));
        assertNull(ContributorBadge.forReputation(-10));
    }

    // Exactly 5 earns Bronze, and it stays Bronze up to 19.
    @Test
    void bronzeStartsAtFive() {
        assertEquals(ContributorBadge.BRONZE, ContributorBadge.forReputation(5));
        assertEquals(ContributorBadge.BRONZE, ContributorBadge.forReputation(19));
    }

    // Exactly 20 earns Silver, and it stays Silver up to 49.
    @Test
    void silverStartsAtTwenty() {
        assertEquals(ContributorBadge.SILVER, ContributorBadge.forReputation(20));
        assertEquals(ContributorBadge.SILVER, ContributorBadge.forReputation(49));
    }

    // Exactly 50 earns Gold, and higher scores stay Gold.
    @Test
    void goldStartsAtFifty() {
        assertEquals(ContributorBadge.GOLD, ContributorBadge.forReputation(50));
        assertEquals(ContributorBadge.GOLD, ContributorBadge.forReputation(500));
    }
}