package com.CROWPRODUCTION.chatlibrary.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a group chat metadata and permissions structure.
 */
public class ChatGroup implements Serializable {

    private String groupId;
    private String name;
    @Nullable
    private String description;
    @Nullable
    private String photoUrl;
    private String ownerId;
    private Map<String, Boolean> adminIds = new HashMap<>();
    private Map<String, Boolean> memberIds = new HashMap<>();
    private boolean announcementOnly;
    private long createdAt;
    private long updatedAt;
    @Nullable
    private String inviteCode;

    public ChatGroup() {
    }

    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(String groupId) {
        this.groupId = groupId;
    }

    @NonNull
    public String getName() {
        return name != null ? name : "";
    }

    public void setName(@NonNull String name) {
        this.name = name;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    public void setDescription(@Nullable String description) {
        this.description = description;
    }

    @Nullable
    public String getPhotoUrl() {
        return photoUrl;
    }

    public void setPhotoUrl(@Nullable String photoUrl) {
        this.photoUrl = photoUrl;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    @NonNull
    public Map<String, Boolean> getAdminIds() {
        if (adminIds == null) adminIds = new HashMap<>();
        return adminIds;
    }

    public void setAdminIds(@Nullable Map<String, Boolean> adminIds) {
        this.adminIds = adminIds != null ? adminIds : new HashMap<>();
    }

    @NonNull
    public Map<String, Boolean> getMemberIds() {
        if (memberIds == null) memberIds = new HashMap<>();
        return memberIds;
    }

    public void setMemberIds(@Nullable Map<String, Boolean> memberIds) {
        this.memberIds = memberIds != null ? memberIds : new HashMap<>();
    }

    public boolean isAnnouncementOnly() {
        return announcementOnly;
    }

    public void setAnnouncementOnly(boolean announcementOnly) {
        this.announcementOnly = announcementOnly;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Nullable
    public String getInviteCode() {
        return inviteCode;
    }

    public void setInviteCode(@Nullable String inviteCode) {
        this.inviteCode = inviteCode;
    }

    public boolean isAdmin(@NonNull String userId) {
        if (userId.equals(ownerId)) return true;
        Boolean flag = getAdminIds().get(userId);
        return flag != null && flag;
    }

    public boolean isOwner(@NonNull String userId) {
        return userId.equals(ownerId);
    }

    public boolean canSendMessage(@NonNull String userId) {
        Boolean member = getMemberIds().get(userId);
        if (member == null || !member) return false;
        return !announcementOnly || isAdmin(userId);
    }
}
