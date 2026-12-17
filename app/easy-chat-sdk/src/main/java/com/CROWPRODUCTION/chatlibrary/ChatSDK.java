package com.CROWPRODUCTION.chatlibrary;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.callbacks.ChatEventCallback;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOpenCallback;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.callbacks.ContactProvider;
import com.CROWPRODUCTION.chatlibrary.internal.CallbackDispatcher;
import com.CROWPRODUCTION.chatlibrary.internal.ChatRepository;
import com.CROWPRODUCTION.chatlibrary.internal.DatabasePaths;
import com.CROWPRODUCTION.chatlibrary.internal.GroupRepository;
import com.CROWPRODUCTION.chatlibrary.internal.LocalChatDatabase;
import com.CROWPRODUCTION.chatlibrary.internal.PreferencesHelper;
import com.CROWPRODUCTION.chatlibrary.internal.PresenceManager;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.internal.UserRepository;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.CROWPRODUCTION.chatlibrary.notifications.NotificationHelper;
import com.CROWPRODUCTION.chatlibrary.notifications.TokenRegistrationClient;
import com.CROWPRODUCTION.chatlibrary.ui.AdminChatActivity;
import com.CROWPRODUCTION.chatlibrary.ui.ArchivedConversationsActivity;
import com.CROWPRODUCTION.chatlibrary.ui.BlockedUsersActivity;
import com.CROWPRODUCTION.chatlibrary.ui.ChatSettingsActivity;
import com.CROWPRODUCTION.chatlibrary.ui.ContactDiscoveryActivity;
import com.CROWPRODUCTION.chatlibrary.ui.ConversationListActivity;
import com.CROWPRODUCTION.chatlibrary.ui.CreateGroupActivity;
import com.CROWPRODUCTION.chatlibrary.ui.GroupChatActivity;
import com.CROWPRODUCTION.chatlibrary.ui.NewConversationActivity;
import com.CROWPRODUCTION.chatlibrary.ui.PrivateChatActivity;
import com.CROWPRODUCTION.chatlibrary.ui.StarredMessagesActivity;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Primary public entry point for CrowProduction Chat SDK.
 */
public final class ChatSDK {

    private static volatile ChatSDK instance;
    private static boolean persistenceAttempted = false;

    private ChatSDKConfig config;
    private DatabasePaths databasePaths;
    private LocalChatDatabase localDatabase;
    private CallbackDispatcher callbackDispatcher;
    private UserRepository userRepository;
    private ChatRepository chatRepository;
    private GroupRepository groupRepository;
    private PresenceManager presenceManager;
    private PreferencesHelper preferencesHelper;
    private TokenRegistrationClient tokenRegistrationClient;

    private ChatSDK(@NonNull ChatSDKConfig config) {
        initInternal(config);
    }

    private void initInternal(@NonNull ChatSDKConfig config) {
        this.config = config;
        if (config.isOfflinePersistenceEnabled() && !persistenceAttempted) {
            persistenceAttempted = true;
            try {
                FirebaseDatabase.getInstance().setPersistenceEnabled(true);
            } catch (Exception ignored) {
                // FirebaseDatabase.setPersistenceEnabled must be called before any usage; ignore if already active
            }
        }
        this.preferencesHelper = new PreferencesHelper(config.getApplicationContext());
        this.preferencesHelper.applyStoredPrivacy(config.getFeatureConfig());

        this.databasePaths = new DatabasePaths(config.getRealtimeDatabaseReference(), config.getDatabaseRootPath());
        if (this.localDatabase != null) {
            this.localDatabase.close();
        }
        this.localDatabase = new LocalChatDatabase(config.getApplicationContext(), config.getCurrentUserId());

        if (this.callbackDispatcher == null) {
            this.callbackDispatcher = new CallbackDispatcher();
        }
        this.userRepository = new UserRepository(
                config.getFirestoreUsersReference(),
                config.getUserSchema(),
                config.getAdminConfig(),
                localDatabase
        );
        this.chatRepository = new ChatRepository(config, databasePaths, userRepository, callbackDispatcher, localDatabase);
        this.groupRepository = new GroupRepository(config, databasePaths, callbackDispatcher, localDatabase);
        if (this.presenceManager != null) {
            this.presenceManager.stop();
        }
        this.presenceManager = new PresenceManager(databasePaths, config.getCurrentUserId(), config.getFeatureConfig());
        this.presenceManager.setReconnectListener(() -> chatRepository.flushPendingOutbox());
        this.presenceManager.start();
        this.tokenRegistrationClient = new TokenRegistrationClient(config, databasePaths, callbackDispatcher);

        ThemeManager.applyNightMode(config.getThemeConfig());
        NotificationHelper.ensureNotificationChannel(config.getApplicationContext(), config.getNotificationConfig());
    }

    public static synchronized void initialize(@NonNull Context context,
                                               @NonNull String currentUserId,
                                               @NonNull CollectionReference firestoreUsersReference,
                                               @NonNull DatabaseReference realtimeDatabaseReference) {
        ChatSDKConfig config = new ChatSDKConfig.Builder(
                context,
                currentUserId,
                firestoreUsersReference,
                realtimeDatabaseReference
        ).build();
        initialize(config);
    }

    public static synchronized void initialize(@NonNull ChatSDKConfig config) {
        if (instance == null) {
            instance = new ChatSDK(config);
        } else {
            instance.initInternal(config);
        }
    }

    public static boolean isInitialized() {
        return instance != null;
    }

    @NonNull
    public static ChatSDKConfig getConfig() {
        requireInitialized();
        return instance.config;
    }

    @NonNull
    public static String getCurrentUserId() {
        requireInitialized();
        return instance.config.getCurrentUserId();
    }

    @NonNull
    public static DatabasePaths getDatabasePaths() {
        requireInitialized();
        return instance.databasePaths;
    }

    @NonNull
    public static LocalChatDatabase getLocalDatabase() {
        requireInitialized();
        return instance.localDatabase;
    }

    @NonNull
    public static CallbackDispatcher getCallbackDispatcher() {
        requireInitialized();
        return instance.callbackDispatcher;
    }

    @NonNull
    public static UserRepository getUserRepository() {
        requireInitialized();
        return instance.userRepository;
    }

    @NonNull
    public static ChatRepository getChatRepository() {
        requireInitialized();
        return instance.chatRepository;
    }

    @NonNull
    public static GroupRepository getGroupRepository() {
        requireInitialized();
        return instance.groupRepository;
    }

    @NonNull
    public static PresenceManager getPresenceManager() {
        requireInitialized();
        return instance.presenceManager;
    }

    @NonNull
    public static PreferencesHelper getPreferencesHelper() {
        requireInitialized();
        return instance.preferencesHelper;
    }

    @NonNull
    public static TokenRegistrationClient getTokenRegistrationClient() {
        requireInitialized();
        return instance.tokenRegistrationClient;
    }

    /**
     * Manually triggers flushing of queued offline messages in the local SQLite outbox.
     */
    public static void syncNow() {
        if (isInitialized()) {
            instance.chatRepository.flushPendingOutbox();
        }
    }

    /**
     * Returns the number of outgoing messages queued locally waiting for network reconnection.
     */
    public static int getPendingOutboxCount() {
        return isInitialized() ? instance.chatRepository.getPendingOutboxCount() : 0;
    }

    /**
     * Synchronously reads cached conversations from the local on-device SQLite host store.
     */
    @NonNull
    public static List<ChatConversation> getCachedConversations(boolean archivedOnly) {
        return isInitialized() ? instance.chatRepository.getCachedConversations(archivedOnly) : Collections.emptyList();
    }

    /**
     * Synchronously reads cached messages for a conversation from local SQLite storage.
     */
    @NonNull
    public static List<ChatMessage> getCachedMessages(@NonNull String conversationId, int limit) {
        return isInitialized() ? instance.chatRepository.getCachedMessages(conversationId, limit) : Collections.emptyList();
    }

    /**
     * Synchronously reads a cached user profile from local SQLite storage without network I/O.
     */
    @Nullable
    public static ChatUser getCachedUser(@NonNull String userId) {
        return isInitialized() ? instance.userRepository.getCachedUser(userId) : null;
    }

    /**
     * Clears the local on-device SQLite cache and in-memory caches (recommended on user logout).
     */
    public static void clearLocalCache() {
        if (isInitialized()) {
            instance.userRepository.clearCache();
            instance.chatRepository.clearLocalCache();
        }
    }

    public static void updateTheme(@NonNull ChatThemeConfig themeConfig) {
        requireInitialized();
        ChatSDKConfig updated = new ChatSDKConfig.Builder(
                instance.config.getApplicationContext(),
                instance.config.getCurrentUserId(),
                instance.config.getFirestoreUsersReference(),
                instance.config.getRealtimeDatabaseReference()
        )
                .setDatabaseRootPath(instance.config.getDatabaseRootPath())
                .setUserSchema(instance.config.getUserSchema())
                .setFeatureConfig(instance.config.getFeatureConfig())
                .setThemeConfig(themeConfig)
                .setAdminConfig(instance.config.getAdminConfig())
                .setNotificationConfig(instance.config.getNotificationConfig())
                .setPageSize(instance.config.getPageSize())
                .setOfflinePersistenceEnabled(instance.config.isOfflinePersistenceEnabled())
                .setKeepLocalCacheOnShutdown(instance.config.isKeepLocalCacheOnShutdown())
                .build();
        instance.config = updated;
        ThemeManager.applyNightMode(themeConfig);
    }

    public static void openChat(@NonNull Context context, @NonNull String targetUserId) {
        openChat(context, targetUserId, null);
    }

    public static void openChat(@NonNull Context context,
                                @NonNull String targetUserId,
                                @Nullable ChatOpenCallback callback) {
        if (!isInitialized()) {
            if (callback != null) {
                callback.onError(new ChatError(ChatError.Code.NOT_INITIALIZED,
                        "ChatSDK.initialize() must be called before openChat()"));
            }
            return;
        }
        instance.chatRepository.getOrCreatePrivateConversation(targetUserId,
                new ChatOperationCallback<ChatConversation>() {
                    @Override
                    public void onSuccess(ChatConversation conversation) {
                        Intent intent = new Intent(context, PrivateChatActivity.class);
                        intent.putExtra(PrivateChatActivity.EXTRA_CONVERSATION_ID, conversation.getConversationId());
                        intent.putExtra(PrivateChatActivity.EXTRA_TARGET_USER_ID, targetUserId.trim());
                        if (!(context instanceof Activity)) {
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        }
                        context.startActivity(intent);
                        if (callback != null) {
                            callback.onSuccess(conversation.getConversationId());
                        }
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        if (callback != null) {
                            callback.onError(error);
                        }
                    }
                });
    }

    public static void openConversation(@NonNull Context context, @NonNull String conversationId) {
        openConversation(context, conversationId, null);
    }

    public static void openConversation(@NonNull Context context,
                                        @NonNull String conversationId,
                                        @Nullable ChatOpenCallback callback) {
        if (!isInitialized()) {
            if (callback != null) {
                callback.onError(new ChatError(ChatError.Code.NOT_INITIALIZED,
                        "ChatSDK.initialize() must be called before openConversation()"));
            }
            return;
        }
        instance.chatRepository.fetchConversation(conversationId, new ChatOperationCallback<ChatConversation>() {
            @Override
            public void onSuccess(ChatConversation conversation) {
                Class<?> target;
                if (ChatConversation.TYPE_GROUP.equals(conversation.getType())) {
                    target = GroupChatActivity.class;
                } else if (ChatConversation.TYPE_ADMIN.equals(conversation.getType())) {
                    target = AdminChatActivity.class;
                } else {
                    target = PrivateChatActivity.class;
                }
                Intent intent = new Intent(context, target);
                intent.putExtra(PrivateChatActivity.EXTRA_CONVERSATION_ID, conversation.getConversationId());
                if (!(context instanceof Activity)) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
                context.startActivity(intent);
                if (callback != null) {
                    callback.onSuccess(conversation.getConversationId());
                }
            }

            @Override
            public void onError(@NonNull ChatError error) {
                if (callback != null) {
                    callback.onError(error);
                }
            }
        });
    }

    public static void openGroup(@NonNull Context context, @NonNull String groupId) {
        openGroup(context, groupId, null);
    }

    public static void openGroup(@NonNull Context context,
                                 @NonNull String groupId,
                                 @Nullable ChatOpenCallback callback) {
        if (!isInitialized()) {
            if (callback != null) {
                callback.onError(new ChatError(ChatError.Code.NOT_INITIALIZED,
                        "ChatSDK.initialize() must be called before openGroup()"));
            }
            return;
        }
        if (!instance.config.getFeatureConfig().isGroupChatEnabled()) {
            if (callback != null) {
                callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED,
                        "Group chat is disabled by configuration"));
            }
            return;
        }
        instance.groupRepository.fetchGroup(groupId, new ChatOperationCallback<ChatGroup>() {
            @Override
            public void onSuccess(ChatGroup group) {
                Intent intent = new Intent(context, GroupChatActivity.class);
                intent.putExtra(PrivateChatActivity.EXTRA_CONVERSATION_ID, group.getGroupId());
                if (!(context instanceof Activity)) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
                context.startActivity(intent);
                if (callback != null) {
                    callback.onSuccess(group.getGroupId());
                }
            }

            @Override
            public void onError(@NonNull ChatError error) {
                if (callback != null) {
                    callback.onError(error);
                }
            }
        });
    }

    public static void openChats(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, ConversationListActivity.class);
    }

    public static void openAdminChat(@NonNull Context context) {
        openAdminChat(context, null);
    }

    public static void openAdminChat(@NonNull Context context, @Nullable ChatOpenCallback callback) {
        if (!isInitialized()) {
            if (callback != null) {
                callback.onError(new ChatError(ChatError.Code.NOT_INITIALIZED,
                        "ChatSDK.initialize() must be called before openAdminChat()"));
            }
            return;
        }
        instance.chatRepository.getOrCreateAdminConversation(new ChatOperationCallback<ChatConversation>() {
            @Override
            public void onSuccess(ChatConversation conversation) {
                Intent intent = new Intent(context, AdminChatActivity.class);
                intent.putExtra(PrivateChatActivity.EXTRA_CONVERSATION_ID, conversation.getConversationId());
                if (!(context instanceof Activity)) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                }
                context.startActivity(intent);
                if (callback != null) {
                    callback.onSuccess(conversation.getConversationId());
                }
            }

            @Override
            public void onError(@NonNull ChatError error) {
                if (callback != null) {
                    callback.onError(error);
                }
            }
        });
    }

    public static void openNewConversation(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, NewConversationActivity.class);
    }

    public static void openContactDiscovery(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, ContactDiscoveryActivity.class);
    }

    public static void openCreateGroup(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, CreateGroupActivity.class);
    }

    public static void openChatSettings(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, ChatSettingsActivity.class);
    }

    public static void openStarredMessages(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, StarredMessagesActivity.class);
    }

    public static void openArchivedConversations(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, ArchivedConversationsActivity.class);
    }

    public static void openBlockedUsers(@NonNull Context context) {
        requireInitialized();
        launchActivity(context, BlockedUsersActivity.class);
    }

    public static void registerCallback(@NonNull ChatEventCallback callback) {
        requireInitialized();
        instance.callbackDispatcher.register(callback);
    }

    public static void unregisterCallback(@NonNull ChatEventCallback callback) {
        if (isInitialized()) {
            instance.callbackDispatcher.unregister(callback);
        }
    }

    public static void setCustomContactProvider(@Nullable ContactProvider provider) {
        requireInitialized();
        instance.userRepository.setCustomContactProvider(provider);
    }

    public static void registerFcmToken(@NonNull String fcmToken) {
        if (isInitialized()) {
            instance.tokenRegistrationClient.registerToken(fcmToken);
        }
    }

    public static void refreshAndRegisterFcmToken() {
        requireInitialized();
        FirebaseMessaging.getInstance().getToken()
                .addOnSuccessListener(token -> {
                    if (token != null && !token.trim().isEmpty()) {
                        registerFcmToken(token);
                    }
                })
                .addOnFailureListener(e -> instance.callbackDispatcher.dispatchNotificationRegistrationFailed(
                        new ChatError(ChatError.Code.NOTIFICATION_ERROR,
                                "Failed to retrieve FCM token: " + e.getMessage(), e)));
    }

    public static void handleRemoteMessage(@NonNull Context context,
                                           @Nullable Map<String, String> data,
                                           @Nullable String title,
                                           @Nullable String body) {
        NotificationHelper.handleRemoteMessage(context, data, title, body);
    }

    public static void handleNotificationIntent(@NonNull Context context, @Nullable Intent intent) {
        NotificationHelper.dispatchIntentIfFromNotification(intent);
    }

    public static void notifyNotificationClicked(@NonNull String conversationId,
                                                 @NonNull String conversationType,
                                                 @NonNull Map<String, String> payload) {
        if (isInitialized()) {
            instance.callbackDispatcher.dispatchNotificationClicked(conversationId, conversationType, payload);
        }
    }

    @Nullable
    public static String getActiveConversationId() {
        return isInitialized() ? instance.presenceManager.getActiveConversationId() : null;
    }

    public static void setOnlineStatus(boolean online) {
        if (isInitialized()) {
            instance.presenceManager.setOnline(online);
        }
    }

    public static synchronized void shutdown() {
        if (instance != null) {
            instance.presenceManager.stop();
            instance.callbackDispatcher.clear();
            instance.userRepository.clearCache();
            if (!instance.config.isKeepLocalCacheOnShutdown()) {
                instance.localDatabase.clearAllData();
            }
            instance.localDatabase.close();
            instance = null;
        }
    }

    private static void launchActivity(@NonNull Context context, @NonNull Class<?> activityClass) {
        Intent intent = new Intent(context, activityClass);
        if (!(context instanceof Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }

    private static void requireInitialized() {
        if (instance == null) {
            throw new IllegalStateException("ChatSDK.initialize(...) must be called before using CrowProduction Chat SDK.");
        }
    }
}
