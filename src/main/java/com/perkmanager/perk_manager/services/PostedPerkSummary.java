package com.perkmanager.perk_manager.services;

// One perk a user has posted, with its membership name and total vote score,
// for the "perks posted" list on profile and user pages.
public class PostedPerkSummary {
    private final Long perkId;
    private final String title;
    private final String membershipName;
    private final long score;

    public PostedPerkSummary(Long perkId, String title, String membershipName, long score) {
        this.perkId = perkId;
        this.title = title;
        this.membershipName = membershipName;
        this.score = score;
    }

    public Long getPerkId() { return perkId; }
    public String getTitle() { return title; }
    public String getMembershipName() { return membershipName; }
    public long getScore() { return score; }
}