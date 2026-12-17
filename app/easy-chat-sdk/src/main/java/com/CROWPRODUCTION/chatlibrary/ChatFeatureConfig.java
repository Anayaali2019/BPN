package com.CROWPRODUCTION.chatlibrary;

import androidx.annotation.NonNull;

/**
 * Independently configurable feature flags and privacy preferences for text-and-emoji messaging.
 */
public class ChatFeatureConfig {

    private boolean privateChatEnabled = true;
    private boolean groupChatEnabled = true;
    private boolean adminChatEnabled = true;
    private boolean deliveryReceiptsEnabled = true;
    private boolean readReceiptsEnabled = true;
    private boolean typingIndicatorsEnabled = true;
    private boolean onlineStatusEnabled = true;
    private boolean lastSeenEnabled = true;
    private boolean contactDiscoveryEnabled = true;
    private boolean reactionsEnabled = true;
    private boolean editingMessagesEnabled = true;
    private boolean forwardingMessagesEnabled = true;
    private boolean replyingMessagesEnabled = true;
    private boolean deletingMessagesEnabled = true;
    private boolean pinningMessagesEnabled = true;
    private boolean starredMessagesEnabled = true;
    private boolean groupCreationEnabled = true;
    private boolean announcementGroupsEnabled = true;
    private boolean blockingEnabled = true;
    private boolean reportingEnabled = true;
    private boolean pushNotificationsEnabled = true;

    // User-level runtime privacy preferences (persisted locally via SharedPreferences)
    private boolean privacyShowOnlineStatus = true;
    private boolean privacyShowLastSeen = true;
    private boolean privacySendReadReceipts = true;

    private ChatFeatureConfig(Builder builder) {
        this.privateChatEnabled = builder.privateChatEnabled;
        this.groupChatEnabled = builder.groupChatEnabled;
        this.adminChatEnabled = builder.adminChatEnabled;
        this.deliveryReceiptsEnabled = builder.deliveryReceiptsEnabled;
        this.readReceiptsEnabled = builder.readReceiptsEnabled;
        this.typingIndicatorsEnabled = builder.typingIndicatorsEnabled;
        this.onlineStatusEnabled = builder.onlineStatusEnabled;
        this.lastSeenEnabled = builder.lastSeenEnabled;
        this.contactDiscoveryEnabled = builder.contactDiscoveryEnabled;
        this.reactionsEnabled = builder.reactionsEnabled;
        this.editingMessagesEnabled = builder.editingMessagesEnabled;
        this.forwardingMessagesEnabled = builder.forwardingMessagesEnabled;
        this.replyingMessagesEnabled = builder.replyingMessagesEnabled;
        this.deletingMessagesEnabled = builder.deletingMessagesEnabled;
        this.pinningMessagesEnabled = builder.pinningMessagesEnabled;
        this.starredMessagesEnabled = builder.starredMessagesEnabled;
        this.groupCreationEnabled = builder.groupCreationEnabled;
        this.announcementGroupsEnabled = builder.announcementGroupsEnabled;
        this.blockingEnabled = builder.blockingEnabled;
        this.reportingEnabled = builder.reportingEnabled;
        this.pushNotificationsEnabled = builder.pushNotificationsEnabled;
        this.privacyShowOnlineStatus = builder.privacyShowOnlineStatus;
        this.privacyShowLastSeen = builder.privacyShowLastSeen;
        this.privacySendReadReceipts = builder.privacySendReadReceipts;
    }

    @NonNull
    public static ChatFeatureConfig defaults() {
        return new Builder().build();
    }

    public boolean isPrivateChatEnabled() { return privateChatEnabled; }
    public boolean isGroupChatEnabled() { return groupChatEnabled; }
    public boolean isAdminChatEnabled() { return adminChatEnabled; }
    public boolean isDeliveryReceiptsEnabled() { return deliveryReceiptsEnabled; }
    public boolean isReadReceiptsEnabled() { return readReceiptsEnabled; }
    public boolean isTypingIndicatorsEnabled() { return typingIndicatorsEnabled; }
    public boolean isOnlineStatusEnabled() { return onlineStatusEnabled; }
    public boolean isLastSeenEnabled() { return lastSeenEnabled; }
    public boolean isContactDiscoveryEnabled() { return contactDiscoveryEnabled; }
    public boolean isReactionsEnabled() { return reactionsEnabled; }
    public boolean isEditingMessagesEnabled() { return editingMessagesEnabled; }
    public boolean isForwardingMessagesEnabled() { return forwardingMessagesEnabled; }
    public boolean isReplyingMessagesEnabled() { return replyingMessagesEnabled; }
    public boolean isDeletingMessagesEnabled() { return deletingMessagesEnabled; }
    public boolean isPinningMessagesEnabled() { return pinningMessagesEnabled; }
    public boolean isStarredMessagesEnabled() { return starredMessagesEnabled; }
    public boolean isGroupCreationEnabled() { return groupCreationEnabled; }
    public boolean isAnnouncementGroupsEnabled() { return announcementGroupsEnabled; }
    public boolean isBlockingEnabled() { return blockingEnabled; }
    public boolean isReportingEnabled() { return reportingEnabled; }
    public boolean isPushNotificationsEnabled() { return pushNotificationsEnabled; }

    public boolean isPrivacyShowOnlineStatus() { return privacyShowOnlineStatus && onlineStatusEnabled; }
    public void setPrivacyShowOnlineStatus(boolean privacyShowOnlineStatus) { this.privacyShowOnlineStatus = privacyShowOnlineStatus; }

    public boolean isPrivacyShowLastSeen() { return privacyShowLastSeen && lastSeenEnabled; }
    public void setPrivacyShowLastSeen(boolean privacyShowLastSeen) { this.privacyShowLastSeen = privacyShowLastSeen; }

    public boolean isPrivacySendReadReceipts() { return privacySendReadReceipts && readReceiptsEnabled; }
    public void setPrivacySendReadReceipts(boolean privacySendReadReceipts) { this.privacySendReadReceipts = privacySendReadReceipts; }

    public static class Builder {
        private boolean privateChatEnabled = true;
        private boolean groupChatEnabled = true;
        private boolean adminChatEnabled = true;
        private boolean deliveryReceiptsEnabled = true;
        private boolean readReceiptsEnabled = true;
        private boolean typingIndicatorsEnabled = true;
        private boolean onlineStatusEnabled = true;
        private boolean lastSeenEnabled = true;
        private boolean contactDiscoveryEnabled = true;
        private boolean reactionsEnabled = true;
        private boolean editingMessagesEnabled = true;
        private boolean forwardingMessagesEnabled = true;
        private boolean replyingMessagesEnabled = true;
        private boolean deletingMessagesEnabled = true;
        private boolean pinningMessagesEnabled = true;
        private boolean starredMessagesEnabled = true;
        private boolean groupCreationEnabled = true;
        private boolean announcementGroupsEnabled = true;
        private boolean blockingEnabled = true;
        private boolean reportingEnabled = true;
        private boolean pushNotificationsEnabled = true;
        private boolean privacyShowOnlineStatus = true;
        private boolean privacyShowLastSeen = true;
        private boolean privacySendReadReceipts = true;

        public Builder setPrivateChatEnabled(boolean enabled) { this.privateChatEnabled = enabled; return this; }
        public Builder setGroupChatEnabled(boolean enabled) { this.groupChatEnabled = enabled; return this; }
        public Builder setAdminChatEnabled(boolean enabled) { this.adminChatEnabled = enabled; return this; }
        public Builder setDeliveryReceiptsEnabled(boolean enabled) { this.deliveryReceiptsEnabled = enabled; return this; }
        public Builder setReadReceiptsEnabled(boolean enabled) { this.readReceiptsEnabled = enabled; return this; }
        public Builder setTypingIndicatorsEnabled(boolean enabled) { this.typingIndicatorsEnabled = enabled; return this; }
        public Builder setOnlineStatusEnabled(boolean enabled) { this.onlineStatusEnabled = enabled; return this; }
        public Builder setLastSeenEnabled(boolean enabled) { this.lastSeenEnabled = enabled; return this; }
        public Builder setContactDiscoveryEnabled(boolean enabled) { this.contactDiscoveryEnabled = enabled; return this; }
        public Builder setReactionsEnabled(boolean enabled) { this.reactionsEnabled = enabled; return this; }
        public Builder setEditingMessagesEnabled(boolean enabled) { this.editingMessagesEnabled = enabled; return this; }
        public Builder setForwardingMessagesEnabled(boolean enabled) { this.forwardingMessagesEnabled = enabled; return this; }
        public Builder setReplyingMessagesEnabled(boolean enabled) { this.replyingMessagesEnabled = enabled; return this; }
        public Builder setDeletingMessagesEnabled(boolean enabled) { this.deletingMessagesEnabled = enabled; return this; }
        public Builder setPinningMessagesEnabled(boolean enabled) { this.pinningMessagesEnabled = enabled; return this; }
        public Builder setStarredMessagesEnabled(boolean enabled) { this.starredMessagesEnabled = enabled; return this; }
        public Builder setGroupCreationEnabled(boolean enabled) { this.groupCreationEnabled = enabled; return this; }
        public Builder setAnnouncementGroupsEnabled(boolean enabled) { this.announcementGroupsEnabled = enabled; return this; }
        public Builder setBlockingEnabled(boolean enabled) { this.blockingEnabled = enabled; return this; }
        public Builder setReportingEnabled(boolean enabled) { this.reportingEnabled = enabled; return this; }
        public Builder setPushNotificationsEnabled(boolean enabled) { this.pushNotificationsEnabled = enabled; return this; }
        public Builder setPrivacyShowOnlineStatus(boolean enabled) { this.privacyShowOnlineStatus = enabled; return this; }
        public Builder setPrivacyShowLastSeen(boolean enabled) { this.privacyShowLastSeen = enabled; return this; }
        public Builder setPrivacySendReadReceipts(boolean enabled) { this.privacySendReadReceipts = enabled; return this; }

        public ChatFeatureConfig build() {
            return new ChatFeatureConfig(this);
        }
    }
}
