package com.perkmanager.perk_manager.controller;

import com.perkmanager.perk_manager.model.User;
import com.perkmanager.perk_manager.model.Perk;
import com.perkmanager.perk_manager.model.PerkVote;
import com.perkmanager.perk_manager.services.PerkService;
import com.perkmanager.perk_manager.services.UserService;
import com.perkmanager.perk_manager.services.PerkReportService;
import com.perkmanager.perk_manager.model.PerkReportReason;
import com.perkmanager.perk_manager.services.ContributorBadge;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

// The logged-in user's profile: their memberships and the perks those memberships unlock
@Controller
public class ProfileController {

    private final UserService userService;
    private final PerkService perkService;
    private final PerkReportService perkReportService;

    @Autowired
    public ProfileController(UserService userService, PerkService perkService,
                             PerkReportService perkReportService) {
        this.userService = userService;
        this.perkService = perkService;
        this.perkReportService = perkReportService;
    }

    public ProfileController(UserService userService, PerkService perkService) {
        this(userService, perkService, null);
    }

    @GetMapping("/profile")
    public String profile(HttpServletRequest request, Model model) {
        Long userId = AuthController.currentUserId(request);
        if (userId == null) {
            return "redirect:/login";
        }
        Optional<User> user = userService.findById(userId);
        if (user.isEmpty()) { // account was deleted while the session was still alive
            request.getSession().invalidate();
            return "redirect:/login";
        }
        model.addAttribute("profileName", user.get().getUsername());
        model.addAttribute("profileIsAdmin", user.get().isAdmin());
        long reputation = userService.reputationOf(userId);
        model.addAttribute("reputation", reputation);
        model.addAttribute("badge", ContributorBadge.forReputation(reputation));
        model.addAttribute("postedPerks", userService.postedPerksOf(userId));
        model.addAttribute("memberships", userService.membershipsOf(userId));
        model.addAttribute("availableMemberships", userService.membershipsNotOwnedBy(userId));
        var perks = userService.perksForUser(userId);
        var reportedPerkIds = perkReportService == null ? java.util.Set.<Long>of()
                : perkReportService.reportedPerkIds(userId, perks.stream().map(Perk::getId).toList());
        var votes = perkService.votesForPerks(perks.stream().map(Perk::getId).toList());
        var perkRows = perks.stream().map(perk -> {
            int score = 0;
            Short myVote = null;
            for (PerkVote vote : votes) {
                if (vote.getPerk().getId().equals(perk.getId())) {
                    score += vote.getValue();
                    if (java.util.Objects.equals(vote.getUser().getId(), userId)) myVote = vote.getValue();
                }
            }
            return new PerkController.PerkRow(perk, true, score, myVote,
                    reportedPerkIds.contains(perk.getId()));
        }).toList();
        model.addAttribute("perkRows", perkRows);
        model.addAttribute("loggedIn", true);
        model.addAttribute("reportReasons", PerkReportReason.values());
        model.addAttribute("reportSource", "profile");
        model.addAttribute("activeNav", "profile");
        return "profile";
    }

    @PostMapping("/profile/memberships")
    public String addMembership(@RequestParam Long membershipId,
                                HttpServletRequest request,
                                RedirectAttributes redirectAttributes) {
        Long userId = AuthController.currentUserId(request);
        if (userId == null) {
            return "redirect:/login";
        }
        try {
            userService.addMembership(userId, membershipId);
            redirectAttributes.addFlashAttribute("message", "Membership added to your profile.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/profile";
    }

    @PostMapping("/profile/memberships/{membershipId}/remove")
    public String removeMembership(@PathVariable Long membershipId,
                                   HttpServletRequest request,
                                   RedirectAttributes redirectAttributes) {
        Long userId = AuthController.currentUserId(request);
        if (userId == null) {
            return "redirect:/login";
        }
        try {
            userService.removeMembership(userId, membershipId);
            redirectAttributes.addFlashAttribute("message", "Membership removed from your profile.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/profile";
    }

}
