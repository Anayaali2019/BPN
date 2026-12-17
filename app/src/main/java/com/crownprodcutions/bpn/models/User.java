package com.crownprodcutions.bpn.models;

public class User {
    public String uid;
    public String fullName;
    public String email;
    public String profileImageUrl;
    public String role; // "customer" or "shopkeeper"
    public String status; // "active", "suspended", "pending_review"
    public String phone;
    public long createdAt;
    public long lastLoginAt;

    public User() {}

    public boolean isShopkeeper() {
        return "shopkeeper".equalsIgnoreCase(role);
    }

    public boolean isSuspended() {
        return "suspended".equalsIgnoreCase(status);
    }
}
