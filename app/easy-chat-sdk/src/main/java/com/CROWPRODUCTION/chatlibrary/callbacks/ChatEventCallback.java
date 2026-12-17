package com.CROWPRODUCTION.chatlibrary.callbacks;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;

import java.util.Map;

/**
 * Public event observer interface for CrowProduction Chat SDK events.
 * All methods provide safe empty default implementations so host applications
 * only need to override the events they care about.
 */
public interface ChatEventCallback {

    default void onMessageSent(@NonNull ChatMessage message) {
    }

    default void onMessageDelivered(@NonNull String conversationId,
                                    @NonNull String messageId,
                                    @NonNull String userId) {
    }

    default void onMessageRead(@NonNull String conversationId,
                               @NonNull String messageId,
                               @NonNull String userId) {
    }

    default void onMessageFailed(@NonNull ChatMessage message, @NonNull ChatError error) {
    }

    default void onNewMessageReceived(@NonNull ChatMessage message) {
    }

    default void onConversationOpened(@NonNull ChatConversation conversation) {
    }

    default void onConversationClosed(@NonNull String conversationId) {
    }

    default void onGroupCreated(@NonNull ChatGroup group) {
    }

    default void onGroupMemberAdded(@NonNull String groupId, @NonNull String userId) {
    }

    default void onGroupMemberRemoved(@NonNull String groupId, @NonNull String userId) {
    }

    default void onUserSelected(@NonNull ChatUser user) {
    }

    default void onUserBlocked(@NonNull String userId) {
    }

    default void onUserReported(@NonNull String userId, @NonNull String reason) {
    }

    default void onUnreadCountChanged(int totalUnreadCount) {
    }

    default void onFcmTokenReceived(@NonNull String token) {
    }

    default void onNotificationClicked(@NonNull String conversationId,
                                       @NonNull String conversationType,
                                       @NonNull Map<String, String> payload) {
    }

    default void onNotificationRegistrationFailed(@NonNull ChatError error) {
    }
}
