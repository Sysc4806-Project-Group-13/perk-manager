package com.perkmanager.perk_manager.view;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.perkmanager.perk_manager.model.DiscountType;
import com.perkmanager.perk_manager.model.Perk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PerkTextTest {

    @Test
    void percentageReadsAsPercentOff() {
        assertEquals("10% off", PerkText.benefit(perk(DiscountType.PERCENTAGE, "10.00")));
        assertEquals("12.5% off", PerkText.benefit(perk(DiscountType.PERCENTAGE, "12.50")));
    }

    @Test
    void fixedAmountReadsAsDollarsOff() {
        assertEquals("$25 off", PerkText.benefit(perk(DiscountType.FIXED_AMOUNT, "25.00")));
        assertEquals("$12.50 off", PerkText.benefit(perk(DiscountType.FIXED_AMOUNT, "12.5")));
    }

    @Test
    void pointsRedemptionGroupsThousands() {
        assertEquals("10,000 points", PerkText.benefit(perk(DiscountType.POINTS_REDEMPTION, "10000")));
    }

    @Test
    void freeItemReadsAsFreeWithOrWithoutAValue() {
        assertEquals("Free", PerkText.benefit(perk(DiscountType.FREE_ITEM, null)));
        assertEquals("Free", PerkText.benefit(perk(DiscountType.FREE_ITEM, "1")));
    }

    @Test
    void nothingToHeadlineGivesEmptyText() {
        assertEquals("", PerkText.benefit(perk(DiscountType.OTHER, "5")));
        assertEquals("", PerkText.benefit(perk(DiscountType.PERCENTAGE, null)));
        assertEquals("", PerkText.benefit(perk(null, null)));
    }

    @Test
    void endsSoonOnlyWithinThirtyDaysFromToday() {
        LocalDate today = LocalDate.of(2026, 11, 29);
        assertTrue(PerkText.endsSoon(expiring(today), today));
        assertTrue(PerkText.endsSoon(expiring(today.plusDays(30)), today));
        assertFalse(PerkText.endsSoon(expiring(today.plusDays(31)), today));
        assertFalse(PerkText.endsSoon(expiring(today.minusDays(1)), today));
        assertFalse(PerkText.endsSoon(expiring(null), today));
    }

    private static Perk expiring(LocalDate expiryDate) {
        Perk perk = new Perk();
        perk.setExpiryDate(expiryDate);
        return perk;
    }

    private static Perk perk(DiscountType type, String value) {
        Perk perk = new Perk();
        perk.setDiscountType(type);
        perk.setDiscountValue(value == null ? null : new BigDecimal(value));
        return perk;
    }
}
