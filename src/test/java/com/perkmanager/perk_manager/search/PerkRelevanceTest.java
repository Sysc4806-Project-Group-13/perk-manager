package com.perkmanager.perk_manager.search;

import com.perkmanager.perk_manager.model.*;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class PerkRelevanceTest {

    @Test
    void productMatchOutranksDescriptionMatch() {
        Membership visa = new Membership("Visa", null);
        Perk byProduct = new Perk("Deal", "Hotel", DiscountType.OTHER, visa);
        Perk byDescription = new Perk("Deal", "Coffee", DiscountType.OTHER, visa);
        byDescription.setDescription("Near your hotel");

        assertTrue(PerkRelevance.score(byProduct, "hotel")
                > PerkRelevance.score(byDescription, "hotel"));
    }
}
