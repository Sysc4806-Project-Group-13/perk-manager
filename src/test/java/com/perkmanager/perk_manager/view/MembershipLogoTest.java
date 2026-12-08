package com.perkmanager.perk_manager.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class MembershipLogoTest {

    @Test
    void seededMembershipsHaveBundledLogos() {
        assertEquals("/assets/visa.svg", MembershipLogo.path("Visa"));
        assertEquals("/assets/scene-plus.svg", MembershipLogo.path("Scene+"));
        assertNotNull(MembershipLogo.path("Air Miles"));
        assertNotNull(MembershipLogo.path("CAA"));
        assertNotNull(MembershipLogo.path("Costco"));
    }

    @Test
    void unknownMembershipHasNoLogo() {
        assertNull(MembershipLogo.path("Aeroplan"));
        assertNull(MembershipLogo.path(null));
    }
}
