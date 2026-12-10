package com.perkmanager.perk_manager.search;

import com.perkmanager.perk_manager.model.Perk;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class PerkRelevance {

    private PerkRelevance() { }

    // "  Hotel  Visa " -> ["hotel", "visa"]
    public static List<String> terms(String keyword) {
        if (keyword == null || keyword.isBlank()) return List.of();
        return Arrays.stream(keyword.trim().toLowerCase(Locale.ROOT).split("\\s+"))
                .distinct()
                .toList();
    }

    public static boolean matches(Perk p, String term, boolean productOnly) {
        if (has(p.getProductName(), term)) return true;
        return !productOnly && (has(p.getTitle(), term)
                || has(p.getDescription(), term)
                || has(p.getMembership().getName(), term));
    }

    // Higher means more relevant
    public static int score(Perk p, String keyword) {
        int score = 0;
        for (String term : terms(keyword)) {
            if (has(p.getProductName(), term)) score += 8;
            if (has(p.getTitle(), term)) score += 4;
            if (has(p.getMembership().getName(), term)) score += 2;
            if (has(p.getDescription(), term)) score += 1;
        }
        return score;
    }

    private static boolean has(String text, String term) {
        return text != null && text.toLowerCase(Locale.ROOT).contains(term);
    }
}
