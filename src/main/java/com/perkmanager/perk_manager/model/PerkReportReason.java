package com.perkmanager.perk_manager.model;

public enum PerkReportReason {
    MISLEADING("Misleading information"),
    NO_LONGER_EXISTS("Perk no longer exists"),
    INCORRECT_NUMBERS("Incorrect discount or numbers"),
    INAPPROPRIATE("Inappropriate content"),
    OTHER("Other");

    private final String label;

    PerkReportReason(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
