package com.CROWPRODUCTION.chatlibrary.internal;

import androidx.annotation.NonNull;

import com.google.firebase.database.DatabaseReference;

/**
 * Centralizes all Firebase Realtime Database paths relative to the host-configured root path.
 */
public class DatabasePaths {

    private final DatabaseReference rootRef;

    public DatabasePaths(@NonNull DatabaseReference baseReference, @NonNull String rootPath) {
        this.rootRef = baseReference.child(rootPath);
    }

    @NonNull
    public DatabaseReference root() {
        return rootRef;
    }

    @NonNull
    public DatabaseReference conversations() {
        return rootRef.child("conversations");
    }

    @NonNull
    public DatabaseReference conversation(@NonNull String conversationId) {
        return conversations().child(conversationId);
    }

    @NonNull
    public DatabaseReference userConversations(@NonNull String userId) {
        return rootRef.child("userConversations").child(sanitizeKey(userId));
    }

    @NonNull
    public DatabaseReference userConversation(@NonNull String userId, @NonNull String conversationId) {
        return userConversations(userId).child(conversationId);
    }

    @NonNull
    public DatabaseReference messages(@NonNull String conversationId) {
        return rootRef.child("messages").child(conversationId);
    }

    @NonNull
    public DatabaseReference message(@NonNull String conversationId, @NonNull String messageId) {
        return messages(conversationId).child(messageId);
    }

    @NonNull
    public DatabaseReference groups() {
        return rootRef.child("groups");
    }

    @NonNull
    public DatabaseReference group(@NonNull String groupId) {
        return groups().child(groupId);
    }

    @NonNull
    public DatabaseReference presence(@NonNull String userId) {
        return rootRef.child("presence").child(sanitizeKey(userId));
    }

    @NonNull
    public DatabaseReference typing(@NonNull String conversationId) {
        return rootRef.child("typing").child(conversationId);
    }

    @NonNull
    public DatabaseReference typingUser(@NonNull String conversationId, @NonNull String userId) {
        return typing(conversationId).child(sanitizeKey(userId));
    }

    @NonNull
    public DatabaseReference blockedUsers(@NonNull String userId) {
        return rootRef.child("blockedUsers").child(sanitizeKey(userId));
    }

    @NonNull
    public DatabaseReference blockedUser(@NonNull String userId, @NonNull String targetUserId) {
        return blockedUsers(userId).child(sanitizeKey(targetUserId));
    }

    @NonNull
    public DatabaseReference reports() {
        return rootRef.child("reports");
    }

    @NonNull
    public DatabaseReference starredMessages(@NonNull String userId) {
        return rootRef.child("starredMessages").child(sanitizeKey(userId));
    }

    @NonNull
    public DatabaseReference starredMessage(@NonNull String userId,
                                            @NonNull String conversationId,
                                            @NonNull String messageId) {
        return starredMessages(userId).child(conversationId).child(messageId);
    }

    @NonNull
    public DatabaseReference fcmTokens(@NonNull String userId) {
        return rootRef.child("fcmTokens").child(sanitizeKey(userId));
    }

    @NonNull
    public static String sanitizeKey(@NonNull String raw) {
        return raw.trim()
                .replace(".", "_dot_")
                .replace("#", "_hash_")
                .replace("$", "_dlr_")
                .replace("[", "_lb_")
                .replace("]", "_rb_")
                .replace("/", "_sl_");
    }
}
