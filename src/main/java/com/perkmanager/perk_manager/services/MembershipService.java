package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.Membership;
import com.perkmanager.perk_manager.repository.MembershipRepository;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MembershipService {

    private final MembershipRepository membershipRepository;

    public MembershipService(
            MembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    // Retrieve all memberships alphabetically
    public List<Membership> getAllMemberships() {
        return membershipRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public Membership createMembership(String name, String description) {
        String normalizedName = validateName(name);
        if (membershipRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new IllegalArgumentException("A membership with that name already exists.");
        }
        return membershipRepository.save(new Membership(normalizedName, normalizeDescription(description)));
    }

    @Transactional
    public Membership updateMembership(Long membershipId, String name, String description) {
        Membership membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException("That membership does not exist."));
        String normalizedName = validateName(name);
        if (!membership.getName().equalsIgnoreCase(normalizedName)
                && membershipRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new IllegalArgumentException("A membership with that name already exists.");
        }
        membership.setName(normalizedName);
        membership.setDescription(normalizeDescription(description));
        return membership;
    }

    @Transactional
    public void deleteMembership(Long membershipId) {
        Membership membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new IllegalArgumentException("That membership does not exist."));
        membershipRepository.delete(membership);
    }

    private String validateName(String name) {
        String normalizedName = name == null ? "" : name.trim();
        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException("A membership name is required.");
        }
        if (normalizedName.length() > 100) {
            throw new IllegalArgumentException("Membership names cannot exceed 100 characters.");
        }
        return normalizedName;
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) return null;
        String normalized = description.trim();
        if (normalized.length() > 2000) {
            throw new IllegalArgumentException("Membership descriptions cannot exceed 2,000 characters.");
        }
        return normalized;
    }
}
