package com.CROWPRODUCTION.chatlibrary.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents a text/emoji chat message persisted in Firebase Realtime Database.
 */
public class ChatMessage implements Serializable {

    private String messageId;
    private String conversationId;
    private String senderId;
    private String senderName;
    private String text;
    private long timestamp;
    private boolean edited;
    private long editedAt;
    private boolean deletedForEveryone;
    private String clientLocalId;

    @Nullable
    private String replyToMessageId;
    @Nullable
    private String replyToSenderName;
    @Nullable
    private String replyToText;

    private boolean forwarded;
    @Nullable
    private String forwardedFromConversationId;

    private boolean pinned;

    private Map<String, String> reactions = new HashMap<>();
    private Map<String, Long> deliveredTo = new HashMap<>();
    private Map<String, Long> readBy = new HashMap<>();
    private Map<String, Boolean> starredBy = new HashMap<>();
    private Map<String, Boolean> deletedFor = new HashMap<>();

    // Local transient state (not persisted in RTDB)
    private transient ChatMessageStatus localStatus = ChatMessageStatus.SENT;

    public ChatMessage() {
    }

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getText() {
        return text != null ? text : "";
    }

    public void setText(String text) {
        this.text = text;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isEdited() {
        return edited;
    }

    public void setEdited(boolean edited) {
        this.edited = edited;
    }

    public long getEditedAt() {
        return editedAt;
    }

    public void setEditedAt(long editedAt) {
        this.editedAt = editedAt;
    }

    public boolean isDeletedForEveryone() {
        return deletedForEveryone;
    }

    public void setDeletedForEveryone(boolean deletedForEveryone) {
        this.deletedForEveryone = deletedForEveryone;
    }

    public String getClientLocalId() {
        return clientLocalId;
    }

    public void setClientLocalId(String clientLocalId) {
        this.clientLocalId = clientLocalId;
    }

    @Nullable
    public String getReplyToMessageId() {
        return replyToMessageId;
    }

    public void setReplyToMessageId(@Nullable String replyToMessageId) {
        this.replyToMessageId = replyToMessageId;
    }

    @Nullable
    public String getReplyToSenderName() {
        return replyToSenderName;
    }

    public void setReplyToSenderName(@Nullable String replyToSenderName) {
        this.replyToSenderName = replyToSenderName;
    }

    @Nullable
    public String getReplyToText() {
        return replyToText;
    }

    public void setReplyToText(@Nullable String replyToText) {
        this.replyToText = replyToText;
    }

    public boolean isForwarded() {
        return forwarded;
    }

    public void setForwarded(boolean forwarded) {
        this.forwarded = forwarded;
    }

    @Nullable
    public String getForwardedFromConversationId() {
        return forwardedFromConversationId;
    }

    public void setForwardedFromConversationId(@Nullable String forwardedFromConversationId) {
        this.forwardedFromConversationId = forwardedFromConversationId;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    @NonNull
    public Map<String, String> getReactions() {
        if (reactions == null) reactions = new HashMap<>();
        return reactions;
    }

    public void setReactions(@Nullable Map<String, String> reactions) {
        this.reactions = reactions != null ? reactions : new HashMap<>();
    }

    @NonNull
    public Map<String, Long> getDeliveredTo() {
        if (deliveredTo == null) deliveredTo = new HashMap<>();
        return deliveredTo;
    }

    public void setDeliveredTo(@Nullable Map<String, Long> deliveredTo) {
        this.deliveredTo = deliveredTo != null ? deliveredTo : new HashMap<>();
    }

    @NonNull
    public Map<String, Long> getReadBy() {
        if (readBy == null) readBy = new HashMap<>();
        return readBy;
    }

    public void setReadBy(@Nullable Map<String, Long> readBy) {
        this.readBy = readBy != null ? readBy : new HashMap<>();
    }

    @NonNull
    public Map<String, Boolean> getStarredBy() {
        if (starredBy == null) starredBy = new HashMap<>();
        return starredBy;
    }

    public void setStarredBy(@Nullable Map<String, Boolean> starredBy) {
        this.starredBy = starredBy != null ? starredBy : new HashMap<>();
    }

    @NonNull
    public Map<String, Boolean> getDeletedFor() {
        if (deletedFor == null) deletedFor = new HashMap<>();
        return deletedFor;
    }

    public void setDeletedFor(@Nullable Map<String, Boolean> deletedFor) {
        this.deletedFor = deletedFor != null ? deletedFor : new HashMap<>();
    }

    public boolean isDeletedForUser(@NonNull String userId) {
        Boolean flag = getDeletedFor().get(userId);
        return flag != null && flag;
    }

    public boolean isStarredByUser(@NonNull String userId) {
        Boolean flag = getStarredBy().get(userId);
        return flag != null && flag;
    }

    @NonNull
    public ChatMessageStatus computeStatusForSender(@NonNull String currentUserId,
                                                    boolean deliveryReceiptsEnabled,
                                                    boolean readReceiptsEnabled) {
        if (localStatus == ChatMessageStatus.SENDING || localStatus == ChatMessageStatus.FAILED) {
            return localStatus;
        }
        if (readReceiptsEnabled) {
            for (String uid : getReadBy().keySet()) {
                if (!uid.equals(currentUserId)) {
                    return ChatMessageStatus.READ;
                }
            }
        }
        if (deliveryReceiptsEnabled) {
            for (String uid : getDeliveredTo().keySet()) {
                if (!uid.equals(currentUserId)) {
                    return ChatMessageStatus.DELIVERED;
                }
            }
        }
        return ChatMessageStatus.SENT;
    }

    @NonNull
    public ChatMessageStatus getLocalStatus() {
        return localStatus != null ? localStatus : ChatMessageStatus.SENT;
    }

    public void setLocalStatus(@NonNull ChatMessageStatus localStatus) {
        this.localStatus = localStatus;
    }
}
