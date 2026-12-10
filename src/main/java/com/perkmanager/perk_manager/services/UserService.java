package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.Membership;
import com.perkmanager.perk_manager.model.Perk;
import com.perkmanager.perk_manager.model.User;
import com.perkmanager.perk_manager.repository.MembershipRepository;
import com.perkmanager.perk_manager.repository.PerkRepository;
import com.perkmanager.perk_manager.repository.UserRepository;
import com.perkmanager.perk_manager.utility.PasswordHasher;
import com.perkmanager.perk_manager.repository.PerkVoteRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Sort;
import com.perkmanager.perk_manager.model.PerkVote;
import java.util.HashMap;
import java.util.Map;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// Accounts, login checks and profile memberships
@Service
public class UserService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-z0-9._-]{3,50}$");
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_LENGTH = 100;

    private final UserRepository userRepository;
    private final MembershipRepository membershipRepository;
    private final PerkRepository perkRepository;
    private final PerkVoteRepository voteRepository;

    public UserService(UserRepository userRepository, MembershipRepository membershipRepository,
                       PerkRepository perkRepository, PerkVoteRepository voteRepository) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.perkRepository = perkRepository;
        this.voteRepository = voteRepository;
    }

    // Reputation = upvotes minus downvotes on the perks this user posted.
    @Transactional(readOnly = true)
    public long reputationOf(Long userId) {
        return userId == null ? 0 : voteRepository.reputationOf(userId);
    }

    // The perks this user has posted, newest first, each with its total vote score
    @Transactional(readOnly = true)
    public List<PostedPerkSummary> postedPerksOf(Long userId) {
        List<Perk> perks = perkRepository.findByCreatedByIdOrderByIdDesc(userId);
        if (perks.isEmpty()) {
            return List.of();
        }
        List<Long> perkIds = perks.stream().map(Perk::getId).toList();
        Map<Long, Long> scores = new HashMap<>();
        for (PerkVote vote : voteRepository.findByPerkIdIn(perkIds)) {
            scores.merge(vote.getPerk().getId(), (long) vote.getValue(), Long::sum);
        }
        return perks.stream()
                .map(p -> new PostedPerkSummary(p.getId(), p.getTitle(),
                        p.getMembership().getName(), scores.getOrDefault(p.getId(), 0L)))
                .toList();
    }

    // ---------- Accounts ----------

    // Creates an account. Throws IllegalArgumentException with a user-friendly message on bad input.
    @Transactional
    public User register(String username, String password, String confirmPassword) {
        String name = normalize(username);
        if (name == null || !USERNAME_PATTERN.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters: letters, numbers, dot, dash or underscore.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Password must be at most " + MAX_PASSWORD_LENGTH + " characters.");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
        if (userRepository.existsByUsername(name)) {
            throw new IllegalArgumentException("That username is already taken.");
        }
        try {
            return userRepository.saveAndFlush(new User(name, PasswordHasher.hash(password)));
        } catch (DataIntegrityViolationException e) {
            // Two people registered the same name at the same moment; the database UNIQUE rule caught it
            throw new IllegalArgumentException("That username is already taken.");
        }
    }

    // Returns the user if the credentials are right, otherwise empty (never says which part was wrong)
    @Transactional
    public Optional<User> authenticate(String username, String password) {
        String name = normalize(username);
        if (name == null || password == null) {
            return Optional.empty();
        }
        Optional<User> found = userRepository.findByUsername(name);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        User user = found.get();
        if (!PasswordHasher.matches(password, user.getPasswordHash())) {
            return Optional.empty();
        }
        // Replace an old unsalted hash with a salted one now that we know the real password
        if (PasswordHasher.needsUpgrade(user.getPasswordHash())) {
            user.setPasswordHash(PasswordHasher.hash(password));
        }
        return Optional.of(user);
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(Long userId) {
        return userRepository.findById(userId);
    }

    // ---------- Profile memberships ----------

    // Every user (username and membership count only), alphabetical by username
    @Transactional(readOnly = true)
    public List<UserSummary> listUserSummaries() {
        return userRepository.findAll(Sort.by(Sort.Order.asc("username").ignoreCase())).stream()
                .map(u -> new UserSummary(u.getId(), u.getUsername(), u.getMemberships().size(), u.isAdmin()))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isAdmin(Long userId) {
        return userRepository.findById(userId).map(User::isAdmin).orElse(false);
    }

    @Transactional
    public void setAdminStatus(Long userId, boolean admin) {
        User user = requireUser(userId);
        if (!admin && user.isAdmin() && userRepository.countByAdminTrue() <= 1) {
            throw new IllegalArgumentException("The only administrator cannot be demoted.");
        }
        user.setAdmin(admin);
    }

    /**
     * Creates or promotes the configured initial administrator only if the
     * database currently has no administrators. The supplied password is
     * hashed with the project's PBKDF2 password hasher.
     *
     * @return true if an administrator was provisioned; false if one already exists
     */
    @Transactional
    public boolean provisionInitialAdministratorAccount(String username, String password) {
        if (userRepository.countByAdminTrue() > 0) {
            return false;
        }

        String name = normalize(username);
        if (name == null || !USERNAME_PATTERN.matcher(name).matches()) {
            throw new IllegalArgumentException(
                    "Administrator username must be 3-50 characters: letters, numbers, dot, dash or underscore.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH || password.length() > MAX_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Administrator password must be 8-100 characters.");
        }

        User user = userRepository.findByUsername(name).orElse(null);
        if (user == null) {
            user = new User(name, PasswordHasher.hash(password));
        } else {
            // This is an initial bootstrap operation (only when no admin exists), so
            // the environment-supplied secret becomes the credential for this account.
            user.setPasswordHash(PasswordHasher.hash(password));
        }
        user.setAdmin(true);
        userRepository.saveAndFlush(user);
        return true;
    }

    // The memberships in the user's profile, alphabetical
    @Transactional(readOnly = true)
    public List<Membership> membershipsOf(Long userId) {
        return requireUser(userId).getMemberships().stream()
                .sorted(Comparator.comparing(Membership::getName))
                .toList();
    }

    // Ids of the memberships in a user's profile (empty if the user no longer exists)
    @Transactional(readOnly = true)
    public Set<Long> membershipIdsForUser(Long userId) {
        return userRepository.findById(userId)
                .map(this::membershipIdsOf)
                .orElse(Set.of());
    }

    // Memberships the user could still add (for the "add" dropdown)
    @Transactional(readOnly = true)
    public List<Membership> membershipsNotOwnedBy(Long userId) {
        Set<Long> owned = membershipIdsOf(requireUser(userId));
        return membershipRepository.findAllByOrderByNameAsc().stream()
                .filter(m -> !owned.contains(m.getId()))
                .toList();
    }

    @Transactional
    public void addMembership(Long userId, Long membershipId) {
        User user = requireUser(userId);
        Membership membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException("That membership does not exist."));
        user.getMemberships().add(membership); // a Set: adding twice changes nothing
    }

    @Transactional
    public void removeMembership(Long userId, Long membershipId) {
        requireUser(userId).getMemberships().removeIf(m -> m.getId().equals(membershipId));
    }

    // Active perks that belong to the user's memberships (soonest expiry first)
    @Transactional(readOnly = true)
    public List<Perk> perksForUser(Long userId) {
        Set<Long> ids = membershipIdsOf(requireUser(userId));
        if (ids.isEmpty()) {
            return List.of(); // the repository query must not be given an empty collection
        }
        return perkRepository.searchActiveForMemberships("", LocalDate.now(), ids);
    }

    // ---------- Helpers ----------

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown user."));
    }

    private Set<Long> membershipIdsOf(User user) {
        return user.getMemberships().stream().map(Membership::getId).collect(Collectors.toSet());
    }

    // Trim and lowercase so "Alice " and "alice" are the same account; blank becomes null
    private String normalize(String username) {
        if (username == null) return null;
        String trimmed = username.trim().toLowerCase(Locale.ROOT);
        return trimmed.isEmpty() ? null : trimmed;
    }

}
