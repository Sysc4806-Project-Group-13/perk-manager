package com.perkmanager.perk_manager.controller;

import com.perkmanager.perk_manager.model.Perk;
import com.perkmanager.perk_manager.model.PerkVote;
import com.perkmanager.perk_manager.services.PerkService;
import com.perkmanager.perk_manager.services.UserService;
import com.perkmanager.perk_manager.form.PerkForm;
import com.perkmanager.perk_manager.model.DiscountType;
import com.perkmanager.perk_manager.model.PerkReportReason;
import com.perkmanager.perk_manager.search.PerkSearchCriteria;
import com.perkmanager.perk_manager.services.PerkReportService;
import com.perkmanager.perk_manager.view.MembershipLogo;
import com.perkmanager.perk_manager.view.PerkText;
import com.perkmanager.perk_manager.search.PerkRelevance;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;

import java.time.format.DateTimeParseException;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.Locale;
import java.util.Comparator;
import java.net.URI;

// Perks: an HTML search page (/perks) and a JSON endpoint (/api/perks)
@Controller
public class PerkController {

    private final PerkService perkService;
    private final UserService userService;
    private final PerkReportService perkReportService;

    // Sort options for the perks page: "expiry" (soonest expiry first, the default) or "votes" (highest score first)
    public static final String SORT_EXPIRY = "expiry";
    public static final String SORT_VOTES = "votes";
    public static final String SORT_NEWEST = "newest";
    public static final String SORT_RELEVANCE = "relevance";

    @Autowired
    public PerkController(PerkService perkService, UserService userService,
                          PerkReportService perkReportService) {
        this.perkService = perkService;
        this.userService = userService;
        this.perkReportService = perkReportService;
    }

    // Keeps direct controller tests that don't cover reporting lightweight.
    public PerkController(PerkService perkService, UserService userService) {
        this(perkService, userService, null);
    }

    // ---------- JSON API ----------

    // GET /api/perks?membershipId=1
    @GetMapping("/api/perks")
    @ResponseBody
    public List<Perk> getPerksByMembership(@RequestParam Long membershipId) {
        return perkService.getPerksByMembership(membershipId);
    }

    // Display the perk creation form.
    @GetMapping("/perks/new")
    public String newPerk(
            HttpServletRequest request,
            Model model) {

        // Only logged-in users can create perks.
        if (AuthController.currentUserId(request) == null) {
            return "redirect:/login";
        }

        model.addAttribute("perkForm", new PerkForm());

        model.addAttribute(
                "memberships",
                perkService.getAllMemberships());

        model.addAttribute(
                "discountTypes",
                DiscountType.values());

        model.addAttribute("activeNav", "perks");

        return "perk-form";
    }

    // Receive and process a new perk submission.
    @PostMapping("/perks")
    public String createPerk(
            @Valid @ModelAttribute("perkForm") PerkForm form,
            BindingResult bindingResult,
            HttpServletRequest request,
            Model model,
            RedirectAttributes redirectAttributes) {

        // Require authentication.
        Long userId = AuthController.currentUserId(request);
        if (userId == null) {
            return "redirect:/login";
        }

        // Free items do not require a numeric discount value.
        if (form.getDiscountType() == DiscountType.FREE_ITEM) {
            form.setDiscountValue(null);
        }

        // Validate percentage discounts.
        if (form.getDiscountType() == DiscountType.PERCENTAGE
                && form.getDiscountValue() != null
                && form.getDiscountValue().compareTo(
                new java.math.BigDecimal("100")) > 0) {

            bindingResult.rejectValue(
                    "discountValue",
                    "invalid",
                    "Percentage discounts cannot exceed 100%."
            );
        }

        // Return to the form if validation fails.
        if (bindingResult.hasErrors()) {
            model.addAttribute(
                    "memberships",
                    perkService.getAllMemberships());

            model.addAttribute(
                    "discountTypes",
                    DiscountType.values());

            model.addAttribute("activeNav", "perks");

            return "perk-form";
        }

        try {
            perkService.createPerk(form, userId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Your perk has been successfully posted!");

            return "redirect:/perks";

        } catch (IllegalArgumentException e) {

            bindingResult.reject("perk.error", e.getMessage());

            model.addAttribute(
                    "memberships",
                    perkService.getAllMemberships());

            model.addAttribute(
                    "discountTypes",
                    DiscountType.values());

            model.addAttribute("activeNav", "perks");

            return "perk-form";
        }
    }

    // ---------- HTML page ----------

    // The page without a sort choice: sorted by expiry (keeps older callers and tests working)
    // 9 argument method adds SORT_EXPIRY and calls the 10 argument one
    public String perks(String q, boolean productOnly, String area, Long membershipId,
                        String discountType, Integer expiring, boolean mine,
                        HttpServletRequest request, Model model) {
        return perks(q, productOnly, area, membershipId, discountType, expiring, mine,
                SORT_EXPIRY, request, model);
    }

    // 10 argument adds null for product, expiresFrom, and expiresBy and calls the GetMapping one
    public String perks(String q, boolean productOnly, String area, Long membershipId,
                        String discountType, Integer expiring, boolean mine, String sort,
                        HttpServletRequest request, Model model) {
        return perks(q, productOnly, area, membershipId, discountType, expiring, mine, sort,
                null, null, null, false, request, model);
    }

    // GET /perks : search active perks by product/keyword and narrow them with filters.
    // Visitors can search; logged-in users also get matches flagged and an "only my memberships" filter.
    // sort=expiry (default) keeps the soonest expiry first, sort=votes puts the highest vote score first.
    @GetMapping("/perks")
    public String perks(@RequestParam(required = false) String q,
                        @RequestParam(defaultValue = "false") boolean productOnly,
                        @RequestParam(required = false) String area,
                        @RequestParam(required = false) Long membershipId,
                        @RequestParam(required = false) String discountType,
                        @RequestParam(required = false) Integer expiring,
                        @RequestParam(defaultValue = "false") boolean mine,
                        @RequestParam(defaultValue = "") String sort,
                        @RequestParam(required = false) String product,
                        @RequestParam(required = false) String expiresFrom,
                        @RequestParam(required = false) String expiresBy,
                        @RequestParam(defaultValue = "false") boolean includeExpired,
                        HttpServletRequest request,
                        Model model) {

        Long userId = AuthController.currentUserId(request);
        boolean loggedIn = userId != null;
        Set<Long> myIds = loggedIn ? userService.membershipIdsForUser(userId) : Set.of();
        // Essentially a toggle
        boolean onlyMine = mine && loggedIn;

        // Raw request values -> one criteria object (it trims and normalizes them)
        PerkSearchCriteria criteria = new PerkSearchCriteria(q, productOnly, area, membershipId,
                parseDiscountType(discountType), expiring, onlyMine ? myIds : null,
                product, parseDate(expiresFrom), parseDate(expiresBy), includeExpired);

        // No explicit choice: best match when searching, otherwise soonest expiry
        // if a sort is picked, use it
        // if no sort is picked, and no search text, sort by expiry
        // if no sort is picked, and there is search text, sort by relevance
        String effectiveSort = !sort.isBlank() ? sort
                : criteria.keyword().isEmpty() ? SORT_EXPIRY : SORT_RELEVANCE;

        List<Perk> perks = perkService.searchActivePerks(criteria);
        Set<Long> perkIds = perks.stream().map(Perk::getId).collect(java.util.stream.Collectors.toSet());
        Set<Long> reportedPerkIds = loggedIn && perkReportService != null
                ? perkReportService.reportedPerkIds(userId, perkIds) : Set.of();
        var votes = perkService.votesForPerks(perks.stream().map(Perk::getId).toList());
        List<PerkRow> rows = perks.stream().map(p -> {
            int score = 0;
            Short myVote = null;
            for (PerkVote vote : votes) {
                if (vote.getPerk().getId().equals(p.getId())) {
                    score += vote.getValue();
                    if (loggedIn && java.util.Objects.equals(vote.getUser().getId(), userId)) myVote = vote.getValue();
                }
            }
            return new PerkRow(p, myIds.contains(p.getMembership().getId()), score, myVote,
                    reportedPerkIds.contains(p.getId()));
        }).toList();

        // The search already returns soonest expiry first. For votes, highest score first;
        // the sort is stable, so ties keep the soonest-expiry order.
        boolean byVotes = SORT_VOTES.equals(effectiveSort);
        if (byVotes) {
            rows = rows.stream()
                    .sorted(Comparator.comparing(PerkRow::isExpired)
                            .thenComparing(Comparator.comparingInt(PerkRow::getVoteScore).reversed()))
                    .toList();
        }

        boolean byNewest = SORT_NEWEST.equals(effectiveSort);
        if (byNewest) {
            // active perks first, then highest ID first
            rows = rows.stream()
                    .sorted(Comparator.comparing(PerkRow::isExpired)
                            .thenComparing(r -> r.getPerk().getId(), Comparator.reverseOrder()))
                    .toList();
        }

        // sort by relevance if it is the chosen sort, and if there is search text
        boolean byRelevance = SORT_RELEVANCE.equals(effectiveSort) && !criteria.keyword().isEmpty();
        if (byRelevance) {
            // stable sort: ties keep soonest-expiry order
            rows = rows.stream()
                    .sorted(Comparator.comparing(PerkRow::isExpired)
                            .thenComparing(Comparator.comparingInt((PerkRow r) ->
                                    PerkRelevance.score(r.getPerk(), criteria.keyword())).reversed()))
                    .toList();
        }

        // Echo the chosen values back so the form keeps showing them
        model.addAttribute("rows", rows);
        model.addAttribute("sort", byVotes ? SORT_VOTES :  byNewest ? SORT_NEWEST : byRelevance ? SORT_RELEVANCE : SORT_EXPIRY);
        model.addAttribute("sortChoice", sort);
        model.addAttribute("q", criteria.keyword());
        model.addAttribute("productOnly", productOnly);
        model.addAttribute("area", criteria.area());
        model.addAttribute("membershipId", membershipId);
        model.addAttribute("discountType", criteria.discountType());
        model.addAttribute("expiring", criteria.expiringWithinDays());
        model.addAttribute("mine", onlyMine);
        model.addAttribute("loggedIn", loggedIn);
        model.addAttribute("reportedPerkIds", reportedPerkIds);
        model.addAttribute("reportReasons", PerkReportReason.values());
        model.addAttribute("reportSource", "perks");
        model.addAttribute("filtersActive", criteria.hasFilters());
        // Dropdown contents
        model.addAttribute("options", includeExpired
                ? perkService.filterOptions(true) : perkService.filterOptions());
        model.addAttribute("includeExpired", includeExpired);
        model.addAttribute("discountTypes", DiscountType.values());

        model.addAttribute("activeNav", "perks");
        return "perks";
    }

    // A blank or badly formed date is ignored instead of causing an error
    private static LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // A bad benefit type (e.g. typed into the URL) is ignored instead of causing an error
    private static DiscountType parseDiscountType(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return DiscountType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // "/perks" plus the search settings of the page the request came from, if it was /perks
    // essentially reads the page you came from and reuses its search settings
    private static String perksUrl(HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer == null) return "/perks";
        try {
            URI uri = URI.create(referer);
            String path = uri.getPath();
            String query = uri.getRawQuery();
            if (path != null && path.endsWith("/perks") && query != null) {
                return "/perks?" + query;
            }
        } catch (IllegalArgumentException e) {
            // badly formed header: fall back to the plain page
        }
        return "/perks";
    }

    @PostMapping("/perks/{perkId}/vote")
    public String vote(@PathVariable Long perkId, @RequestParam Short value, HttpServletRequest request) {
        Long userId = AuthController.currentUserId(request);
        if (userId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Log in to vote.");
        perkService.castVote(userId, perkId, value);
        return "redirect:" + perksUrl(request);
    }

    @PostMapping("/perks/{perkId}/vote/remove")
    public String removeVote(@PathVariable Long perkId, HttpServletRequest request) {
        Long userId = AuthController.currentUserId(request);
        if (userId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Log in to vote.");
        perkService.removeVote(userId, perkId);
        return "redirect:" + perksUrl(request);
    }

    @PostMapping("/perks/{perkId}/report")
    public String reportPerk(@PathVariable Long perkId,
                             @RequestParam PerkReportReason reason,
                             @RequestParam(required = false) String comment,
                             @RequestParam(defaultValue = "perks") String source,
                             HttpServletRequest request,
                             RedirectAttributes redirectAttributes) {
        String redirectPath = switch (source) {
            case "profile" -> "/profile";
            case "memberships" -> "/memberships";
            default -> "/perks";
        };
        Long userId = AuthController.currentUserId(request);
        if (userId == null) {
            redirectAttributes.addFlashAttribute("error", "Log in to report a perk.");
            return "redirect:/login";
        }
        try {
            if (perkReportService == null) {
                throw new IllegalStateException("Perk reporting is not available.");
            }
            perkReportService.reportPerk(userId, perkId, reason, comment);
            redirectAttributes.addFlashAttribute(
                    redirectPath.equals("/perks") ? "successMessage" : "message",
                    "Your report has been submitted.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + (redirectPath.equals("/perks") ? perksUrl(request) : redirectPath);
    }

    // One row on the page: a perk, and whether it belongs to one of the viewer's memberships
    public static class PerkRow {
        private final Perk perk;
        private final boolean matchesProfile;
        private final int voteScore;
        private final Short myVote;
        private final boolean reportedByUser;


        public PerkRow(Perk perk, boolean matchesProfile, int voteScore, Short myVote) {
            this(perk, matchesProfile, voteScore, myVote, false);
        }

        public PerkRow(Perk perk, boolean matchesProfile, int voteScore, Short myVote,
                       boolean reportedByUser) {
            this.perk = perk;
            this.matchesProfile = matchesProfile;
            this.voteScore = voteScore;
            this.myVote = myVote;
            this.reportedByUser = reportedByUser;
        }

        public Perk getPerk() { return perk; }
        public String getBenefit() { return PerkText.benefit(perk); }
        public boolean isEndingSoon() { return PerkText.endsSoon(perk, LocalDate.now()); }
        public String getLogoPath() { return MembershipLogo.path(perk.getMembership().getName()); }
        public boolean isMatchesProfile() { return matchesProfile; }
        public int getVoteScore() { return voteScore; }
        public Short getMyVote() { return myVote; }
        public boolean isReportedByUser() { return reportedByUser; }
        public boolean isExpired() { return PerkText.isExpired(perk, LocalDate.now()); }
    }
}
