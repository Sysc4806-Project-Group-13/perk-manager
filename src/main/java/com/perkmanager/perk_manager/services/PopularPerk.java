package com.perkmanager.perk_manager.services;

import com.perkmanager.perk_manager.model.Perk;
import com.perkmanager.perk_manager.view.PerkText;

// A perk and its net vote score
public record PopularPerk(Perk perk, int score) {
    public String benefit() {
        return PerkText.benefit(perk);
    }
}
