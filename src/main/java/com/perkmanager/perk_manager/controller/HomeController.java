package com.perkmanager.perk_manager.controller;

import com.perkmanager.perk_manager.services.PerkService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private static final int POPULAR_LIMIT = 5;

    private static final int RECENT_LIMIT = 5;

    private final PerkService perkService;

    public HomeController(PerkService perkService) {
        this.perkService = perkService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("popular", perkService.popularPerks(POPULAR_LIMIT));
        model.addAttribute("recent", perkService.recentPerks(RECENT_LIMIT));
        model.addAttribute("activeNav", "home");
        return "index";
    }
}
