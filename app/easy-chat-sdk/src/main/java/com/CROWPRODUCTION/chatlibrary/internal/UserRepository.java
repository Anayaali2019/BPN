package com.CROWPRODUCTION.chatlibrary.internal;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.AdminChatConfig;
import com.CROWPRODUCTION.chatlibrary.FirestoreUserSchema;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.callbacks.ContactProvider;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Offline-first repository for user profiles:
 * 1) Checks fast in-memory cache,
 * 2) Reads persistent local SQLite storage so screens never block on Firestore,
 * 3) Refreshes stale records silently in the background from Firestore / ContactProvider.
 */
public class UserRepository {

    private static final long CACHE_TTL_MS = 5 * 60 * 1000L;

    private final CollectionReference usersRef;
    private final FirestoreUserSchema schema;
    private final AdminChatConfig adminConfig;
    private final LocalChatDatabase localDb;
    private final Map<String, CachedUser> cache = new ConcurrentHashMap<>();
    @Nullable
    private ContactProvider customContactProvider;

    private static final class CachedUser {
        final ChatUser user;
        final long fetchedAt;

        CachedUser(ChatUser user, long fetchedAt) {
            this.user = user;
            this.fetchedAt = fetchedAt;
        }

        boolean isExpired() {
            return System.currentTimeMillis() - fetchedAt > CACHE_TTL_MS;
        }
    }

    public UserRepository(@NonNull CollectionReference usersRef,
                          @NonNull FirestoreUserSchema schema,
                          @NonNull AdminChatConfig adminConfig,
                          @NonNull LocalChatDatabase localDb) {
        this.usersRef = usersRef;
        this.schema = schema;
        this.adminConfig = adminConfig;
        this.localDb = localDb;
    }

    public void setCustomContactProvider(@Nullable ContactProvider provider) {
        this.customContactProvider = provider;
    }

    @Nullable
    public ChatUser getCachedUser(@NonNull String userId) {
        String cleanId = userId.trim();
        if (cleanId.isEmpty()) return null;
        CachedUser mem = cache.get(cleanId);
        if (mem != null) return mem.user;
        ChatUser disk = localDb.getUser(cleanId);
        if (disk != null) {
            cache.put(cleanId, new CachedUser(disk, localDb.getUserUpdatedAt(cleanId)));
        }
        return disk;
    }

    @NonNull
    public List<ChatUser> getCachedUsers(@Nullable String query, @NonNull String currentUserId) {
        return localDb.searchUsers(query, currentUserId);
    }

    public void fetchUser(@NonNull String userId, @NonNull ChatOperationCallback<ChatUser> callback) {
        String cleanId = userId.trim();
        if (cleanId.isEmpty()) {
            callback.onError(new ChatError(ChatError.Code.INVALID_USER_ID, "User ID cannot be empty"));
            return;
        }

        CachedUser mem = cache.get(cleanId);
        if (mem != null && !mem.isExpired()) {
            callback.onSuccess(mem.user);
            return;
        }

        ChatUser diskUser = localDb.getUser(cleanId);
        if (diskUser != null) {
            long updatedAt = localDb.getUserUpdatedAt(cleanId);
            cache.put(cleanId, new CachedUser(diskUser, updatedAt));
            callback.onSuccess(diskUser);
            // Silently refresh in background only if TTL expired
            if (System.currentTimeMillis() - updatedAt > CACHE_TTL_MS) {
                fetchUserFromServer(cleanId, null);
            }
            return;
        }

        fetchUserFromServer(cleanId, callback);
    }

    public void refreshUser(@NonNull String userId, @Nullable ChatOperationCallback<ChatUser> callback) {
        String cleanId = userId.trim();
        if (cleanId.isEmpty()) {
            if (callback != null) {
                callback.onError(new ChatError(ChatError.Code.INVALID_USER_ID, "User ID cannot be empty"));
            }
            return;
        }
        fetchUserFromServer(cleanId, callback);
    }

    private void fetchUserFromServer(@NonNull String cleanId,
                                     @Nullable ChatOperationCallback<ChatUser> callback) {
        if (schema.getLookupStrategy() == FirestoreUserSchema.LookupStrategy.FIELD_QUERY) {
            usersRef.whereEqualTo(schema.getUserIdField(), cleanId)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snapshot -> {
                        if (snapshot.isEmpty()) {
                            if (callback != null) {
                                callback.onError(new ChatError(ChatError.Code.USER_NOT_FOUND,
                                        "User profile not found in Firestore for ID: " + cleanId));
                            }
                            return;
                        }
                        ChatUser user = mapDocument(snapshot.getDocuments().get(0), cleanId);
                        saveLocally(user);
                        if (callback != null) {
                            callback.onSuccess(user);
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) {
                            callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR,
                                    "Failed to query Firestore user: " + e.getMessage(), e));
                        }
                    });
        } else {
            usersRef.document(cleanId)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (!doc.exists()) {
                            if (callback != null) {
                                callback.onError(new ChatError(ChatError.Code.USER_NOT_FOUND,
                                        "User profile not found in Firestore for ID: " + cleanId));
                            }
                            return;
                        }
                        ChatUser user = mapDocument(doc, cleanId);
                        saveLocally(user);
                        if (callback != null) {
                            callback.onSuccess(user);
                        }
                    })
                    .addOnFailureListener(e -> {
                        if (callback != null) {
                            callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR,
                                    "Failed to read Firestore user: " + e.getMessage(), e));
                        }
                    });
        }
    }

    public void discoverUsers(@Nullable String query,
                              @NonNull String currentUserId,
                              @NonNull ChatOperationCallback<List<ChatUser>> callback) {
        List<ChatUser> localMatches = localDb.searchUsers(query, currentUserId);
        if (!localMatches.isEmpty()) {
            // Serve cached local users immediately like WhatsApp, then silently sync Firestore
            callback.onSuccess(localMatches);
        }

        if (customContactProvider != null) {
            customContactProvider.fetchContacts(query, new ContactProvider.ContactCallback() {
                @Override
                public void onContactsLoaded(@NonNull List<ChatUser> users) {
                    List<ChatUser> filtered = new ArrayList<>();
                    for (ChatUser u : users) {
                        if (!currentUserId.equals(u.getUserId())) {
                            saveLocally(u);
                            filtered.add(u);
                        }
                    }
                    callback.onSuccess(filtered);
                }

                @Override
                public void onError(@NonNull ChatError error) {
                    if (localMatches.isEmpty()) {
                        callback.onError(error);
                    }
                }
            });
            return;
        }

        usersRef.limit(100)
                .get()
                .addOnSuccessListener(snapshot -> {
                    String q = query != null ? query.trim().toLowerCase(Locale.getDefault()) : "";
                    Map<String, ChatUser> dedup = new LinkedHashMap<>();
                    List<ChatUser> toCache = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        ChatUser u = mapDocument(doc, doc.getId());
                        if (u.getUserId().isEmpty() || u.getUserId().equals(currentUserId)) {
                            continue;
                        }
                        cache.put(u.getUserId(), new CachedUser(u, System.currentTimeMillis()));
                        toCache.add(u);
                        if (q.isEmpty()
                                || u.getDisplayName().toLowerCase(Locale.getDefault()).contains(q)
                                || (u.getPhone() != null && u.getPhone().toLowerCase(Locale.getDefault()).contains(q))
                                || u.getUserId().toLowerCase(Locale.getDefault()).contains(q)) {
                            dedup.put(u.getUserId(), u);
                        }
                    }
                    localDb.upsertUsers(toCache);
                    callback.onSuccess(new ArrayList<>(dedup.values()));
                })
                .addOnFailureListener(e -> {
                    if (localMatches.isEmpty()) {
                        callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR,
                                "Failed to discover users: " + e.getMessage(), e));
                    }
                });
    }

    private void saveLocally(@NonNull ChatUser user) {
        cache.put(user.getUserId(), new CachedUser(user, System.currentTimeMillis()));
        localDb.upsertUser(user);
    }

    @NonNull
    private ChatUser mapDocument(@NonNull DocumentSnapshot doc, @NonNull String fallbackId) {
        String uid = doc.getString(schema.getUserIdField());
        if (uid == null || uid.trim().isEmpty()) {
            uid = doc.getId().isEmpty() ? fallbackId : doc.getId();
        }
        String name = doc.getString(schema.getNameField());
        String photo = doc.getString(schema.getProfileImageUrlField());
        String phone = doc.getString(schema.getPhoneField());
        String email = doc.getString(schema.getEmailField());

        ChatUser user = new ChatUser(uid, name != null && !name.trim().isEmpty() ? name : uid);
        user.setProfileImageUrl(photo);
        user.setPhone(phone);
        user.setEmail(email);
        user.setAdmin(adminConfig.getAdminUserIds().contains(uid));

        Map<String, Object> custom = new HashMap<>();
        for (String field : schema.getCustomFields()) {
            Object value = doc.get(field);
            if (value != null) {
                custom.put(field, value);
            }
        }
        user.setCustomFields(custom);
        return user;
    }

    public void clearCache() {
        cache.clear();
    }
}
