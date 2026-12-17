package com.CROWPRODUCTION.chatlibrary.internal;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.AdminChatConfig;
import com.CROWPRODUCTION.chatlibrary.ChatFeatureConfig;
import com.CROWPRODUCTION.chatlibrary.ChatSDKConfig;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessageStatus;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseException;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.Query;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Offline-first repository for conversations, messages, local SQLite caching,
 * queued offline message outbox flushing, receipts, reactions, pinning, starring,
 * blocking, reporting, and typing status.
 */
public class ChatRepository {

    public interface MessagesListener {
        void onMessagesSnapshot(@NonNull List<ChatMessage> messages, boolean hasMoreOlder);
        void onMessageChanged(@NonNull ChatMessage message);
        void onMessageRemoved(@NonNull String messageId);
        void onError(@NonNull ChatError error);
    }

    public interface ConversationsListener {
        void onConversationsUpdated(@NonNull List<ChatConversation> conversations);
        void onError(@NonNull ChatError error);
    }

    private final ChatSDKConfig config;
    private final DatabasePaths paths;
    private final UserRepository userRepository;
    private final CallbackDispatcher dispatcher;
    private final LocalChatDatabase localDb;
    private final AtomicBoolean isFlushingOutbox = new AtomicBoolean(false);

    public ChatRepository(@NonNull ChatSDKConfig config,
                          @NonNull DatabasePaths paths,
                          @NonNull UserRepository userRepository,
                          @NonNull CallbackDispatcher dispatcher,
                          @NonNull LocalChatDatabase localDb) {
        this.config = config;
        this.paths = paths;
        this.userRepository = userRepository;
        this.dispatcher = dispatcher;
        this.localDb = localDb;
        if (config.isOfflinePersistenceEnabled()) {
            try {
                paths.userConversations(config.getCurrentUserId()).keepSynced(true);
            } catch (Exception ignored) {
            }
        }
    }

    @NonNull
    public List<ChatConversation> getCachedConversations(boolean archivedOnly) {
        return localDb.getConversations(config.getCurrentUserId(), archivedOnly);
    }

    @NonNull
    public List<ChatMessage> getCachedMessages(@NonNull String conversationId, int limit) {
        ChatConversation conv = localDb.getConversation(conversationId);
        long clearedAt = conv != null ? conv.getClearedAtForUser(config.getCurrentUserId()) : 0L;
        return localDb.getRecentMessages(conversationId, config.getCurrentUserId(), clearedAt, limit);
    }

    public int getPendingOutboxCount() {
        return localDb.getPendingOutboxCount();
    }

    public void clearLocalCache() {
        localDb.clearAllData();
    }

    public void getOrCreatePrivateConversation(@NonNull String targetUserId,
                                               @NonNull ChatOperationCallback<ChatConversation> callback) {
        String currentUserId = config.getCurrentUserId();
        String cleanTarget = targetUserId.trim();

        if (!config.getFeatureConfig().isPrivateChatEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED,
                    "Private chat is disabled by configuration"));
            return;
        }
        if (cleanTarget.isEmpty()) {
            callback.onError(new ChatError(ChatError.Code.INVALID_USER_ID,
                    "Target user ID cannot be empty"));
            return;
        }
        if (cleanTarget.equals(currentUserId)) {
            callback.onError(new ChatError(ChatError.Code.SELF_CHAT_NOT_ALLOWED,
                    "Cannot open a private chat with yourself"));
            return;
        }

        if (localDb.isUserBlockedLocally(cleanTarget)) {
            callback.onError(new ChatError(ChatError.Code.USER_BLOCKED,
                    "Conversation unavailable because you have blocked this user"));
            return;
        }

        String conversationId = ConversationIdHelper.createPrivateConversationId(currentUserId, cleanTarget);
        ChatConversation cachedConv = localDb.getConversation(conversationId);
        ChatUser cachedTarget = userRepository.getCachedUser(cleanTarget);
        if (cachedConv != null && cachedTarget != null) {
            cachedConv.setOtherUserId(cachedTarget.getUserId());
            if (cachedConv.getTitle().isEmpty()) {
                cachedConv.setTitle(cachedTarget.getDisplayName());
                cachedConv.setAvatarUrl(cachedTarget.getProfileImageUrl());
            }
            callback.onSuccess(cachedConv);
            // Quietly validate block state in background without slowing navigation
            checkBlockedEitherWay(currentUserId, cleanTarget, new ChatOperationCallback<Boolean>() {
                @Override public void onSuccess(Boolean blocked) {
                    localDb.setBlockedUser(cleanTarget, Boolean.TRUE.equals(blocked));
                }
                @Override public void onError(@NonNull ChatError error) {}
            });
            return;
        }

        checkBlockedEitherWay(currentUserId, cleanTarget, new ChatOperationCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean isBlocked) {
                if (Boolean.TRUE.equals(isBlocked)) {
                    callback.onError(new ChatError(ChatError.Code.USER_BLOCKED,
                            "Conversation unavailable because one user has blocked the other"));
                    return;
                }
                userRepository.fetchUser(cleanTarget, new ChatOperationCallback<ChatUser>() {
                    @Override
                    public void onSuccess(ChatUser targetUser) {
                        ensurePrivateConversationRecord(targetUser, callback);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        callback.onError(error);
                    }
                });
            }

            @Override
            public void onError(@NonNull ChatError error) {
                callback.onError(error);
            }
        });
    }

    private void ensurePrivateConversationRecord(@NonNull ChatUser targetUser,
                                                 @NonNull ChatOperationCallback<ChatConversation> callback) {
        String currentUserId = config.getCurrentUserId();
        String conversationId = ConversationIdHelper.createPrivateConversationId(currentUserId, targetUser.getUserId());

        paths.conversation(conversationId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    ChatConversation existing = snapshot.getValue(ChatConversation.class);
                    if (existing != null) {
                        existing.setConversationId(conversationId);
                        existing.setOtherUserId(targetUser.getUserId());
                        existing.setTitle(targetUser.getDisplayName());
                        existing.setAvatarUrl(targetUser.getProfileImageUrl());
                        localDb.upsertConversation(existing);
                        callback.onSuccess(existing);
                        return;
                    }
                }

                long now = System.currentTimeMillis();
                Map<String, Boolean> participants = new HashMap<>();
                participants.put(DatabasePaths.sanitizeKey(currentUserId), true);
                participants.put(DatabasePaths.sanitizeKey(targetUser.getUserId()), true);

                Map<String, Object> convMap = new HashMap<>();
                convMap.put("conversationId", conversationId);
                convMap.put("type", ChatConversation.TYPE_PRIVATE);
                convMap.put("participantIds", participants);
                convMap.put("createdAt", ServerValue.TIMESTAMP);
                convMap.put("lastMessageTimestamp", now);
                convMap.put("lastMessageText", "");
                convMap.put("adminVerified", false);

                Map<String, Object> userConvSelf = new HashMap<>();
                userConvSelf.put("conversationId", conversationId);
                userConvSelf.put("type", ChatConversation.TYPE_PRIVATE);
                userConvSelf.put("otherUserId", targetUser.getUserId());
                userConvSelf.put("title", targetUser.getDisplayName());
                userConvSelf.put("avatarUrl", targetUser.getProfileImageUrl());
                userConvSelf.put("participantIds", participants);
                userConvSelf.put("lastMessageTimestamp", now);
                userConvSelf.put("lastMessageText", "");

                Map<String, Object> userConvTarget = new HashMap<>(userConvSelf);
                userConvTarget.put("otherUserId", currentUserId);
                userConvTarget.put("title", currentUserId);
                userConvTarget.put("avatarUrl", null);

                userRepository.fetchUser(currentUserId, new ChatOperationCallback<ChatUser>() {
                    @Override
                    public void onSuccess(ChatUser selfUser) {
                        userConvTarget.put("title", selfUser.getDisplayName());
                        userConvTarget.put("avatarUrl", selfUser.getProfileImageUrl());
                        writeAtomicPrivateConversation(conversationId, targetUser, participants, convMap, userConvSelf, userConvTarget, callback);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        writeAtomicPrivateConversation(conversationId, targetUser, participants, convMap, userConvSelf, userConvTarget, callback);
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
            }
        });
    }

    private void writeAtomicPrivateConversation(@NonNull String conversationId,
                                                @NonNull ChatUser targetUser,
                                                @NonNull Map<String, Boolean> participants,
                                                @NonNull Map<String, Object> convMap,
                                                @NonNull Map<String, Object> userConvSelf,
                                                @NonNull Map<String, Object> userConvTarget,
                                                @NonNull ChatOperationCallback<ChatConversation> callback) {
        String currentUserId = config.getCurrentUserId();
        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/conversations/" + conversationId, convMap);
        updates.put(root + "/userConversations/" + DatabasePaths.sanitizeKey(currentUserId) + "/" + conversationId, userConvSelf);
        updates.put(root + "/userConversations/" + DatabasePaths.sanitizeKey(targetUser.getUserId()) + "/" + conversationId, userConvTarget);

        ChatConversation localConv = new ChatConversation();
        localConv.setConversationId(conversationId);
        localConv.setType(ChatConversation.TYPE_PRIVATE);
        localConv.setTitle(targetUser.getDisplayName());
        localConv.setAvatarUrl(targetUser.getProfileImageUrl());
        localConv.setOtherUserId(targetUser.getUserId());
        localConv.setParticipantIds(participants);
        localConv.setCreatedAt(System.currentTimeMillis());
        localConv.setLastMessageTimestamp(localConv.getCreatedAt());
        localDb.upsertConversation(localConv);

        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(localConv))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR,
                                "Failed to create private conversation: " + e.getMessage(), e)));
    }

    public void getOrCreateAdminConversation(@NonNull ChatOperationCallback<ChatConversation> callback) {
        AdminChatConfig adminConfig = config.getAdminConfig();
        if (!config.getFeatureConfig().isAdminChatEnabled() || !adminConfig.isEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED,
                    "Admin/support chat is disabled or no administrator IDs are configured"));
            return;
        }

        String currentUserId = config.getCurrentUserId();
        String conversationId = ConversationIdHelper.createAdminConversationId(currentUserId);
        ChatConversation cached = localDb.getConversation(conversationId);
        if (cached != null) {
            cached.setTitle(adminConfig.getAdminDisplayName());
            cached.setAvatarUrl(adminConfig.getAdminAvatarUrl());
            cached.setAdminVerified(adminConfig.isShowVerifiedBadge());
            callback.onSuccess(cached);
            return;
        }

        paths.conversation(conversationId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    ChatConversation existing = snapshot.getValue(ChatConversation.class);
                    if (existing != null) {
                        existing.setConversationId(conversationId);
                        existing.setTitle(adminConfig.getAdminDisplayName());
                        existing.setAvatarUrl(adminConfig.getAdminAvatarUrl());
                        existing.setAdminVerified(adminConfig.isShowVerifiedBadge());
                        localDb.upsertConversation(existing);
                        callback.onSuccess(existing);
                        return;
                    }
                }

                Map<String, Boolean> participants = new HashMap<>();
                participants.put(DatabasePaths.sanitizeKey(currentUserId), true);
                for (String adminId : adminConfig.getAdminUserIds()) {
                    participants.put(DatabasePaths.sanitizeKey(adminId), true);
                }

                long now = System.currentTimeMillis();
                Map<String, Object> convMap = new HashMap<>();
                convMap.put("conversationId", conversationId);
                convMap.put("type", ChatConversation.TYPE_ADMIN);
                convMap.put("title", adminConfig.getAdminDisplayName());
                convMap.put("avatarUrl", adminConfig.getAdminAvatarUrl());
                convMap.put("adminVerified", adminConfig.isShowVerifiedBadge());
                convMap.put("participantIds", participants);
                convMap.put("createdAt", ServerValue.TIMESTAMP);
                convMap.put("lastMessageTimestamp", now);
                convMap.put("lastMessageText", "");

                String root = config.getDatabaseRootPath();
                Map<String, Object> updates = new HashMap<>();
                updates.put(root + "/conversations/" + conversationId, convMap);
                for (String uid : participants.keySet()) {
                    updates.put(root + "/userConversations/" + uid + "/" + conversationId, convMap);
                }

                ChatConversation localConv = new ChatConversation();
                localConv.setConversationId(conversationId);
                localConv.setType(ChatConversation.TYPE_ADMIN);
                localConv.setTitle(adminConfig.getAdminDisplayName());
                localConv.setAvatarUrl(adminConfig.getAdminAvatarUrl());
                localConv.setAdminVerified(adminConfig.isShowVerifiedBadge());
                localConv.setParticipantIds(participants);
                localConv.setCreatedAt(now);
                localDb.upsertConversation(localConv);

                config.getRealtimeDatabaseReference().updateChildren(updates)
                        .addOnSuccessListener(unused -> callback.onSuccess(localConv))
                        .addOnFailureListener(e -> callback.onError(
                                new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
            }
        });
    }

    public void fetchConversation(@NonNull String conversationId,
                                  @NonNull ChatOperationCallback<ChatConversation> callback) {
        ChatConversation cached = localDb.getConversation(conversationId);
        if (cached != null) {
            callback.onSuccess(cached);
            refreshConversationFromServer(conversationId, null);
            return;
        }
        refreshConversationFromServer(conversationId, callback);
    }

    private void refreshConversationFromServer(@NonNull String conversationId,
                                               @Nullable ChatOperationCallback<ChatConversation> callback) {
        paths.conversation(conversationId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ChatConversation conv = snapshot.getValue(ChatConversation.class);
                if (conv == null) {
                    if (callback != null) {
                        callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR,
                                "Conversation not found: " + conversationId));
                    }
                    return;
                }
                conv.setConversationId(conversationId);
                ChatConversation existingLocal = localDb.getConversation(conversationId);
                if (existingLocal != null) {
                    if (conv.getTitle().isEmpty()) conv.setTitle(existingLocal.getTitle());
                    if (conv.getAvatarUrl() == null) conv.setAvatarUrl(existingLocal.getAvatarUrl());
                    conv.setOtherUserId(existingLocal.getOtherUserId());
                }
                localDb.upsertConversation(conv);
                if (callback != null) {
                    callback.onSuccess(conv);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (callback != null) {
                    callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                }
            }
        });
    }

    @NonNull
    public ValueEventListener observeUserConversations(boolean archivedOnly,
                                                       @NonNull ConversationsListener listener) {
        String currentUserId = config.getCurrentUserId();

        // 1) Serve local SQLite inbox immediately with zero network wait
        List<ChatConversation> localItems = localDb.getConversations(currentUserId, archivedOnly);
        List<ChatConversation> allActive = archivedOnly
                ? localDb.getConversations(currentUserId, false) : localItems;
        int cachedUnread = 0;
        for (ChatConversation conv : allActive) {
            cachedUnread += conv.getUnreadCountForUser(currentUserId);
        }
        dispatcher.dispatchUnreadCountChanged(cachedUnread);
        listener.onConversationsUpdated(localItems);

        // 2) Keep real-time listener active for deltas and persist into local SQLite
        Query query = paths.userConversations(currentUserId).orderByChild("lastMessageTimestamp");
        ValueEventListener valueListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatConversation> toPersist = new ArrayList<>();
                List<ChatConversation> items = new ArrayList<>();
                int totalUnread = 0;
                for (DataSnapshot child : snapshot.getChildren()) {
                    ChatConversation conv = child.getValue(ChatConversation.class);
                    if (conv == null) continue;
                    conv.setConversationId(child.getKey());
                    toPersist.add(conv);
                    boolean isArchived = conv.isArchivedBy(currentUserId);
                    if (!isArchived) {
                        totalUnread += conv.getUnreadCountForUser(currentUserId);
                    }
                    if (archivedOnly == isArchived) {
                        items.add(conv);
                    }
                }
                localDb.upsertConversations(toPersist);
                Collections.sort(items, (a, b) -> Long.compare(b.getLastMessageTimestamp(), a.getLastMessageTimestamp()));
                dispatcher.dispatchUnreadCountChanged(totalUnread);
                listener.onConversationsUpdated(items);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (localDb.getConversations(currentUserId, archivedOnly).isEmpty()) {
                    listener.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                }
            }
        };
        query.addValueEventListener(valueListener);
        return valueListener;
    }

    public void removeUserConversationsListener(@NonNull ValueEventListener listener) {
        paths.userConversations(config.getCurrentUserId()).removeEventListener(listener);
    }

    public void loadInitialMessages(@NonNull String conversationId,
                                    long clearedAtMillis,
                                    @NonNull MessagesListener listener) {
        int pageSize = config.getPageSize();
        String currentUserId = config.getCurrentUserId();

        if (config.isOfflinePersistenceEnabled()) {
            try {
                paths.messages(conversationId).keepSynced(true);
            } catch (Exception ignored) {
            }
        }

        // 1) Load locally stored messages instantaneously from SQLite
        List<ChatMessage> localMessages = localDb.getRecentMessages(conversationId, currentUserId, clearedAtMillis, pageSize);
        if (!localMessages.isEmpty()) {
            boolean hasMoreLocal = localDb.countMessages(conversationId, clearedAtMillis) > pageSize;
            listener.onMessagesSnapshot(localMessages, hasMoreLocal);
            // Fetch only new delta messages created after the latest locally cached message
            long latestSyncedTs = localDb.getLatestSyncedTimestamp(conversationId);
            if (latestSyncedTs > 0) {
                fetchDeltaMessagesFromServer(conversationId, latestSyncedTs + 1L, clearedAtMillis, listener);
                return;
            }
        }

        // 2) Cold start with empty local DB for this chat -> download latest page and store in SQLite
        Query query = paths.messages(conversationId)
                .orderByChild("timestamp")
                .limitToLast(pageSize);

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatMessage> list = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    ChatMessage msg = child.getValue(ChatMessage.class);
                    if (msg == null) continue;
                    msg.setMessageId(child.getKey());
                    msg.setConversationId(conversationId);
                    msg.setLocalStatus(ChatMessageStatus.SENT);
                    localDb.upsertMessage(msg);
                    if (msg.getTimestamp() > clearedAtMillis && !msg.isDeletedForUser(currentUserId)) {
                        list.add(msg);
                    }
                }
                Collections.sort(list, (a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()));
                boolean hasMore = snapshot.getChildrenCount() >= pageSize;
                listener.onMessagesSnapshot(list, hasMore);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (localMessages.isEmpty()) {
                    listener.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                }
            }
        });
    }

    private void fetchDeltaMessagesFromServer(@NonNull String conversationId,
                                              long fromTimestamp,
                                              long clearedAtMillis,
                                              @NonNull MessagesListener listener) {
        String currentUserId = config.getCurrentUserId();
        paths.messages(conversationId)
                .orderByChild("timestamp")
                .startAt((double) Math.max(0L, fromTimestamp))
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<ChatMessage> deltas = new ArrayList<>();
                        for (DataSnapshot child : snapshot.getChildren()) {
                            ChatMessage msg = child.getValue(ChatMessage.class);
                            if (msg == null) continue;
                            msg.setMessageId(child.getKey());
                            msg.setConversationId(conversationId);
                            msg.setLocalStatus(ChatMessageStatus.SENT);
                            deltas.add(msg);
                            if (msg.getTimestamp() > clearedAtMillis && !msg.isDeletedForUser(currentUserId)) {
                                listener.onMessageChanged(msg);
                            }
                        }
                        if (!deltas.isEmpty()) {
                            localDb.upsertMessages(deltas);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                    }
                });
    }

    public void loadOlderMessages(@NonNull String conversationId,
                                  long oldestTimestamp,
                                  @NonNull String oldestMessageId,
                                  long clearedAtMillis,
                                  @NonNull MessagesListener listener) {
        int pageSize = config.getPageSize();
        String currentUserId = config.getCurrentUserId();

        List<ChatMessage> localOlder = localDb.getOlderMessages(
                conversationId, currentUserId, oldestTimestamp, clearedAtMillis, pageSize);
        if (localOlder.size() >= pageSize) {
            listener.onMessagesSnapshot(localOlder, true);
            return;
        }

        Query query = paths.messages(conversationId)
                .orderByChild("timestamp")
                .endBefore((double) oldestTimestamp, oldestMessageId)
                .limitToLast(pageSize);

        query.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatMessage> older = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    ChatMessage msg = child.getValue(ChatMessage.class);
                    if (msg == null) continue;
                    msg.setMessageId(child.getKey());
                    msg.setConversationId(conversationId);
                    msg.setLocalStatus(ChatMessageStatus.SENT);
                    localDb.upsertMessage(msg);
                    if (msg.getTimestamp() > clearedAtMillis && !msg.isDeletedForUser(currentUserId)) {
                        older.add(msg);
                    }
                }
                if (older.isEmpty() && !localOlder.isEmpty()) {
                    listener.onMessagesSnapshot(localOlder, false);
                    return;
                }
                Collections.sort(older, (a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()));
                boolean hasMore = snapshot.getChildrenCount() >= pageSize;
                listener.onMessagesSnapshot(older, hasMore);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (!localOlder.isEmpty()) {
                    listener.onMessagesSnapshot(localOlder, false);
                } else {
                    listener.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                }
            }
        });
    }

    @NonNull
    public ChildEventListener observeRealtimeMessages(@NonNull String conversationId,
                                                      long fromTimestamp,
                                                      @NonNull MessagesListener listener) {
        Set<String> seenLocalIds = new HashSet<>();
        Query query = paths.messages(conversationId)
                .orderByChild("timestamp")
                .startAt((double) Math.max(0L, fromTimestamp));

        ChildEventListener childListener = new ChildEventListener() {
            @Override
            public void onChildAdded(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                ChatMessage msg = snapshot.getValue(ChatMessage.class);
                if (msg == null) return;
                msg.setMessageId(snapshot.getKey());
                msg.setConversationId(conversationId);
                msg.setLocalStatus(ChatMessageStatus.SENT);
                localDb.upsertMessage(msg);

                String dedupKey = msg.getClientLocalId() != null ? msg.getClientLocalId() : msg.getMessageId();
                if (dedupKey != null && seenLocalIds.contains(dedupKey)) {
                    listener.onMessageChanged(msg);
                    return;
                }
                if (dedupKey != null) {
                    seenLocalIds.add(dedupKey);
                }
                listener.onMessageChanged(msg);

                String currentUserId = config.getCurrentUserId();
                if (!currentUserId.equals(msg.getSenderId())) {
                    dispatcher.dispatchNewMessageReceived(msg);
                    markMessageDelivered(conversationId, msg);
                }
            }

            @Override
            public void onChildChanged(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
                ChatMessage msg = snapshot.getValue(ChatMessage.class);
                if (msg == null) return;
                msg.setMessageId(snapshot.getKey());
                msg.setConversationId(conversationId);
                msg.setLocalStatus(ChatMessageStatus.SENT);
                localDb.upsertMessage(msg);
                listener.onMessageChanged(msg);
            }

            @Override
            public void onChildRemoved(@NonNull DataSnapshot snapshot) {
                if (snapshot.getKey() != null) {
                    localDb.deleteMessageRow(snapshot.getKey());
                    listener.onMessageRemoved(snapshot.getKey());
                }
            }

            @Override
            public void onChildMoved(@NonNull DataSnapshot snapshot, @Nullable String previousChildName) {
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                listener.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
            }
        };
        query.addChildEventListener(childListener);
        return childListener;
    }

    public void removeMessagesListener(@NonNull String conversationId, @NonNull ChildEventListener listener) {
        paths.messages(conversationId).removeEventListener(listener);
    }

    @NonNull
    public ChatMessage sendTextMessage(@NonNull ChatConversation conversation,
                                       @NonNull String rawText,
                                       @Nullable ChatMessage replyTo,
                                       boolean isForwarded,
                                       @Nullable String forwardedFromConvId,
                                       @NonNull ChatOperationCallback<ChatMessage> callback) {
        String text = rawText.trim();
        String currentUserId = config.getCurrentUserId();
        ChatMessage pending = new ChatMessage();
        String clientLocalId = UUID.randomUUID().toString();
        DatabaseReference newMsgRef = paths.messages(conversation.getConversationId()).push();
        String messageId = newMsgRef.getKey() != null ? newMsgRef.getKey() : clientLocalId;

        pending.setMessageId(messageId);
        pending.setConversationId(conversation.getConversationId());
        pending.setSenderId(currentUserId);
        pending.setSenderName(currentUserId);
        pending.setText(text);
        pending.setTimestamp(System.currentTimeMillis());
        pending.setClientLocalId(clientLocalId);
        pending.setForwarded(isForwarded);
        pending.setForwardedFromConversationId(forwardedFromConvId);
        pending.setLocalStatus(ChatMessageStatus.SENDING);

        if (replyTo != null && config.getFeatureConfig().isReplyingMessagesEnabled()) {
            pending.setReplyToMessageId(replyTo.getMessageId());
            pending.setReplyToSenderName(replyTo.getSenderName());
            pending.setReplyToText(replyTo.getText());
        }

        if (text.isEmpty()) {
            ChatError err = new ChatError(ChatError.Code.VALIDATION_ERROR, "Message text cannot be empty");
            pending.setLocalStatus(ChatMessageStatus.FAILED);
            callback.onError(err);
            return pending;
        }

        ChatUser cachedSelf = userRepository.getCachedUser(currentUserId);
        if (cachedSelf != null) {
            pending.setSenderName(cachedSelf.getDisplayName());
        }

        // Persist message + conversation preview + pending outbox immediately in SQLite (works 100% offline)
        localDb.upsertMessage(pending);
        localDb.updateConversationLastMessage(
                conversation.getConversationId(),
                messageId,
                text,
                currentUserId,
                pending.getTimestamp()
        );
        localDb.enqueueOutboxMessage(conversation, pending);

        if (cachedSelf != null) {
            commitMessageWrite(conversation, pending, callback);
        } else {
            userRepository.fetchUser(currentUserId, new ChatOperationCallback<ChatUser>() {
                @Override
                public void onSuccess(ChatUser self) {
                    pending.setSenderName(self.getDisplayName());
                    localDb.upsertMessage(pending);
                    localDb.enqueueOutboxMessage(conversation, pending);
                    commitMessageWrite(conversation, pending, callback);
                }

                @Override
                public void onError(@NonNull ChatError error) {
                    commitMessageWrite(conversation, pending, callback);
                }
            });
        }

        return pending;
    }

    private void commitMessageWrite(@NonNull ChatConversation conversation,
                                    @NonNull ChatMessage pending,
                                    @NonNull ChatOperationCallback<ChatMessage> callback) {
        Map<String, Object> updates = buildMessageWriteUpdates(conversation, pending);
        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    pending.setLocalStatus(ChatMessageStatus.SENT);
                    localDb.updateMessageLocalStatus(pending.getMessageId(), ChatMessageStatus.SENT);
                    if (pending.getClientLocalId() != null) {
                        localDb.removeOutboxItem(pending.getClientLocalId());
                    }
                    dispatcher.dispatchMessageSent(pending);
                    callback.onSuccess(pending);
                })
                .addOnFailureListener(e -> {
                    boolean isPermissionDenied = e instanceof DatabaseException
                            && e.getMessage() != null
                            && e.getMessage().toLowerCase(Locale.US).contains("permission");
                    if (isPermissionDenied) {
                        pending.setLocalStatus(ChatMessageStatus.FAILED);
                        localDb.updateMessageLocalStatus(pending.getMessageId(), ChatMessageStatus.FAILED);
                        if (pending.getClientLocalId() != null) {
                            localDb.removeOutboxItem(pending.getClientLocalId());
                        }
                        ChatError err = new ChatError(ChatError.Code.PERMISSION_DENIED,
                                "Permission denied sending message: " + e.getMessage(), e);
                        dispatcher.dispatchMessageFailed(pending, err);
                        callback.onError(err);
                    } else {
                        // Keep message queued in pending_outbox with SENDING status (clock icon) until reconnect
                        pending.setLocalStatus(ChatMessageStatus.SENDING);
                        localDb.updateMessageLocalStatus(pending.getMessageId(), ChatMessageStatus.SENDING);
                    }
                });
    }

    @NonNull
    private Map<String, Object> buildMessageWriteUpdates(@NonNull ChatConversation conversation,
                                                         @NonNull ChatMessage pending) {
        String conversationId = conversation.getConversationId();
        String messageId = pending.getMessageId();
        String currentUserId = config.getCurrentUserId();
        String root = config.getDatabaseRootPath();

        Map<String, Object> msgMap = new HashMap<>();
        msgMap.put("messageId", messageId);
        msgMap.put("conversationId", conversationId);
        msgMap.put("senderId", currentUserId);
        msgMap.put("senderName", pending.getSenderName());
        msgMap.put("text", pending.getText());
        msgMap.put("timestamp", ServerValue.TIMESTAMP);
        msgMap.put("edited", false);
        msgMap.put("deletedForEveryone", false);
        msgMap.put("clientLocalId", pending.getClientLocalId());
        msgMap.put("forwarded", pending.isForwarded());
        if (pending.getForwardedFromConversationId() != null) {
            msgMap.put("forwardedFromConversationId", pending.getForwardedFromConversationId());
        }
        if (pending.getReplyToMessageId() != null) {
            msgMap.put("replyToMessageId", pending.getReplyToMessageId());
            msgMap.put("replyToSenderName", pending.getReplyToSenderName());
            msgMap.put("replyToText", pending.getReplyToText());
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/messages/" + conversationId + "/" + messageId, msgMap);
        updates.put(root + "/conversations/" + conversationId + "/lastMessageId", messageId);
        updates.put(root + "/conversations/" + conversationId + "/lastMessageText", pending.getText());
        updates.put(root + "/conversations/" + conversationId + "/lastMessageSenderId", currentUserId);
        updates.put(root + "/conversations/" + conversationId + "/lastMessageTimestamp", ServerValue.TIMESTAMP);

        for (String participantKey : conversation.getParticipantIds().keySet()) {
            String userSummaryPrefix = root + "/userConversations/" + participantKey + "/" + conversationId;
            updates.put(userSummaryPrefix + "/lastMessageId", messageId);
            updates.put(userSummaryPrefix + "/lastMessageText", pending.getText());
            updates.put(userSummaryPrefix + "/lastMessageSenderId", currentUserId);
            updates.put(userSummaryPrefix + "/lastMessageTimestamp", ServerValue.TIMESTAMP);
            if (!participantKey.equals(DatabasePaths.sanitizeKey(currentUserId))) {
                updates.put(userSummaryPrefix + "/unreadCounts/" + participantKey, ServerValue.increment(1));
                updates.put(root + "/conversations/" + conversationId + "/unreadCounts/" + participantKey, ServerValue.increment(1));
            }
        }
        return updates;
    }

    /**
     * Flushes all locally queued offline messages to Firebase RTDB sequentially.
     * Automatically invoked on RTDB reconnect and via ChatSDK.syncNow().
     */
    public void flushPendingOutbox() {
        List<LocalChatDatabase.OutboxItem> queue = localDb.getPendingOutboxItems();
        if (queue.isEmpty() || !isFlushingOutbox.compareAndSet(false, true)) {
            return;
        }
        flushNextOutboxItem(queue, 0);
    }

    private void flushNextOutboxItem(@NonNull List<LocalChatDatabase.OutboxItem> queue, int index) {
        if (index >= queue.size()) {
            isFlushingOutbox.set(false);
            return;
        }
        LocalChatDatabase.OutboxItem item = queue.get(index);
        try {
            JSONObject obj = new JSONObject(item.payloadJson);
            ChatMessage msg = new ChatMessage();
            msg.setMessageId(obj.getString("messageId"));
            msg.setConversationId(obj.getString("conversationId"));
            msg.setSenderId(obj.getString("senderId"));
            msg.setSenderName(obj.optString("senderName", msg.getSenderId()));
            msg.setText(obj.getString("text"));
            msg.setTimestamp(obj.optLong("timestamp", item.createdAt));
            msg.setClientLocalId(obj.optString("clientLocalId", item.clientLocalId));
            msg.setForwarded(obj.optBoolean("forwarded", false));
            if (obj.has("forwardedFromConversationId")) {
                msg.setForwardedFromConversationId(obj.optString("forwardedFromConversationId", null));
            }
            if (obj.has("replyToMessageId")) {
                msg.setReplyToMessageId(obj.optString("replyToMessageId", null));
                msg.setReplyToSenderName(obj.optString("replyToSenderName", null));
                msg.setReplyToText(obj.optString("replyToText", null));
            }

            ChatConversation conv = localDb.getConversation(item.conversationId);
            if (conv == null) {
                conv = new ChatConversation();
                conv.setConversationId(item.conversationId);
            }
            Map<String, Boolean> participants = new HashMap<>(conv.getParticipantIds());
            JSONArray pArr = obj.optJSONArray("participantKeys");
            if (pArr != null) {
                for (int i = 0; i < pArr.length(); i++) {
                    String key = pArr.optString(i, "");
                    if (!key.isEmpty()) participants.put(key, true);
                }
            }
            conv.setParticipantIds(participants);

            Map<String, Object> updates = buildMessageWriteUpdates(conv, msg);
            config.getRealtimeDatabaseReference().updateChildren(updates)
                    .addOnSuccessListener(unused -> {
                        msg.setLocalStatus(ChatMessageStatus.SENT);
                        localDb.updateMessageLocalStatus(msg.getMessageId(), ChatMessageStatus.SENT);
                        localDb.removeOutboxItem(item.clientLocalId);
                        dispatcher.dispatchMessageSent(msg);
                        flushNextOutboxItem(queue, index + 1);
                    })
                    .addOnFailureListener(e -> {
                        localDb.incrementOutboxRetry(item.clientLocalId);
                        isFlushingOutbox.set(false);
                    });
        } catch (Exception e) {
            localDb.removeOutboxItem(item.clientLocalId);
            flushNextOutboxItem(queue, index + 1);
        }
    }

    public void markMessageDelivered(@NonNull String conversationId, @NonNull ChatMessage msg) {
        if (!config.getFeatureConfig().isDeliveryReceiptsEnabled()) return;
        String currentUserId = config.getCurrentUserId();
        String uidKey = DatabasePaths.sanitizeKey(currentUserId);
        if (currentUserId.equals(msg.getSenderId()) || msg.getDeliveredTo().containsKey(uidKey)) {
            return;
        }
        msg.getDeliveredTo().put(uidKey, System.currentTimeMillis());
        localDb.upsertMessage(msg);
        paths.message(conversationId, msg.getMessageId())
                .child("deliveredTo")
                .child(uidKey)
                .setValue(ServerValue.TIMESTAMP)
                .addOnSuccessListener(unused ->
                        dispatcher.dispatchMessageDelivered(conversationId, msg.getMessageId(), currentUserId));
    }

    public void markMessageRead(@NonNull String conversationId, @NonNull ChatMessage msg) {
        ChatFeatureConfig features = config.getFeatureConfig();
        if (!features.isPrivacySendReadReceipts()) return;
        String currentUserId = config.getCurrentUserId();
        String uidKey = DatabasePaths.sanitizeKey(currentUserId);
        if (currentUserId.equals(msg.getSenderId()) || msg.getReadBy().containsKey(uidKey)) {
            return;
        }
        long now = System.currentTimeMillis();
        msg.getReadBy().put(uidKey, now);
        Map<String, Object> receiptUpdates = new HashMap<>();
        receiptUpdates.put("readBy/" + uidKey, ServerValue.TIMESTAMP);
        if (features.isDeliveryReceiptsEnabled() && !msg.getDeliveredTo().containsKey(uidKey)) {
            msg.getDeliveredTo().put(uidKey, now);
            receiptUpdates.put("deliveredTo/" + uidKey, ServerValue.TIMESTAMP);
        }
        localDb.upsertMessage(msg);
        paths.message(conversationId, msg.getMessageId())
                .updateChildren(receiptUpdates)
                .addOnSuccessListener(unused ->
                        dispatcher.dispatchMessageRead(conversationId, msg.getMessageId(), currentUserId));
    }

    public void resetUnreadCount(@NonNull String conversationId) {
        String uidKey = DatabasePaths.sanitizeKey(config.getCurrentUserId());
        localDb.updateConversationUnreadCount(conversationId, uidKey, 0);
        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/conversations/" + conversationId + "/unreadCounts/" + uidKey, 0);
        updates.put(root + "/userConversations/" + uidKey + "/" + conversationId + "/unreadCounts/" + uidKey, 0);
        config.getRealtimeDatabaseReference().updateChildren(updates);
    }

    public void editMessage(@NonNull String conversationId,
                            @NonNull String messageId,
                            @NonNull String newText,
                            @NonNull ChatOperationCallback<Void> callback) {
        if (!config.getFeatureConfig().isEditingMessagesEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED, "Message editing is disabled"));
            return;
        }
        String trimmed = newText.trim();
        if (trimmed.isEmpty()) {
            callback.onError(new ChatError(ChatError.Code.VALIDATION_ERROR, "Edited message cannot be empty"));
            return;
        }
        ChatMessage cached = localDb.getMessage(messageId);
        if (cached != null) {
            cached.setText(trimmed);
            cached.setEdited(true);
            cached.setEditedAt(System.currentTimeMillis());
            localDb.upsertMessage(cached);
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("text", trimmed);
        updates.put("edited", true);
        updates.put("editedAt", ServerValue.TIMESTAMP);
        paths.message(conversationId, messageId).updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void deleteMessageForMe(@NonNull String conversationId,
                                   @NonNull String messageId,
                                   @NonNull ChatOperationCallback<Void> callback) {
        String uidKey = DatabasePaths.sanitizeKey(config.getCurrentUserId());
        ChatMessage cached = localDb.getMessage(messageId);
        if (cached != null) {
            cached.getDeletedFor().put(uidKey, true);
            localDb.upsertMessage(cached);
        }
        paths.message(conversationId, messageId)
                .child("deletedFor")
                .child(uidKey)
                .setValue(true)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void deleteMessageForEveryone(@NonNull String conversationId,
                                         @NonNull String messageId,
                                         @NonNull ChatOperationCallback<Void> callback) {
        if (!config.getFeatureConfig().isDeletingMessagesEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED, "Message deletion is disabled"));
            return;
        }
        ChatMessage cached = localDb.getMessage(messageId);
        if (cached != null) {
            cached.setDeletedForEveryone(true);
            cached.setText("This message was deleted");
            localDb.upsertMessage(cached);
        }
        Map<String, Object> updates = new HashMap<>();
        updates.put("deletedForEveryone", true);
        updates.put("text", "This message was deleted");
        paths.message(conversationId, messageId).updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void toggleReaction(@NonNull String conversationId,
                               @NonNull ChatMessage message,
                               @NonNull String emoji,
                               @NonNull ChatOperationCallback<Void> callback) {
        if (!config.getFeatureConfig().isReactionsEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED, "Reactions are disabled"));
            return;
        }
        String uidKey = DatabasePaths.sanitizeKey(config.getCurrentUserId());
        String existing = message.getReactions().get(uidKey);
        Object nextValue = emoji.equals(existing) ? null : emoji;
        if (nextValue == null) {
            message.getReactions().remove(uidKey);
        } else {
            message.getReactions().put(uidKey, emoji);
        }
        localDb.upsertMessage(message);

        paths.message(conversationId, message.getMessageId())
                .child("reactions")
                .child(uidKey)
                .setValue(nextValue)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void togglePinMessage(@NonNull String conversationId,
                                 @Nullable String messageId,
                                 @NonNull ChatOperationCallback<Void> callback) {
        if (!config.getFeatureConfig().isPinningMessagesEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED, "Message pinning is disabled"));
            return;
        }
        localDb.updateConversationPinned(conversationId, messageId);
        paths.conversation(conversationId).child("pinnedMessageId").setValue(messageId)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void toggleStarMessage(@NonNull String conversationId,
                                  @NonNull ChatMessage message,
                                  boolean star,
                                  @NonNull ChatOperationCallback<Void> callback) {
        if (!config.getFeatureConfig().isStarredMessagesEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED, "Starred messages are disabled"));
            return;
        }
        String currentUserId = config.getCurrentUserId();
        String uidKey = DatabasePaths.sanitizeKey(currentUserId);
        if (star) {
            message.getStarredBy().put(uidKey, true);
        } else {
            message.getStarredBy().remove(uidKey);
        }
        localDb.upsertMessage(message);
        localDb.setStarredMessage(message, star);

        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/messages/" + conversationId + "/" + message.getMessageId() + "/starredBy/" + uidKey,
                star ? true : null);
        if (star) {
            Map<String, Object> starMeta = new HashMap<>();
            starMeta.put("messageId", message.getMessageId());
            starMeta.put("conversationId", conversationId);
            starMeta.put("senderId", message.getSenderId());
            starMeta.put("senderName", message.getSenderName());
            starMeta.put("text", message.getText());
            starMeta.put("timestamp", message.getTimestamp());
            updates.put(root + "/starredMessages/" + uidKey + "/" + conversationId + "/" + message.getMessageId(), starMeta);
        } else {
            updates.put(root + "/starredMessages/" + uidKey + "/" + conversationId + "/" + message.getMessageId(), null);
        }

        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void setMuted(@NonNull String conversationId, boolean muted, @NonNull ChatOperationCallback<Void> callback) {
        String uidKey = DatabasePaths.sanitizeKey(config.getCurrentUserId());
        localDb.updateConversationMute(conversationId, uidKey, muted);
        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/conversations/" + conversationId + "/mutedBy/" + uidKey, muted);
        updates.put(root + "/userConversations/" + uidKey + "/" + conversationId + "/mutedBy/" + uidKey, muted);
        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void setArchived(@NonNull String conversationId, boolean archived, @NonNull ChatOperationCallback<Void> callback) {
        String uidKey = DatabasePaths.sanitizeKey(config.getCurrentUserId());
        localDb.updateConversationArchive(conversationId, uidKey, archived);
        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/conversations/" + conversationId + "/archivedBy/" + uidKey, archived);
        updates.put(root + "/userConversations/" + uidKey + "/" + conversationId + "/archivedBy/" + uidKey, archived);
        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void clearConversationHistory(@NonNull String conversationId, @NonNull ChatOperationCallback<Void> callback) {
        String uidKey = DatabasePaths.sanitizeKey(config.getCurrentUserId());
        localDb.updateConversationClearedAt(conversationId, uidKey, System.currentTimeMillis());
        localDb.deleteMessagesForConversation(conversationId);

        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/conversations/" + conversationId + "/clearedAt/" + uidKey, ServerValue.TIMESTAMP);
        updates.put(root + "/userConversations/" + uidKey + "/" + conversationId + "/clearedAt/" + uidKey, ServerValue.TIMESTAMP);
        updates.put(root + "/userConversations/" + uidKey + "/" + conversationId + "/lastMessageText", "");
        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void setTyping(@NonNull String conversationId, boolean typing) {
        if (!config.getFeatureConfig().isTypingIndicatorsEnabled()) return;
        DatabaseReference typingRef = paths.typingUser(conversationId, config.getCurrentUserId());
        if (typing) {
            typingRef.onDisconnect().removeValue();
            typingRef.setValue(ServerValue.TIMESTAMP);
        } else {
            typingRef.removeValue();
        }
    }

    public void blockUser(@NonNull String targetUserId, @NonNull ChatOperationCallback<Void> callback) {
        if (!config.getFeatureConfig().isBlockingEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED, "Blocking is disabled"));
            return;
        }
        localDb.setBlockedUser(targetUserId, true);
        paths.blockedUser(config.getCurrentUserId(), targetUserId).setValue(true)
                .addOnSuccessListener(unused -> {
                    dispatcher.dispatchUserBlocked(targetUserId);
                    callback.onSuccess(null);
                })
                .addOnFailureListener(e -> callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void unblockUser(@NonNull String targetUserId, @NonNull ChatOperationCallback<Void> callback) {
        localDb.setBlockedUser(targetUserId, false);
        paths.blockedUser(config.getCurrentUserId(), targetUserId).removeValue()
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void checkBlockedEitherWay(@NonNull String userA,
                                      @NonNull String userB,
                                      @NonNull ChatOperationCallback<Boolean> callback) {
        paths.blockedUser(userA, userB).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapA) {
                if (Boolean.TRUE.equals(snapA.getValue(Boolean.class))) {
                    localDb.setBlockedUser(userB, true);
                    callback.onSuccess(true);
                    return;
                }
                paths.blockedUser(userB, userA).addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapB) {
                        callback.onSuccess(Boolean.TRUE.equals(snapB.getValue(Boolean.class)));
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        callback.onSuccess(false);
                    }
                });
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                callback.onSuccess(localDb.isUserBlockedLocally(userB));
            }
        });
    }

    public void reportUser(@NonNull String targetUserId,
                           @Nullable String conversationId,
                           @NonNull String reason,
                           @NonNull ChatOperationCallback<Void> callback) {
        if (!config.getFeatureConfig().isReportingEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED, "Reporting is disabled"));
            return;
        }
        String cleanReason = reason.trim();
        if (cleanReason.isEmpty()) {
            callback.onError(new ChatError(ChatError.Code.VALIDATION_ERROR, "Report reason cannot be empty"));
            return;
        }
        Map<String, Object> report = new HashMap<>();
        report.put("reporterId", config.getCurrentUserId());
        report.put("reportedUserId", targetUserId);
        report.put("conversationId", conversationId);
        report.put("reason", cleanReason);
        report.put("createdAt", ServerValue.TIMESTAMP);

        paths.reports().push().setValue(report)
                .addOnSuccessListener(unused -> {
                    dispatcher.dispatchUserReported(targetUserId, cleanReason);
                    callback.onSuccess(null);
                })
                .addOnFailureListener(e -> callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void loadBlockedUsers(@NonNull ChatOperationCallback<List<String>> callback) {
        List<String> localIds = localDb.getBlockedUsers();
        if (!localIds.isEmpty()) {
            callback.onSuccess(localIds);
        }
        paths.blockedUsers(config.getCurrentUserId()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> ids = new ArrayList<>();
                for (DataSnapshot child : snapshot.getChildren()) {
                    if (Boolean.TRUE.equals(child.getValue(Boolean.class)) && child.getKey() != null) {
                        ids.add(child.getKey());
                    }
                }
                localDb.replaceBlockedUsers(ids);
                callback.onSuccess(ids);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (localIds.isEmpty()) {
                    callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                }
            }
        });
    }

    public void loadStarredMessages(@NonNull ChatOperationCallback<List<ChatMessage>> callback) {
        List<ChatMessage> localList = localDb.getStarredMessages();
        if (!localList.isEmpty()) {
            callback.onSuccess(localList);
        }
        paths.starredMessages(config.getCurrentUserId()).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<ChatMessage> list = new ArrayList<>();
                for (DataSnapshot convSnap : snapshot.getChildren()) {
                    for (DataSnapshot msgSnap : convSnap.getChildren()) {
                        ChatMessage msg = msgSnap.getValue(ChatMessage.class);
                        if (msg != null) {
                            list.add(msg);
                        }
                    }
                }
                Collections.sort(list, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                localDb.replaceStarredMessages(list);
                callback.onSuccess(list);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                if (localList.isEmpty()) {
                    callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                }
            }
        });
    }

    public void searchMessages(@Nullable String conversationId,
                               @NonNull String queryText,
                               @NonNull ChatOperationCallback<List<ChatMessage>> callback) {
        String q = queryText.trim().toLowerCase(Locale.getDefault());
        if (q.isEmpty()) {
            callback.onSuccess(Collections.emptyList());
            return;
        }
        String currentUserId = config.getCurrentUserId();

        // 1) Immediate offline SQLite search across all locally persisted history
        List<ChatMessage> localMatches = localDb.searchMessages(conversationId, queryText, currentUserId);
        if (!localMatches.isEmpty()) {
            callback.onSuccess(localMatches);
        }

        // 2) Refresh/merge from server if online
        if (conversationId != null && !conversationId.trim().isEmpty()) {
            paths.messages(conversationId).limitToLast(200)
                    .addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot snapshot) {
                            Map<String, ChatMessage> merged = new LinkedHashMap<>();
                            for (ChatMessage m : localMatches) {
                                merged.put(m.getMessageId(), m);
                            }
                            List<ChatMessage> toCache = new ArrayList<>();
                            for (DataSnapshot child : snapshot.getChildren()) {
                                ChatMessage msg = child.getValue(ChatMessage.class);
                                if (msg == null) continue;
                                msg.setMessageId(child.getKey());
                                msg.setConversationId(conversationId);
                                msg.setLocalStatus(ChatMessageStatus.SENT);
                                toCache.add(msg);
                                if (!msg.isDeletedForEveryone()
                                        && !msg.isDeletedForUser(currentUserId)
                                        && msg.getText().toLowerCase(Locale.getDefault()).contains(q)) {
                                    merged.put(msg.getMessageId(), msg);
                                }
                            }
                            localDb.upsertMessages(toCache);
                            List<ChatMessage> out = new ArrayList<>(merged.values());
                            Collections.sort(out, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                            callback.onSuccess(out);
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            if (localMatches.isEmpty()) {
                                callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                            }
                        }
                    });
        } else {
            paths.userConversations(currentUserId).addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot convSnap) {
                    List<String> convIds = new ArrayList<>();
                    for (DataSnapshot child : convSnap.getChildren()) {
                        if (child.getKey() != null) convIds.add(child.getKey());
                    }
                    if (convIds.isEmpty()) {
                        callback.onSuccess(localMatches);
                        return;
                    }
                    Map<String, ChatMessage> merged = Collections.synchronizedMap(new LinkedHashMap<>());
                    for (ChatMessage m : localMatches) {
                        merged.put(m.getMessageId(), m);
                    }
                    final int[] remaining = {convIds.size()};
                    for (String cid : convIds) {
                        paths.messages(cid).limitToLast(200)
                                .addListenerForSingleValueEvent(new ValueEventListener() {
                                    @Override
                                    public void onDataChange(@NonNull DataSnapshot msgSnap) {
                                        List<ChatMessage> cacheBatch = new ArrayList<>();
                                        for (DataSnapshot c : msgSnap.getChildren()) {
                                            ChatMessage msg = c.getValue(ChatMessage.class);
                                            if (msg == null) continue;
                                            msg.setMessageId(c.getKey());
                                            msg.setConversationId(cid);
                                            msg.setLocalStatus(ChatMessageStatus.SENT);
                                            cacheBatch.add(msg);
                                            if (!msg.isDeletedForEveryone()
                                                    && !msg.isDeletedForUser(currentUserId)
                                                    && msg.getText().toLowerCase(Locale.getDefault()).contains(q)) {
                                                merged.put(msg.getMessageId(), msg);
                                            }
                                        }
                                        localDb.upsertMessages(cacheBatch);
                                        if (--remaining[0] == 0) {
                                            List<ChatMessage> out = new ArrayList<>(merged.values());
                                            Collections.sort(out, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                                            callback.onSuccess(out);
                                        }
                                    }

                                    @Override
                                    public void onCancelled(@NonNull DatabaseError error) {
                                        if (--remaining[0] == 0) {
                                            List<ChatMessage> out = new ArrayList<>(merged.values());
                                            Collections.sort(out, (a, b) -> Long.compare(b.getTimestamp(), a.getTimestamp()));
                                            callback.onSuccess(out);
                                        }
                                    }
                                });
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    if (localMatches.isEmpty()) {
                        callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR, error.getMessage(), error.toException()));
                    }
                }
            });
        }
    }
}
