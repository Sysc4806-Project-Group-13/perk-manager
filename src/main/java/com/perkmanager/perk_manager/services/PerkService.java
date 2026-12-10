package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.Perk;
import com.perkmanager.perk_manager.model.PerkVote;
import com.perkmanager.perk_manager.view.PerkText;
import com.perkmanager.perk_manager.model.User;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.MembershipRepository;
import com.perkmanager.perk_manager.repository.PerkVoteRepository;
import com.perkmanager.perk_manager.repository.UserRepository;
import com.perkmanager.perk_manager.form.PerkForm;
import com.perkmanager.perk_manager.model.Membership;
import com.perkmanager.perk_manager.model.DiscountType;
import com.perkmanager.perk_manager.search.PerkFilterOptions;
import com.perkmanager.perk_manager.search.PerkSearchCriteria;
import com.perkmanager.perk_manager.search.PerkRelevance;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

import java.math.BigDecimal;

@Service
public class PerkService {

    private final PerkRepository perkRepository;
    private final MembershipRepository membershipRepository;
    private final PerkVoteRepository voteRepository;
    private final UserRepository userRepository;

    public PerkService(
            PerkRepository perkRepository,
            MembershipRepository membershipRepository,
            PerkVoteRepository voteRepository,
            UserRepository userRepository) {

        this.perkRepository = perkRepository;
        this.membershipRepository = membershipRepository;
        this.voteRepository = voteRepository;
        this.userRepository = userRepository;
    }

    // Retrieve perks associated with a membership
    public List<Perk> getPerksByMembership(Long membershipId) {

        // Validate membership ID
        if (membershipId == null || membershipId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid membership ID"
            );
        }

        // Check whether membership exists
        if (!membershipRepository.existsById(membershipId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Membership not found"
            );
        }

        // Retrieve perks belonging to the membership
        return perkRepository.findByMembershipId(membershipId);
    }

    // Retrieve all memberships for the perk creation dropdown.
    public List<Membership> getAllMemberships() {
        return membershipRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Perk> getAllPerks() {
        return perkRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    @Transactional
    public void deletePerk(Long perkId) {
        Perk perk = perkRepository.findById(perkId)
                .orElseThrow(() -> new IllegalArgumentException("That perk does not exist."));
        perkRepository.delete(perk);
    }

    // Create and save a new perk with no recorded author.
    @Transactional
    public Perk createPerk(PerkForm form) {
        return createPerk(form, null);
    }

    // Create and save a new perk, recording which user posted it (null = no author).
    @Transactional
    public Perk createPerk(PerkForm form, Long creatorId) {
        Membership membership = validateAndFindMembership(form);
        Perk perk = new Perk(
                form.getTitle().trim(),
                form.getProductName().trim(),
                form.getDiscountType(),
                membership
        );
        applyForm(perk, form);
        if (creatorId != null) {
            perk.setCreatedBy(userRepository.findById(creatorId)
                    .orElseThrow(() -> new IllegalArgumentException("User not found.")));
        }
        return perkRepository.save(perk);
    }

    @Transactional
    public Perk updatePerk(Long perkId, PerkForm form) {
        Membership membership = validateAndFindMembership(form);
        Perk perk = perkRepository.findById(perkId)
                .orElseThrow(() -> new IllegalArgumentException("That perk does not exist."));
        perk.setTitle(form.getTitle().trim());
        perk.setProductName(form.getProductName().trim());
        perk.setDiscountType(form.getDiscountType());
        perk.setMembership(membership);
        applyForm(perk, form);
        return perk;
    }

    private Membership validateAndFindMembership(PerkForm form) {
        if (form == null) {
            throw new IllegalArgumentException("Perk details are required.");
        }

        String title = form.getTitle() == null ? "" : form.getTitle().trim();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("A perk title is required.");
        }
        if (title.length() > 100) {
            throw new IllegalArgumentException("Perk titles cannot exceed 100 characters.");
        }

        String productName = form.getProductName() == null ? "" : form.getProductName().trim();
        if (productName.isEmpty()) {
            throw new IllegalArgumentException("A product or service is required.");
        }
        if (productName.length() > 100) {
            throw new IllegalArgumentException("Product or service names cannot exceed 100 characters.");
        }

        String description = form.getDescription();
        if (description != null && description.length() > 2000) {
            throw new IllegalArgumentException("Perk descriptions cannot exceed 2,000 characters.");
        }
        String area = form.getGeographicArea();
        if (area != null && area.trim().length() > 100) {
            throw new IllegalArgumentException("Geographic restrictions cannot exceed 100 characters.");
        }

        DiscountType type = form.getDiscountType();
        if (type == null) {
            throw new IllegalArgumentException("Select a discount type.");
        }

        BigDecimal value = form.getDiscountValue();
        if (type != DiscountType.FREE_ITEM) {
            if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Enter a discount value greater than zero.");
            }
        }
        if (value != null) {
            BigDecimal normalizedValue = value.stripTrailingZeros();
            int integerDigits = normalizedValue.precision() - normalizedValue.scale();
            if (normalizedValue.scale() > 2 || integerDigits > 8) {
                throw new IllegalArgumentException("Discount values may have up to 8 digits and 2 decimal places.");
            }
        }

        if (type == DiscountType.PERCENTAGE && value != null
                && value.compareTo(new BigDecimal("100")) > 0) {
            throw new IllegalArgumentException("Percentage discounts cannot exceed 100%.");
        }

        if (type == DiscountType.POINTS_REDEMPTION && value != null
                && value.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Points must be a whole number.");
        }

        if (form.getExpiryDate() != null && form.getExpiryDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Expiry date cannot be in the past.");
        }

        if (form.getMembershipId() == null || form.getMembershipId() <= 0) {
            throw new IllegalArgumentException("Select a valid membership.");
        }

        return membershipRepository.findById(form.getMembershipId())
                .orElseThrow(() -> new IllegalArgumentException("Selected membership does not exist."));
    }

    private void applyForm(Perk perk, PerkForm form) {
        perk.setDescription(normalizeOptionalText(form.getDescription()));
        perk.setDiscountValue(form.getDiscountType() == DiscountType.FREE_ITEM
                ? null : form.getDiscountValue());
        perk.setExpiryDate(form.getExpiryDate());
        perk.setGeographicArea(normalizeOptionalText(form.getGeographicArea()));
    }

    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    // Active perks matching a keyword, optionally limited to an area and to a set of memberships.
    //   keyword: null or blank matches everything (product, title, description, membership name)
    //   area: null or blank means no area filter; otherwise keeps perks with no area limit or that exact area
    //   onlyMembershipIds: null means all memberships; an empty set means no perks at all

    // Original 3-argument search, kept so MembershipController keeps working unchanged
    public List<Perk> searchActivePerks(String keyword, String area, Set<Long> onlyMembershipIds) {
        return searchActivePerks(PerkSearchCriteria.of(keyword, area, onlyMembershipIds));
    }

    // Active perks matching every option that is set in the criteria. Results keep the
    // repository's order: soonest expiry first, perks that never expire last.
    public List<Perk> searchActivePerks(PerkSearchCriteria c){
        LocalDate today = LocalDate.now();

        // Step 1: the database does the text search (and removes expired perks)
        LocalDate earliest = c.includeExpired() ? LocalDate.of(1900, 1, 1) : today;
        // The database matches the first word; any other words are checked below
        List<String> terms = PerkRelevance.terms(c.keyword());
        String first = terms.isEmpty() ? "" : terms.get(0);
        List<Perk> candidates = c.productOnly()
                ? perkRepository.searchActiveByProduct(first, earliest)
                : perkRepository.searchActive(first, earliest);

        // Latest expiry date allowed by "expires within N days" (null = no limit)
        LocalDate cutoff = c.expiringWithinDays() == null ? null : today.plusDays(c.expiringWithinDays());

        // Step 2: each remaining option narrows the list further
        return candidates.stream()
                // keeps perks with no area limit, or limited to the chosen area
                .filter(p -> terms.stream().skip(1)
                        .allMatch(t -> PerkRelevance.matches(p, t, c.productOnly())))
                .filter(p -> c.area().isEmpty()
                    || p.getGeographicArea() == null
                    || p.getGeographicArea().equalsIgnoreCase(c.area()))
                .filter(p -> c.membershipId() == null
                    || c.membershipId().equals(p.getMembership().getId()))
                .filter(p -> c.discountType() == null
                    || p.getDiscountType() == c.discountType())
                // perks that never expire (null date) don't count as "expiring soon"
                //replaces old cutoff filter, so already expired perks don't count as "expiring within 30 days"
                .filter(p -> cutoff == null
                        || (p.getExpiryDate() != null
                        && !p.getExpiryDate().isBefore(today)
                        && !p.getExpiryDate().isAfter(cutoff)))
                .filter(p -> c.onlyMembershipIds() == null
                    || c.onlyMembershipIds().contains(p.getMembership().getId()))
                .filter(p -> c.product().isEmpty()
                        || p.getProductName().equalsIgnoreCase(c.product()))
                // never-expiring perks are valid on any date
                .filter(p -> c.expiresFrom() == null
                        || p.getExpiryDate() == null
                        || !p.getExpiryDate().isBefore(c.expiresFrom()))
                // never-expiring perks don't "expire by" any date
                .filter(p -> c.expiresBy() == null
                        || (p.getExpiryDate() != null && !p.getExpiryDate().isAfter(c.expiresBy())))
                // false sorts before true, so active perks come first
                .sorted(Comparator.comparing((Perk p) -> PerkText.isExpired(p, today)))
                .toList();
    }

    // Choices for the page's dropdowns and autocomplete
    @Transactional(readOnly = true)
    public PerkFilterOptions filterOptions() {
        return filterOptions(false);
    }

    // dropdowns can include values found only on expired perks
    @Transactional(readOnly = true)
    public PerkFilterOptions filterOptions(boolean includeExpired) {
        LocalDate earliest = includeExpired ? LocalDate.of(1900, 1, 1) : LocalDate.now();
        return new PerkFilterOptions(
                membershipRepository.findAllByOrderByNameAsc(),
                perkRepository.findActiveAreas(earliest),
                perkRepository.findActiveProductNames(earliest)
        );
    }

    @Transactional
    public void castVote(Long userId, Long perkId, Short value) {
        if (userId == null || perkId == null || perkId <= 0 || value == null || (value != 1 && value != -1)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose an upvote or downvote.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Perk perk = perkRepository.findById(perkId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Perk not found."));
        voteRepository.findByUserIdAndPerkId(userId, perkId).ifPresentOrElse(
                existing -> {
                    if (existing.getValue() == value) voteRepository.delete(existing);
                    else existing.setValue(value);
                },
                () -> voteRepository.save(new PerkVote(user, perk, value)));
    }

    @Transactional
    public void removeVote(Long userId, Long perkId) {
        if (userId == null || perkId == null || perkId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid vote request.");
        }
        voteRepository.findByUserIdAndPerkId(userId, perkId).ifPresent(voteRepository::delete);
    }

    @Transactional(readOnly = true)
    public List<PerkVote> votesForPerks(List<Long> perkIds) {
        return perkIds.isEmpty() ? List.of() : voteRepository.findByPerkIdIn(perkIds);
    }

    // Active perks with a positive score, highest first
    @Transactional(readOnly = true)
    public List<PopularPerk> popularPerks(int limit) {
        // Step 1: active perks only, soonest expiry first
        List<Perk> active = searchActivePerks(PerkSearchCriteria.of("", null, null));

        // Step 2: add up the votes for each perk
        Map<Long, Integer> scores = votesForPerks(active.stream().map(Perk::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(v -> v.getPerk().getId(),
                        Collectors.summingInt(v -> v.getValue())));

        // Step 3: rank them (the sort is stable, so ties keep soonest-expiry order)
        return active.stream()
                .map(p -> new PopularPerk(p, scores.getOrDefault(p.getId(), 0)))
                .filter(item -> item.score() > 0)
                .sorted(Comparator.comparingInt(PopularPerk::score).reversed())
                .limit(limit)
                .toList();
    }

    // Active perks, most recently posted first (IDs increase with each new perk)
    @Transactional(readOnly = true)
    public List<Perk> recentPerks(int limit) {
        return searchActivePerks(PerkSearchCriteria.of("", null, null)).stream()
                .sorted(Comparator.comparing(Perk::getId, Comparator.reverseOrder()))
                .limit(limit)
                .toList();
    }
}
