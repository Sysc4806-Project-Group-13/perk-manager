package com.perkmanager.perk_manager.search;

import com.perkmanager.perk_manager.model.DiscountType;
import java.time.LocalDate;
import java.util.Set;

// Everything the /perks page can filter on. Blank/null fields mean "don't filter on this".
public record PerkSearchCriteria (
        String keyword,             // free text, "" = match everything
        boolean productOnly,        // true = compare keyword with product/service name only
        String area,                // "" = any area
        Long membershipId,          // null = any membership
        DiscountType discountType,  // null = any benefit type
        Integer expiringWithinDays, // null = any expiry date
        Set<Long> onlyMembershipIds, // all memberships (the "only mine" filter)
        String product,         // "" = any product, otherwise exact name (ignoring case)
        LocalDate expiresFrom,  // perk must still be valid on this date
        LocalDate expiresBy,     // perk must expire on or before this date
        boolean includeExpired  // false (default) hides expired perks
){
    // Constructor normalizes the values every time a record is created
    public PerkSearchCriteria{
        keyword = keyword == null ? "" : keyword.trim();
        area = area == null ? "" : area.trim();
        product = product == null ? "" : product.trim();
        if (expiringWithinDays != null && expiringWithinDays <= 0){
            expiringWithinDays = null;
        }
    }

    // Keeps existing 7-argument callers working
    public PerkSearchCriteria(String keyword, boolean productOnly, String area, Long membershipId,
                              DiscountType discountType, Integer expiringWithinDays,
                              Set<Long> onlyMembershipIds) {
        this(keyword, productOnly, area, membershipId, discountType, expiringWithinDays,
                onlyMembershipIds, null, null, null, false);;
    }

    // Add a 10-argument constructor so the test from the last (advanced filtering) step still compiles
    public PerkSearchCriteria(String keyword, boolean productOnly, String area, Long membershipId,
                              DiscountType discountType, Integer expiringWithinDays,
                              Set<Long> onlyMembershipIds, String product,
                              LocalDate expiresFrom, LocalDate expiresBy) {
        this(keyword, productOnly, area, membershipId, discountType, expiringWithinDays,
                onlyMembershipIds, product, expiresFrom, expiresBy, false);
    }

    // The original keyword + area + membership search
    public static PerkSearchCriteria of(String keyword, String area, Set<Long> onlyMembershipIds) {
        return new PerkSearchCriteria(keyword, false, area, null, null, null, onlyMembershipIds);
    }

    public boolean hasFilters() {
        return !keyword.isEmpty() || !area.isEmpty() || membershipId != null
                || discountType != null || expiringWithinDays != null || onlyMembershipIds != null
                || !product.isEmpty() || expiresFrom != null || expiresBy != null || includeExpired;
    }
}
