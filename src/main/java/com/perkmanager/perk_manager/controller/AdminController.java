package com.perkmanager.perk_manager.controller;

import com.perkmanager.perk_manager.services.MembershipService;
import com.perkmanager.perk_manager.services.PerkService;
import com.perkmanager.perk_manager.services.UserService;
import com.perkmanager.perk_manager.services.PerkReportService;
import com.perkmanager.perk_manager.form.PerkForm;
import com.perkmanager.perk_manager.model.DiscountType;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AdminController {

    private final UserService userService;
    private final MembershipService membershipService;
    private final PerkService perkService;
    private final PerkReportService perkReportService;

    public AdminController(UserService userService,
                           MembershipService membershipService,
                           PerkService perkService,
                           PerkReportService perkReportService) {
        this.userService = userService;
        this.membershipService = membershipService;
        this.perkService = perkService;
        this.perkReportService = perkReportService;
    }

    @GetMapping("/admin")
    public String dashboard(HttpServletRequest request, Model model) {
        Long adminId = requireAdmin(request);
        model.addAttribute("users", userService.listUserSummaries());
        model.addAttribute("memberships", membershipService.getAllMemberships());
        model.addAttribute("perks", perkService.getAllPerks());
        model.addAttribute("reportedPerks", perkReportService.reportedPerks());
        model.addAttribute("discountTypes", DiscountType.values());
        model.addAttribute("currentAdminId", adminId);
        model.addAttribute("activeNav", "admin");
        return "admin";
    }

    @GetMapping("/admin/reports/perks/{perkId}")
    public String perkReports(@PathVariable Long perkId,
                              HttpServletRequest request,
                              Model model) {
        requireAdmin(request);
        model.addAttribute("perk", perkReportService.findPerk(perkId));
        model.addAttribute("reports", perkReportService.reportsForPerk(perkId));
        model.addAttribute("reasonCounts", perkReportService.reasonCountsForPerk(perkId));
        model.addAttribute("activeNav", "admin");
        return "admin-perk-reports";
    }

    @PostMapping("/admin/reports/{reportId}/dismiss")
    public String dismissReport(@PathVariable Long reportId,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes) {
        Long adminId = requireAdmin(request);
        try {
            Long perkId = perkReportService.dismissReport(reportId, adminId);
            redirectAttributes.addFlashAttribute("message", "Report dismissed and retained in the review history.");
            return "redirect:/admin/reports/perks/" + perkId;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/admin#reports";
        }
    }

    @PostMapping("/admin/users/{userId}/promote")
    public String promoteUser(@PathVariable Long userId,
                              HttpServletRequest request,
                              RedirectAttributes redirectAttributes) {
        requireAdmin(request);
        try {
            userService.setAdminStatus(userId, true);
            redirectAttributes.addFlashAttribute("message", "User promoted to administrator.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/users/{userId}/demote")
    public String demoteUser(@PathVariable Long userId,
                             HttpServletRequest request,
                             RedirectAttributes redirectAttributes) {
        Long actorId = requireAdmin(request);
        if (actorId.equals(userId)) {
            redirectAttributes.addFlashAttribute("error", "You cannot remove your own administrator status.");
            return "redirect:/admin";
        }
        try {
            userService.setAdminStatus(userId, false);
            redirectAttributes.addFlashAttribute("message", "Administrator status removed from user.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin";
    }

    @PostMapping("/admin/memberships")
    public String createMembership(@RequestParam String name,
                                   @RequestParam(required = false) String description,
                                   HttpServletRequest request,
                                   RedirectAttributes redirectAttributes) {
        requireAdmin(request);
        try {
            membershipService.createMembership(name, description);
            redirectAttributes.addFlashAttribute("message", "Membership added.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin#memberships";
    }

    @PostMapping("/admin/memberships/{membershipId}")
    public String updateMembership(@PathVariable Long membershipId,
                                   @RequestParam String name,
                                   @RequestParam(required = false) String description,
                                   HttpServletRequest request,
                                   RedirectAttributes redirectAttributes) {
        requireAdmin(request);
        try {
            membershipService.updateMembership(membershipId, name, description);
            redirectAttributes.addFlashAttribute("message", "Membership updated.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin#memberships";
    }

    @PostMapping("/admin/memberships/{membershipId}/delete")
    public String deleteMembership(@PathVariable Long membershipId,
                                   HttpServletRequest request,
                                   RedirectAttributes redirectAttributes) {
        requireAdmin(request);
        try {
            membershipService.deleteMembership(membershipId);
            redirectAttributes.addFlashAttribute("message",
                    "Membership removed, along with its perks and users' saved membership links.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin#memberships";
    }

    @PostMapping("/admin/perks/{perkId}/delete")
    public String deletePerk(@PathVariable Long perkId,
                             HttpServletRequest request,
                             RedirectAttributes redirectAttributes) {
        requireAdmin(request);
        try {
            perkService.deletePerk(perkId);
            redirectAttributes.addFlashAttribute("message", "Perk removed.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin#perks";
    }

    @PostMapping("/admin/perks/{perkId}")
    public String updatePerk(@PathVariable Long perkId,
                             @ModelAttribute PerkForm form,
                             HttpServletRequest request,
                             RedirectAttributes redirectAttributes) {
        requireAdmin(request);
        try {
            perkService.updatePerk(perkId, form);
            redirectAttributes.addFlashAttribute("message", "Perk updated.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin#perks";
    }

    private Long requireAdmin(HttpServletRequest request) {
        Long userId = AuthController.currentUserId(request);
        if (userId == null || !userService.isAdmin(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator access required.");
        }
        return userId;
    }
}
