package com.perkmanager.perk_manager.services;

// Safe user details for directory and admin pages; never includes password data.
public class UserSummary {
    private final Long id;
    private final String username;
    private final int membershipCount;
    private final boolean admin;

    public UserSummary(Long id, String username, int membershipCount) {
        this(id, username, membershipCount, false);
    }

    public UserSummary(Long id, String username, int membershipCount, boolean admin) {
        this.id = id;
        this.username = username;
        this.membershipCount = membershipCount;
        this.admin = admin;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public int getMembershipCount() { return membershipCount; }
    public boolean isAdmin() { return admin; }
}
