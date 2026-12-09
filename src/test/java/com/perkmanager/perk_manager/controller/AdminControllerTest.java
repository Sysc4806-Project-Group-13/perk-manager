package com.perkmanager.perk_manager.controller;

import com.perkmanager.perk_manager.form.PerkForm;
import com.perkmanager.perk_manager.model.DiscountType;
import com.perkmanager.perk_manager.services.*;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminControllerTest {
    private UserService users;
    private MembershipService memberships;
    private PerkService perks;
    private PerkReportService reports;
    private AdminController controller;
    private MockHttpServletRequest request;

    // Mock the controller's service dependencies and use an admin session by default.
    @BeforeEach void setUp() {
        users = mock(UserService.class);
        memberships = mock(MembershipService.class);
        perks = mock(PerkService.class);
        reports = mock(PerkReportService.class);
        controller = new AdminController(users, memberships, perks, reports);
        request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AuthController.SESSION_USER_ID, 5L);
        request.setSession(session);
        when(users.isAdmin(5L)).thenReturn(true);
        when(users.listUserSummaries()).thenReturn(List.of());
        when(memberships.getAllMemberships()).thenReturn(List.of());
        when(perks.getAllPerks()).thenReturn(List.of());
        when(reports.reportedPerks()).thenReturn(List.of());
    }

    // Protected admin routes reject both anonymous requests and regular signed-in users.
    @Test void everyAdminPageAndActionRejectsUnauthenticatedOrNonAdminRequests() {
        request.getSession().invalidate();
        assertThrows(ResponseStatusException.class, () -> controller.dashboard(request, new ExtendedModelMap()));
        request.setSession(new MockHttpSession());
        request.getSession().setAttribute(AuthController.SESSION_USER_ID, 5L);
        when(users.isAdmin(5L)).thenReturn(false);
        assertThrows(ResponseStatusException.class,
                () -> controller.createMembership("x", null, request, new RedirectAttributesModelMap()));
        verifyNoInteractions(memberships, perks, reports);
    }

    // The dashboard model supplies account, catalog, and report data to the admin page.
    @Test void dashboardShowsUserContentAndReportsForAdmin() {
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("admin", controller.dashboard(request, model));
        assertTrue(model.containsAttribute("users"));
        assertTrue(model.containsAttribute("memberships"));
        assertTrue(model.containsAttribute("perks"));
        assertTrue(model.containsAttribute("reportedPerks"));
        assertEquals(5L, model.get("currentAdminId"));
    }

    // Admins can change other users' roles, but the current admin cannot demote themself.
    @Test void promotionAndDemotionCallUserManagementAndPreventSelfDemotion() {
        var flash = new RedirectAttributesModelMap();
        assertEquals("redirect:/admin", controller.promoteUser(8L, request, flash));
        verify(users).setAdminStatus(8L, true);
        assertEquals("redirect:/admin", controller.demoteUser(8L, request, flash));
        verify(users).setAdminStatus(8L, false);
        controller.demoteUser(5L, request, flash);
        verify(users, never()).setAdminStatus(5L, false);
    }

    // Membership create/edit/delete and perk edit/delete actions delegate to their services.
    @Test void adminCanManageMembershipsAndPerks() {
        var flash = new RedirectAttributesModelMap();
        assertEquals("redirect:/admin#memberships", controller.createMembership(" Gold ", "desc", request, flash));
        assertEquals("redirect:/admin#memberships", controller.updateMembership(3L, "Gold+", "new", request, flash));
        assertEquals("redirect:/admin#memberships", controller.deleteMembership(3L, request, flash));
        verify(memberships).createMembership(" Gold ", "desc");
        verify(memberships).updateMembership(3L, "Gold+", "new");
        verify(memberships).deleteMembership(3L);

        PerkForm form = new PerkForm();
        form.setTitle("Deal");
        form.setProductName("Product");
        form.setDiscountType(DiscountType.PERCENTAGE);
        form.setDiscountValue(new BigDecimal("15"));
        form.setMembershipId(3L);
        assertEquals("redirect:/admin#perks", controller.updatePerk(4L, form, request, flash));
        assertEquals("redirect:/admin#perks", controller.deletePerk(4L, request, flash));
        verify(perks).updatePerk(4L, form);
        verify(perks).deletePerk(4L);
    }

    // The report detail page needs the perk, individual reports, and grouped reason counts.
    @Test void adminCanViewReportBreakdown() {
        ExtendedModelMap model = new ExtendedModelMap();
        assertEquals("admin-perk-reports", controller.perkReports(7L, request, model));
        verify(reports).findPerk(7L);
        verify(reports).reportsForPerk(7L);
        verify(reports).reasonCountsForPerk(7L);
    }
}
