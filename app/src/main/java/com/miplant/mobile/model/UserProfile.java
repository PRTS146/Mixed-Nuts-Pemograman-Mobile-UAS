package com.miplant.mobile.model;

public class UserProfile {
    public String id = "";
    public String displayName = "";
    public String email = "";
    public String avatarUrl = null;
    public boolean hasUnreadNotifications = false;

    public UserProfile() {}

    public UserProfile(String id, String displayName, String email, String avatarUrl, boolean hasUnreadNotifications) {
        this.id = id != null ? id : "";
        this.displayName = displayName != null ? displayName : "";
        this.email = email != null ? email : "";
        this.avatarUrl = avatarUrl;
        this.hasUnreadNotifications = hasUnreadNotifications;
    }

    public UserProfile copy() {
        return new UserProfile(id, displayName, email, avatarUrl, hasUnreadNotifications);
    }
}