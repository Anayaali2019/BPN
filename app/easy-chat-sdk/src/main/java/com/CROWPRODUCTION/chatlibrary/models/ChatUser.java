package com.CROWPRODUCTION.chatlibrary.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a user profile retrieved from the host application's Firestore collection.
 */
public class ChatUser implements Serializable {

    private String userId;
    private String displayName;
    @Nullable
    private String profileImageUrl;
    @Nullable
    private String phone;
    @Nullable
    private String email;
    private Map<String, Object> customFields = new HashMap<>();
    private boolean online;
    private long lastSeen;
    private boolean admin;

    public ChatUser() {
    }

    public ChatUser(@NonNull String userId, @NonNull String displayName) {
        this.userId = userId;
        this.displayName = displayName;
    }

    @NonNull
    public String getUserId() {
        return userId != null ? userId : "";
    }

    public void setUserId(@NonNull String userId) {
        this.userId = userId;
    }

    @NonNull
    public String getDisplayName() {
        return (displayName != null && !displayName.trim().isEmpty()) ? displayName : getUserId();
    }

    public void setDisplayName(@Nullable String displayName) {
        this.displayName = displayName;
    }

    @Nullable
    public String getProfileImageUrl() {
        return profileImageUrl;
    }

    public void setProfileImageUrl(@Nullable String profileImageUrl) {
        this.profileImageUrl = profileImageUrl;
    }

    @Nullable
    public String getPhone() {
        return phone;
    }

    public void setPhone(@Nullable String phone) {
        this.phone = phone;
    }

    @Nullable
    public String getEmail() {
        return email;
    }

    public void setEmail(@Nullable String email) {
        this.email = email;
    }

    @NonNull
    public Map<String, Object> getCustomFields() {
        if (customFields == null) {
            customFields = new HashMap<>();
        }
        return customFields;
    }

    public void setCustomFields(@Nullable Map<String, Object> customFields) {
        this.customFields = customFields != null ? customFields : new HashMap<>();
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }

    public long getLastSeen() {
        return lastSeen;
    }

    public void setLastSeen(long lastSeen) {
        this.lastSeen = lastSeen;
    }

    public boolean isAdmin() {
        return admin;
    }

    public void setAdmin(boolean admin) {
        this.admin = admin;
    }
}
