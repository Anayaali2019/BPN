package com.CROWPRODUCTION.chatlibrary.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a private, group, or admin/support conversation in Firebase Realtime Database.
 */
public class ChatConversation implements Serializable {

    public static final String TYPE_PRIVATE = "PRIVATE";
    public static final String TYPE_GROUP = "GROUP";
    public static final String TYPE_ADMIN = "ADMIN";

    private String conversationId;
    private String type = TYPE_PRIVATE;
    private String title;
    @Nullable
    private String avatarUrl;

    private Map<String, Boolean> participantIds = new HashMap<>();
    @Nullable
    private String lastMessageId;
    @Nullable
    private String lastMessageText;
    @Nullable
    private String lastMessageSenderId;
    private long lastMessageTimestamp;

    private Map<String, Integer> unreadCounts = new HashMap<>();
    private Map<String, Boolean> mutedBy = new HashMap<>();
    private Map<String, Boolean> archivedBy = new HashMap<>();
    private Map<String, Long> clearedAt = new HashMap<>();

    @Nullable
    private String pinnedMessageId;
    @Nullable
    private String groupId;
    private boolean adminVerified;
    private long createdAt;

    // Enriched transient fields for UI display
    private transient String otherUserId;
    private transient boolean otherUserOnline;
    private transient long otherUserLastSeen;

    public ChatConversation() {
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    @NonNull
    public String getType() {
        return type != null ? type : TYPE_PRIVATE;
    }

    public void setType(@NonNull String type) {
        this.type = type;
    }

    @NonNull
    public String getTitle() {
        return title != null ? title : "";
    }

    public void setTitle(@Nullable String title) {
        this.title = title;
    }

    @Nullable
    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(@Nullable String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    @NonNull
    public Map<String, Boolean> getParticipantIds() {
        if (participantIds == null) participantIds = new HashMap<>();
        return participantIds;
    }

    public void setParticipantIds(@Nullable Map<String, Boolean> participantIds) {
        this.participantIds = participantIds != null ? participantIds : new HashMap<>();
    }

    @Nullable
    public String getLastMessageId() {
        return lastMessageId;
    }

    public void setLastMessageId(@Nullable String lastMessageId) {
        this.lastMessageId = lastMessageId;
    }

    @Nullable
    public String getLastMessageText() {
        return lastMessageText;
    }

    public void setLastMessageText(@Nullable String lastMessageText) {
        this.lastMessageText = lastMessageText;
    }

    @Nullable
    public String getLastMessageSenderId() {
        return lastMessageSenderId;
    }

    public void setLastMessageSenderId(@Nullable String lastMessageSenderId) {
        this.lastMessageSenderId = lastMessageSenderId;
    }

    public long getLastMessageTimestamp() {
        return lastMessageTimestamp;
    }

    public void setLastMessageTimestamp(long lastMessageTimestamp) {
        this.lastMessageTimestamp = lastMessageTimestamp;
    }

    @NonNull
    public Map<String, Integer> getUnreadCounts() {
        if (unreadCounts == null) unreadCounts = new HashMap<>();
        return unreadCounts;
    }

    public void setUnreadCounts(@Nullable Map<String, Integer> unreadCounts) {
        this.unreadCounts = unreadCounts != null ? unreadCounts : new HashMap<>();
    }

    public int getUnreadCountForUser(@NonNull String userId) {
        Integer count = getUnreadCounts().get(userId);
        return count != null ? Math.max(0, count) : 0;
    }

    @NonNull
    public Map<String, Boolean> getMutedBy() {
        if (mutedBy == null) mutedBy = new HashMap<>();
        return mutedBy;
    }

    public void setMutedBy(@Nullable Map<String, Boolean> mutedBy) {
        this.mutedBy = mutedBy != null ? mutedBy : new HashMap<>();
    }

    public boolean isMutedBy(@NonNull String userId) {
        Boolean muted = getMutedBy().get(userId);
        return muted != null && muted;
    }

    @NonNull
    public Map<String, Boolean> getArchivedBy() {
        if (archivedBy == null) archivedBy = new HashMap<>();
        return archivedBy;
    }

    public void setArchivedBy(@Nullable Map<String, Boolean> archivedBy) {
        this.archivedBy = archivedBy != null ? archivedBy : new HashMap<>();
    }

    public boolean isArchivedBy(@NonNull String userId) {
        Boolean archived = getArchivedBy().get(userId);
        return archived != null && archived;
    }

    @NonNull
    public Map<String, Long> getClearedAt() {
        if (clearedAt == null) clearedAt = new HashMap<>();
        return clearedAt;
    }

    public void setClearedAt(@Nullable Map<String, Long> clearedAt) {
        this.clearedAt = clearedAt != null ? clearedAt : new HashMap<>();
    }

    public long getClearedAtForUser(@NonNull String userId) {
        Long ts = getClearedAt().get(userId);
        return ts != null ? ts : 0L;
    }

    @Nullable
    public String getPinnedMessageId() {
        return pinnedMessageId;
    }

    public void setPinnedMessageId(@Nullable String pinnedMessageId) {
        this.pinnedMessageId = pinnedMessageId;
    }

    @Nullable
    public String getGroupId() {
        return groupId;
    }

    public void setGroupId(@Nullable String groupId) {
        this.groupId = groupId;
    }

    public boolean isAdminVerified() {
        return adminVerified;
    }

    public void setAdminVerified(boolean adminVerified) {
        this.adminVerified = adminVerified;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    @Nullable
    public String getOtherUserId() {
        return otherUserId;
    }

    public void setOtherUserId(@Nullable String otherUserId) {
        this.otherUserId = otherUserId;
    }

    public boolean isOtherUserOnline() {
        return otherUserOnline;
    }

    public void setOtherUserOnline(boolean otherUserOnline) {
        this.otherUserOnline = otherUserOnline;
    }

    public long getOtherUserLastSeen() {
        return otherUserLastSeen;
    }

    public void setOtherUserLastSeen(long otherUserLastSeen) {
        this.otherUserLastSeen = otherUserLastSeen;
    }
}
