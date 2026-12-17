package com.CROWPRODUCTION.chatlibrary.internal;

import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.callbacks.ChatEventCallback;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;

import java.util.Map;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Thread-safe main-thread event dispatcher for public ChatEventCallback listeners.
 */
public class CallbackDispatcher {

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArraySet<ChatEventCallback> callbacks = new CopyOnWriteArraySet<>();

    public void register(@NonNull ChatEventCallback callback) {
        callbacks.add(callback);
    }

    public void unregister(@NonNull ChatEventCallback callback) {
        callbacks.remove(callback);
    }

    public void clear() {
        callbacks.clear();
    }

    private void post(@NonNull Runnable action) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            mainHandler.post(action);
        }
    }

    public void dispatchMessageSent(@NonNull ChatMessage message) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onMessageSent(message);
        });
    }

    public void dispatchMessageDelivered(@NonNull String conversationId,
                                         @NonNull String messageId,
                                         @NonNull String userId) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onMessageDelivered(conversationId, messageId, userId);
        });
    }

    public void dispatchMessageRead(@NonNull String conversationId,
                                    @NonNull String messageId,
                                    @NonNull String userId) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onMessageRead(conversationId, messageId, userId);
        });
    }

    public void dispatchMessageFailed(@NonNull ChatMessage message, @NonNull ChatError error) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onMessageFailed(message, error);
        });
    }

    public void dispatchNewMessageReceived(@NonNull ChatMessage message) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onNewMessageReceived(message);
        });
    }

    public void dispatchConversationOpened(@NonNull ChatConversation conversation) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onConversationOpened(conversation);
        });
    }

    public void dispatchConversationClosed(@NonNull String conversationId) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onConversationClosed(conversationId);
        });
    }

    public void dispatchGroupCreated(@NonNull ChatGroup group) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onGroupCreated(group);
        });
    }

    public void dispatchGroupMemberAdded(@NonNull String groupId, @NonNull String userId) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onGroupMemberAdded(groupId, userId);
        });
    }

    public void dispatchGroupMemberRemoved(@NonNull String groupId, @NonNull String userId) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onGroupMemberRemoved(groupId, userId);
        });
    }

    public void dispatchUserSelected(@NonNull ChatUser user) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onUserSelected(user);
        });
    }

    public void dispatchUserBlocked(@NonNull String userId) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onUserBlocked(userId);
        });
    }

    public void dispatchUserReported(@NonNull String userId, @NonNull String reason) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onUserReported(userId, reason);
        });
    }

    public void dispatchUnreadCountChanged(int totalUnreadCount) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onUnreadCountChanged(totalUnreadCount);
        });
    }

    public void dispatchFcmTokenReceived(@NonNull String token) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onFcmTokenReceived(token);
        });
    }

    public void dispatchNotificationClicked(@NonNull String conversationId,
                                            @NonNull String conversationType,
                                            @NonNull Map<String, String> payload) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) {
                cb.onNotificationClicked(conversationId, conversationType, payload);
            }
        });
    }

    public void dispatchNotificationRegistrationFailed(@NonNull ChatError error) {
        post(() -> {
            for (ChatEventCallback cb : callbacks) cb.onNotificationRegistrationFailed(error);
        });
    }
}
