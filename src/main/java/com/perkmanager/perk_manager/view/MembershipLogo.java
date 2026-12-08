package com.perkmanager.perk_manager.view;

import java.util.Map;

public final class MembershipLogo {

    private static final Map<String, String> FILES = Map.of(
            "Air Miles", "air-miles.svg",
            "CAA", "caa.svg",
            "Costco", "costco.svg",
            "Scene+", "scene-plus.svg",
            "Visa", "visa.svg");

    private MembershipLogo() { }

    public static String path(String membershipName) {
        String file = membershipName == null ? null : FILES.get(membershipName);
        return file == null ? null : "/assets/" + file;
    }
}
