package com.CROWPRODUCTION.chatlibrary;

import android.content.Context;

import androidx.annotation.NonNull;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.firestore.CollectionReference;

/**
 * Immutable top-level configuration object used to initialize CrowProduction Chat SDK.
 */
public class ChatSDKConfig {

    private final Context applicationContext;
    private final String currentUserId;
    private final CollectionReference firestoreUsersReference;
    private final DatabaseReference realtimeDatabaseReference;
    private final String databaseRootPath;
    private final FirestoreUserSchema userSchema;
    private final ChatFeatureConfig featureConfig;
    private final ChatThemeConfig themeConfig;
    private final AdminChatConfig adminConfig;
    private final NotificationConfig notificationConfig;
    private final int pageSize;
    private final boolean offlinePersistenceEnabled;
    private final boolean keepLocalCacheOnShutdown;

    private ChatSDKConfig(Builder builder) {
        this.applicationContext = builder.context.getApplicationContext();
        this.currentUserId = builder.currentUserId.trim();
        this.firestoreUsersReference = builder.firestoreUsersReference;
        this.realtimeDatabaseReference = builder.realtimeDatabaseReference;
        this.databaseRootPath = builder.databaseRootPath;
        this.userSchema = builder.userSchema;
        this.featureConfig = builder.featureConfig;
        this.themeConfig = builder.themeConfig;
        this.adminConfig = builder.adminConfig;
        this.notificationConfig = builder.notificationConfig;
        this.pageSize = builder.pageSize;
        this.offlinePersistenceEnabled = builder.offlinePersistenceEnabled;
        this.keepLocalCacheOnShutdown = builder.keepLocalCacheOnShutdown;
    }

    @NonNull public Context getApplicationContext() { return applicationContext; }
    @NonNull public String getCurrentUserId() { return currentUserId; }
    @NonNull public CollectionReference getFirestoreUsersReference() { return firestoreUsersReference; }
    @NonNull public DatabaseReference getRealtimeDatabaseReference() { return realtimeDatabaseReference; }
    @NonNull public String getDatabaseRootPath() { return databaseRootPath; }
    @NonNull public FirestoreUserSchema getUserSchema() { return userSchema; }
    @NonNull public ChatFeatureConfig getFeatureConfig() { return featureConfig; }
    @NonNull public ChatThemeConfig getThemeConfig() { return themeConfig; }
    @NonNull public AdminChatConfig getAdminConfig() { return adminConfig; }
    @NonNull public NotificationConfig getNotificationConfig() { return notificationConfig; }
    public int getPageSize() { return pageSize; }
    public boolean isOfflinePersistenceEnabled() { return offlinePersistenceEnabled; }
    public boolean isKeepLocalCacheOnShutdown() { return keepLocalCacheOnShutdown; }

    public static class Builder {
        private final Context context;
        private final String currentUserId;
        private final CollectionReference firestoreUsersReference;
        private final DatabaseReference realtimeDatabaseReference;

        private String databaseRootPath = "crowproduction_chat";
        private FirestoreUserSchema userSchema = FirestoreUserSchema.defaults();
        private ChatFeatureConfig featureConfig = ChatFeatureConfig.defaults();
        private ChatThemeConfig themeConfig = ChatThemeConfig.defaults();
        private AdminChatConfig adminConfig = AdminChatConfig.disabled();
        private NotificationConfig notificationConfig = NotificationConfig.defaults();
        private int pageSize = 30;
        private boolean offlinePersistenceEnabled = true;
        private boolean keepLocalCacheOnShutdown = true;

        public Builder(@NonNull Context context,
                       @NonNull String currentUserId,
                       @NonNull CollectionReference firestoreUsersReference,
                       @NonNull DatabaseReference realtimeDatabaseReference) {
            if (currentUserId.trim().isEmpty()) {
                throw new IllegalArgumentException("currentUserId cannot be empty");
            }
            this.context = context;
            this.currentUserId = currentUserId;
            this.firestoreUsersReference = firestoreUsersReference;
            this.realtimeDatabaseReference = realtimeDatabaseReference;
        }

        public Builder setDatabaseRootPath(@NonNull String databaseRootPath) {
            String clean = databaseRootPath.trim();
            while (clean.startsWith("/")) clean = clean.substring(1);
            while (clean.endsWith("/")) clean = clean.substring(0, clean.length() - 1);
            this.databaseRootPath = clean.isEmpty() ? "crowproduction_chat" : clean;
            return this;
        }

        public Builder setUserSchema(@NonNull FirestoreUserSchema userSchema) {
            this.userSchema = userSchema;
            return this;
        }

        public Builder setFeatureConfig(@NonNull ChatFeatureConfig featureConfig) {
            this.featureConfig = featureConfig;
            return this;
        }

        public Builder setThemeConfig(@NonNull ChatThemeConfig themeConfig) {
            this.themeConfig = themeConfig;
            return this;
        }

        public Builder setAdminConfig(@NonNull AdminChatConfig adminConfig) {
            this.adminConfig = adminConfig;
            return this;
        }

        public Builder setNotificationConfig(@NonNull NotificationConfig notificationConfig) {
            this.notificationConfig = notificationConfig;
            return this;
        }

        public Builder setPageSize(int pageSize) {
            this.pageSize = Math.max(10, Math.min(100, pageSize));
            return this;
        }

        public Builder setOfflinePersistenceEnabled(boolean enabled) {
            this.offlinePersistenceEnabled = enabled;
            return this;
        }

        public Builder setKeepLocalCacheOnShutdown(boolean keepLocalCacheOnShutdown) {
            this.keepLocalCacheOnShutdown = keepLocalCacheOnShutdown;
            return this;
        }

        public ChatSDKConfig build() {
            return new ChatSDKConfig(this);
        }
    }
}
