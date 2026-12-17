package com.CROWPRODUCTION.chatlibrary.internal;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessageStatus;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * WhatsApp-style local SQLite storage engine for offline-first caching and queued message outbox.
 * Stores user profiles, conversations, messages, group metadata, starred messages, blocked users,
 * and pending offline mutations scoped per current user ID.
 */
public class LocalChatDatabase extends SQLiteOpenHelper {

    private static final int DB_VERSION = 1;

    private static final String TABLE_USERS = "users";
    private static final String TABLE_CONVERSATIONS = "conversations";
    private static final String TABLE_MESSAGES = "messages";
    private static final String TABLE_GROUPS = "groups";
    private static final String TABLE_PENDING_OUTBOX = "pending_outbox";
    private static final String TABLE_BLOCKED_USERS = "blocked_users";
    private static final String TABLE_STARRED_MESSAGES = "starred_messages";

    public static final String ACTION_SEND_MESSAGE = "SEND_MESSAGE";

    public static final class OutboxItem {
        public final String clientLocalId;
        public final String conversationId;
        public final String messageId;
        public final String actionType;
        public final String payloadJson;
        public final long createdAt;
        public final int retryCount;

        public OutboxItem(@NonNull String clientLocalId,
                          @NonNull String conversationId,
                          @NonNull String messageId,
                          @NonNull String actionType,
                          @NonNull String payloadJson,
                          long createdAt,
                          int retryCount) {
            this.clientLocalId = clientLocalId;
            this.conversationId = conversationId;
            this.messageId = messageId;
            this.actionType = actionType;
            this.payloadJson = payloadJson;
            this.createdAt = createdAt;
            this.retryCount = retryCount;
        }
    }

    private final Context appContext;
    private final String dbName;

    public LocalChatDatabase(@NonNull Context context, @NonNull String currentUserId) {
        this(context.getApplicationContext(),
                "crowproduction_chat_local_" + DatabasePaths.sanitizeKey(currentUserId) + ".db");
    }

    private LocalChatDatabase(@NonNull Context appContext, @NonNull String dbName) {
        super(appContext, dbName, null, DB_VERSION);
        this.appContext = appContext;
        this.dbName = dbName;
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_USERS + " ("
                + "user_id TEXT PRIMARY KEY,"
                + "display_name TEXT,"
                + "profile_image_url TEXT,"
                + "phone TEXT,"
                + "email TEXT,"
                + "custom_fields_json TEXT,"
                + "online INTEGER DEFAULT 0,"
                + "last_seen INTEGER DEFAULT 0,"
                + "admin INTEGER DEFAULT 0,"
                + "updated_at INTEGER DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_CONVERSATIONS + " ("
                + "conversation_id TEXT PRIMARY KEY,"
                + "type TEXT,"
                + "title TEXT,"
                + "avatar_url TEXT,"
                + "participant_ids_json TEXT,"
                + "last_message_id TEXT,"
                + "last_message_text TEXT,"
                + "last_message_sender_id TEXT,"
                + "last_message_timestamp INTEGER DEFAULT 0,"
                + "unread_counts_json TEXT,"
                + "muted_by_json TEXT,"
                + "archived_by_json TEXT,"
                + "cleared_at_json TEXT,"
                + "pinned_message_id TEXT,"
                + "group_id TEXT,"
                + "admin_verified INTEGER DEFAULT 0,"
                + "created_at INTEGER DEFAULT 0,"
                + "other_user_id TEXT,"
                + "other_user_online INTEGER DEFAULT 0,"
                + "other_user_last_seen INTEGER DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_MESSAGES + " ("
                + "message_id TEXT PRIMARY KEY,"
                + "conversation_id TEXT NOT NULL,"
                + "sender_id TEXT,"
                + "sender_name TEXT,"
                + "text TEXT,"
                + "timestamp INTEGER DEFAULT 0,"
                + "edited INTEGER DEFAULT 0,"
                + "edited_at INTEGER DEFAULT 0,"
                + "deleted_for_everyone INTEGER DEFAULT 0,"
                + "client_local_id TEXT,"
                + "reply_to_message_id TEXT,"
                + "reply_to_sender_name TEXT,"
                + "reply_to_text TEXT,"
                + "forwarded INTEGER DEFAULT 0,"
                + "forwarded_from_conversation_id TEXT,"
                + "pinned INTEGER DEFAULT 0,"
                + "reactions_json TEXT,"
                + "delivered_to_json TEXT,"
                + "read_by_json TEXT,"
                + "starred_by_json TEXT,"
                + "deleted_for_json TEXT,"
                + "local_status TEXT"
                + ")");
        db.execSQL("CREATE INDEX IF NOT EXISTS crowproduction_chat_idx_messages_conv_ts "
                + "ON " + TABLE_MESSAGES + " (conversation_id, timestamp)");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_GROUPS + " ("
                + "group_id TEXT PRIMARY KEY,"
                + "name TEXT,"
                + "description TEXT,"
                + "photo_url TEXT,"
                + "owner_id TEXT,"
                + "admin_ids_json TEXT,"
                + "member_ids_json TEXT,"
                + "announcement_only INTEGER DEFAULT 0,"
                + "created_at INTEGER DEFAULT 0,"
                + "updated_at INTEGER DEFAULT 0,"
                + "invite_code TEXT"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_PENDING_OUTBOX + " ("
                + "client_local_id TEXT PRIMARY KEY,"
                + "conversation_id TEXT NOT NULL,"
                + "message_id TEXT NOT NULL,"
                + "action_type TEXT NOT NULL,"
                + "payload_json TEXT NOT NULL,"
                + "created_at INTEGER DEFAULT 0,"
                + "retry_count INTEGER DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_BLOCKED_USERS + " ("
                + "target_user_id TEXT PRIMARY KEY,"
                + "blocked_at INTEGER DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_STARRED_MESSAGES + " ("
                + "message_id TEXT PRIMARY KEY,"
                + "conversation_id TEXT,"
                + "sender_id TEXT,"
                + "sender_name TEXT,"
                + "text TEXT,"
                + "timestamp INTEGER DEFAULT 0"
                + ")");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_CONVERSATIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MESSAGES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_GROUPS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PENDING_OUTBOX);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BLOCKED_USERS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_STARRED_MESSAGES);
        onCreate(db);
    }

    // ==================== USERS ====================

    public synchronized void upsertUser(@NonNull ChatUser user) {
        if (user.getUserId().trim().isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = toUserValues(user);
        db.insertWithOnConflict(TABLE_USERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public synchronized void upsertUsers(@NonNull List<ChatUser> users) {
        if (users.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (ChatUser user : users) {
                if (!user.getUserId().trim().isEmpty()) {
                    db.insertWithOnConflict(TABLE_USERS, null, toUserValues(user), SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Nullable
    public synchronized ChatUser getUser(@NonNull String userId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, null, "user_id = ?", new String[]{userId}, null, null, null)) {
            if (c.moveToFirst()) {
                return fromUserCursor(c);
            }
        }
        return null;
    }

    public synchronized long getUserUpdatedAt(@NonNull String userId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{"updated_at"}, "user_id = ?",
                new String[]{userId}, null, null, null)) {
            if (c.moveToFirst()) {
                return c.getLong(0);
            }
        }
        return 0L;
    }

    @NonNull
    public synchronized List<ChatUser> searchUsers(@Nullable String query, @NonNull String currentUserId) {
        String q = query != null ? query.trim().toLowerCase(Locale.getDefault()) : "";
        List<ChatUser> result = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, null, "user_id != ?", new String[]{currentUserId},
                null, null, "display_name COLLATE NOCASE ASC")) {
            while (c.moveToNext()) {
                ChatUser u = fromUserCursor(c);
                if (q.isEmpty()
                        || u.getDisplayName().toLowerCase(Locale.getDefault()).contains(q)
                        || (u.getPhone() != null && u.getPhone().toLowerCase(Locale.getDefault()).contains(q))
                        || u.getUserId().toLowerCase(Locale.getDefault()).contains(q)) {
                    result.add(u);
                }
            }
        }
        return result;
    }

    private ContentValues toUserValues(@NonNull ChatUser user) {
        ContentValues cv = new ContentValues();
        cv.put("user_id", user.getUserId());
        cv.put("display_name", user.getDisplayName());
        cv.put("profile_image_url", user.getProfileImageUrl());
        cv.put("phone", user.getPhone());
        cv.put("email", user.getEmail());
        cv.put("custom_fields_json", mapObjectToJson(user.getCustomFields()));
        cv.put("online", user.isOnline() ? 1 : 0);
        cv.put("last_seen", user.getLastSeen());
        cv.put("admin", user.isAdmin() ? 1 : 0);
        cv.put("updated_at", System.currentTimeMillis());
        return cv;
    }

    private ChatUser fromUserCursor(@NonNull Cursor c) {
        String uid = c.getString(c.getColumnIndexOrThrow("user_id"));
        String name = c.getString(c.getColumnIndexOrThrow("display_name"));
        ChatUser u = new ChatUser(uid, name != null ? name : uid);
        u.setProfileImageUrl(c.getString(c.getColumnIndexOrThrow("profile_image_url")));
        u.setPhone(c.getString(c.getColumnIndexOrThrow("phone")));
        u.setEmail(c.getString(c.getColumnIndexOrThrow("email")));
        u.setCustomFields(jsonToObjectMap(c.getString(c.getColumnIndexOrThrow("custom_fields_json"))));
        u.setOnline(c.getInt(c.getColumnIndexOrThrow("online")) == 1);
        u.setLastSeen(c.getLong(c.getColumnIndexOrThrow("last_seen")));
        u.setAdmin(c.getInt(c.getColumnIndexOrThrow("admin")) == 1);
        return u;
    }

    // ==================== CONVERSATIONS ====================

    public synchronized void upsertConversation(@NonNull ChatConversation conv) {
        if (conv.getConversationId() == null || conv.getConversationId().trim().isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.insertWithOnConflict(TABLE_CONVERSATIONS, null, toConversationValues(conv), SQLiteDatabase.CONFLICT_REPLACE);
    }

    public synchronized void upsertConversations(@NonNull List<ChatConversation> list) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (ChatConversation conv : list) {
                if (conv.getConversationId() != null && !conv.getConversationId().trim().isEmpty()) {
                    db.insertWithOnConflict(TABLE_CONVERSATIONS, null, toConversationValues(conv), SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Nullable
    public synchronized ChatConversation getConversation(@NonNull String conversationId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_CONVERSATIONS, null, "conversation_id = ?",
                new String[]{conversationId}, null, null, null)) {
            if (c.moveToFirst()) {
                return fromConversationCursor(c);
            }
        }
        return null;
    }

    @NonNull
    public synchronized List<ChatConversation> getConversations(@NonNull String currentUserId, boolean archivedOnly) {
        List<ChatConversation> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_CONVERSATIONS, null, null, null,
                null, null, "last_message_timestamp DESC")) {
            while (c.moveToNext()) {
                ChatConversation conv = fromConversationCursor(c);
                if (conv.isArchivedBy(currentUserId) == archivedOnly) {
                    out.add(conv);
                }
            }
        }
        return out;
    }

    @NonNull
    public synchronized List<String> getAllConversationIds() {
        List<String> ids = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_CONVERSATIONS, new String[]{"conversation_id"},
                null, null, null, null, null)) {
            while (c.moveToNext()) {
                ids.add(c.getString(0));
            }
        }
        return ids;
    }

    public synchronized void updateConversationLastMessage(@NonNull String conversationId,
                                                         @NonNull String messageId,
                                                         @NonNull String text,
                                                         @NonNull String senderId,
                                                         long timestamp) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("last_message_id", messageId);
        cv.put("last_message_text", text);
        cv.put("last_message_sender_id", senderId);
        cv.put("last_message_timestamp", timestamp);
        db.update(TABLE_CONVERSATIONS, cv, "conversation_id = ?", new String[]{conversationId});
    }

    public synchronized void updateConversationUnreadCount(@NonNull String conversationId,
                                                         @NonNull String userKey,
                                                         int count) {
        ChatConversation conv = getConversation(conversationId);
        if (conv == null) return;
        conv.getUnreadCounts().put(userKey, count);
        upsertConversation(conv);
    }

    public synchronized void updateConversationMute(@NonNull String conversationId,
                                                  @NonNull String userKey,
                                                  boolean muted) {
        ChatConversation conv = getConversation(conversationId);
        if (conv == null) return;
        conv.getMutedBy().put(userKey, muted);
        upsertConversation(conv);
    }

    public synchronized void updateConversationArchive(@NonNull String conversationId,
                                                     @NonNull String userKey,
                                                     boolean archived) {
        ChatConversation conv = getConversation(conversationId);
        if (conv == null) return;
        conv.getArchivedBy().put(userKey, archived);
        upsertConversation(conv);
    }

    public synchronized void updateConversationClearedAt(@NonNull String conversationId,
                                                       @NonNull String userKey,
                                                       long clearedAt) {
        ChatConversation conv = getConversation(conversationId);
        if (conv == null) return;
        conv.getClearedAt().put(userKey, clearedAt);
        conv.setLastMessageText("");
        upsertConversation(conv);
    }

    public synchronized void updateConversationPinned(@NonNull String conversationId, @Nullable String messageId) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("pinned_message_id", messageId);
        db.update(TABLE_CONVERSATIONS, cv, "conversation_id = ?", new String[]{conversationId});
    }

    private ContentValues toConversationValues(@NonNull ChatConversation conv) {
        ContentValues cv = new ContentValues();
        cv.put("conversation_id", conv.getConversationId());
        cv.put("type", conv.getType());
        cv.put("title", conv.getTitle());
        cv.put("avatar_url", conv.getAvatarUrl());
        cv.put("participant_ids_json", mapBooleanToJson(conv.getParticipantIds()));
        cv.put("last_message_id", conv.getLastMessageId());
        cv.put("last_message_text", conv.getLastMessageText());
        cv.put("last_message_sender_id", conv.getLastMessageSenderId());
        cv.put("last_message_timestamp", conv.getLastMessageTimestamp());
        cv.put("unread_counts_json", mapIntegerToJson(conv.getUnreadCounts()));
        cv.put("muted_by_json", mapBooleanToJson(conv.getMutedBy()));
        cv.put("archived_by_json", mapBooleanToJson(conv.getArchivedBy()));
        cv.put("cleared_at_json", mapLongToJson(conv.getClearedAt()));
        cv.put("pinned_message_id", conv.getPinnedMessageId());
        cv.put("group_id", conv.getGroupId());
        cv.put("admin_verified", conv.isAdminVerified() ? 1 : 0);
        cv.put("created_at", conv.getCreatedAt());
        cv.put("other_user_id", conv.getOtherUserId());
        cv.put("other_user_online", conv.isOtherUserOnline() ? 1 : 0);
        cv.put("other_user_last_seen", conv.getOtherUserLastSeen());
        return cv;
    }

    private ChatConversation fromConversationCursor(@NonNull Cursor c) {
        ChatConversation conv = new ChatConversation();
        conv.setConversationId(c.getString(c.getColumnIndexOrThrow("conversation_id")));
        conv.setType(c.getString(c.getColumnIndexOrThrow("type")));
        conv.setTitle(c.getString(c.getColumnIndexOrThrow("title")));
        conv.setAvatarUrl(c.getString(c.getColumnIndexOrThrow("avatar_url")));
        conv.setParticipantIds(jsonToBooleanMap(c.getString(c.getColumnIndexOrThrow("participant_ids_json"))));
        conv.setLastMessageId(c.getString(c.getColumnIndexOrThrow("last_message_id")));
        conv.setLastMessageText(c.getString(c.getColumnIndexOrThrow("last_message_text")));
        conv.setLastMessageSenderId(c.getString(c.getColumnIndexOrThrow("last_message_sender_id")));
        conv.setLastMessageTimestamp(c.getLong(c.getColumnIndexOrThrow("last_message_timestamp")));
        conv.setUnreadCounts(jsonToIntegerMap(c.getString(c.getColumnIndexOrThrow("unread_counts_json"))));
        conv.setMutedBy(jsonToBooleanMap(c.getString(c.getColumnIndexOrThrow("muted_by_json"))));
        conv.setArchivedBy(jsonToBooleanMap(c.getString(c.getColumnIndexOrThrow("archived_by_json"))));
        conv.setClearedAt(jsonToLongMap(c.getString(c.getColumnIndexOrThrow("cleared_at_json"))));
        conv.setPinnedMessageId(c.getString(c.getColumnIndexOrThrow("pinned_message_id")));
        conv.setGroupId(c.getString(c.getColumnIndexOrThrow("group_id")));
        conv.setAdminVerified(c.getInt(c.getColumnIndexOrThrow("admin_verified")) == 1);
        conv.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
        conv.setOtherUserId(c.getString(c.getColumnIndexOrThrow("other_user_id")));
        conv.setOtherUserOnline(c.getInt(c.getColumnIndexOrThrow("other_user_online")) == 1);
        conv.setOtherUserLastSeen(c.getLong(c.getColumnIndexOrThrow("other_user_last_seen")));
        return conv;
    }

    // ==================== MESSAGES ====================

    public synchronized void upsertMessage(@NonNull ChatMessage msg) {
        if (msg.getMessageId() == null || msg.getConversationId() == null) return;
        SQLiteDatabase db = getWritableDatabase();
        db.insertWithOnConflict(TABLE_MESSAGES, null, toMessageValues(msg), SQLiteDatabase.CONFLICT_REPLACE);
    }

    public synchronized void upsertMessages(@NonNull List<ChatMessage> messages) {
        if (messages.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (ChatMessage msg : messages) {
                if (msg.getMessageId() != null && msg.getConversationId() != null) {
                    db.insertWithOnConflict(TABLE_MESSAGES, null, toMessageValues(msg), SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @Nullable
    public synchronized ChatMessage getMessage(@NonNull String messageId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_MESSAGES, null, "message_id = ?", new String[]{messageId}, null, null, null)) {
            if (c.moveToFirst()) {
                return fromMessageCursor(c);
            }
        }
        return null;
    }

    @NonNull
    public synchronized List<ChatMessage> getRecentMessages(@NonNull String conversationId,
                                                            @NonNull String currentUserId,
                                                            long clearedAtMillis,
                                                            int limit) {
        List<ChatMessage> reversed = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT * FROM " + TABLE_MESSAGES
                + " WHERE conversation_id = ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT ?";
        try (Cursor c = db.rawQuery(sql, new String[]{
                conversationId, String.valueOf(clearedAtMillis), String.valueOf(Math.max(1, limit))
        })) {
            while (c.moveToNext()) {
                ChatMessage msg = fromMessageCursor(c);
                if (!msg.isDeletedForUser(currentUserId)) {
                    reversed.add(msg);
                }
            }
        }
        Collections.reverse(reversed);
        return reversed;
    }

    @NonNull
    public synchronized List<ChatMessage> getOlderMessages(@NonNull String conversationId,
                                                           @NonNull String currentUserId,
                                                           long oldestTimestamp,
                                                           long clearedAtMillis,
                                                           int limit) {
        List<ChatMessage> reversed = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT * FROM " + TABLE_MESSAGES
                + " WHERE conversation_id = ? AND timestamp < ? AND timestamp > ?"
                + " ORDER BY timestamp DESC LIMIT ?";
        try (Cursor c = db.rawQuery(sql, new String[]{
                conversationId,
                String.valueOf(oldestTimestamp),
                String.valueOf(clearedAtMillis),
                String.valueOf(Math.max(1, limit))
        })) {
            while (c.moveToNext()) {
                ChatMessage msg = fromMessageCursor(c);
                if (!msg.isDeletedForUser(currentUserId)) {
                    reversed.add(msg);
                }
            }
        }
        Collections.reverse(reversed);
        return reversed;
    }

    public synchronized int countMessages(@NonNull String conversationId, long clearedAtMillis) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT COUNT(*) FROM " + TABLE_MESSAGES + " WHERE conversation_id = ? AND timestamp > ?",
                new String[]{conversationId, String.valueOf(clearedAtMillis)})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    public synchronized long getLatestSyncedTimestamp(@NonNull String conversationId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery(
                "SELECT MAX(timestamp) FROM " + TABLE_MESSAGES
                        + " WHERE conversation_id = ? AND local_status != ?",
                new String[]{conversationId, ChatMessageStatus.SENDING.name()})) {
            if (c.moveToFirst() && !c.isNull(0)) {
                return c.getLong(0);
            }
        }
        return 0L;
    }

    public synchronized void deleteMessageRow(@NonNull String messageId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_MESSAGES, "message_id = ?", new String[]{messageId});
    }

    public synchronized void deleteMessagesForConversation(@NonNull String conversationId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_MESSAGES, "conversation_id = ?", new String[]{conversationId});
    }

    public synchronized void updateMessageLocalStatus(@NonNull String messageId, @NonNull ChatMessageStatus status) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("local_status", status.name());
        db.update(TABLE_MESSAGES, cv, "message_id = ?", new String[]{messageId});
    }

    @NonNull
    public synchronized List<ChatMessage> searchMessages(@Nullable String conversationId,
                                                         @NonNull String queryText,
                                                         @NonNull String currentUserId) {
        String clean = queryText.trim();
        if (clean.isEmpty()) return Collections.emptyList();
        List<ChatMessage> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String likePattern = "%" + clean.toLowerCase(Locale.getDefault()) + "%";
        Cursor c;
        if (conversationId != null && !conversationId.trim().isEmpty()) {
            c = db.rawQuery("SELECT * FROM " + TABLE_MESSAGES
                            + " WHERE conversation_id = ? AND deleted_for_everyone = 0 AND LOWER(text) LIKE ?"
                            + " ORDER BY timestamp DESC LIMIT 200",
                    new String[]{conversationId, likePattern});
        } else {
            c = db.rawQuery("SELECT * FROM " + TABLE_MESSAGES
                            + " WHERE deleted_for_everyone = 0 AND LOWER(text) LIKE ?"
                            + " ORDER BY timestamp DESC LIMIT 200",
                    new String[]{likePattern});
        }
        try {
            while (c.moveToNext()) {
                ChatMessage msg = fromMessageCursor(c);
                if (!msg.isDeletedForUser(currentUserId)) {
                    out.add(msg);
                }
            }
        } finally {
            c.close();
        }
        return out;
    }

    private ContentValues toMessageValues(@NonNull ChatMessage msg) {
        ContentValues cv = new ContentValues();
        cv.put("message_id", msg.getMessageId());
        cv.put("conversation_id", msg.getConversationId());
        cv.put("sender_id", msg.getSenderId());
        cv.put("sender_name", msg.getSenderName());
        cv.put("text", msg.getText());
        cv.put("timestamp", msg.getTimestamp());
        cv.put("edited", msg.isEdited() ? 1 : 0);
        cv.put("edited_at", msg.getEditedAt());
        cv.put("deleted_for_everyone", msg.isDeletedForEveryone() ? 1 : 0);
        cv.put("client_local_id", msg.getClientLocalId());
        cv.put("reply_to_message_id", msg.getReplyToMessageId());
        cv.put("reply_to_sender_name", msg.getReplyToSenderName());
        cv.put("reply_to_text", msg.getReplyToText());
        cv.put("forwarded", msg.isForwarded() ? 1 : 0);
        cv.put("forwarded_from_conversation_id", msg.getForwardedFromConversationId());
        cv.put("pinned", msg.isPinned() ? 1 : 0);
        cv.put("reactions_json", mapStringToJson(msg.getReactions()));
        cv.put("delivered_to_json", mapLongToJson(msg.getDeliveredTo()));
        cv.put("read_by_json", mapLongToJson(msg.getReadBy()));
        cv.put("starred_by_json", mapBooleanToJson(msg.getStarredBy()));
        cv.put("deleted_for_json", mapBooleanToJson(msg.getDeletedFor()));
        cv.put("local_status", msg.getLocalStatus().name());
        return cv;
    }

    private ChatMessage fromMessageCursor(@NonNull Cursor c) {
        ChatMessage m = new ChatMessage();
        m.setMessageId(c.getString(c.getColumnIndexOrThrow("message_id")));
        m.setConversationId(c.getString(c.getColumnIndexOrThrow("conversation_id")));
        m.setSenderId(c.getString(c.getColumnIndexOrThrow("sender_id")));
        m.setSenderName(c.getString(c.getColumnIndexOrThrow("sender_name")));
        m.setText(c.getString(c.getColumnIndexOrThrow("text")));
        m.setTimestamp(c.getLong(c.getColumnIndexOrThrow("timestamp")));
        m.setEdited(c.getInt(c.getColumnIndexOrThrow("edited")) == 1);
        m.setEditedAt(c.getLong(c.getColumnIndexOrThrow("edited_at")));
        m.setDeletedForEveryone(c.getInt(c.getColumnIndexOrThrow("deleted_for_everyone")) == 1);
        m.setClientLocalId(c.getString(c.getColumnIndexOrThrow("client_local_id")));
        m.setReplyToMessageId(c.getString(c.getColumnIndexOrThrow("reply_to_message_id")));
        m.setReplyToSenderName(c.getString(c.getColumnIndexOrThrow("reply_to_sender_name")));
        m.setReplyToText(c.getString(c.getColumnIndexOrThrow("reply_to_text")));
        m.setForwarded(c.getInt(c.getColumnIndexOrThrow("forwarded")) == 1);
        m.setForwardedFromConversationId(c.getString(c.getColumnIndexOrThrow("forwarded_from_conversation_id")));
        m.setPinned(c.getInt(c.getColumnIndexOrThrow("pinned")) == 1);
        m.setReactions(jsonToStringMap(c.getString(c.getColumnIndexOrThrow("reactions_json"))));
        m.setDeliveredTo(jsonToLongMap(c.getString(c.getColumnIndexOrThrow("delivered_to_json"))));
        m.setReadBy(jsonToLongMap(c.getString(c.getColumnIndexOrThrow("read_by_json"))));
        m.setStarredBy(jsonToBooleanMap(c.getString(c.getColumnIndexOrThrow("starred_by_json"))));
        m.setDeletedFor(jsonToBooleanMap(c.getString(c.getColumnIndexOrThrow("deleted_for_json"))));
        String statusStr = c.getString(c.getColumnIndexOrThrow("local_status"));
        if (statusStr != null) {
            try {
                m.setLocalStatus(ChatMessageStatus.valueOf(statusStr));
            } catch (IllegalArgumentException ignored) {
                m.setLocalStatus(ChatMessageStatus.SENT);
            }
        }
        return m;
    }

    // ==================== GROUPS ====================

    public synchronized void upsertGroup(@NonNull ChatGroup group) {
        if (group.getGroupId() == null || group.getGroupId().trim().isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("group_id", group.getGroupId());
        cv.put("name", group.getName());
        cv.put("description", group.getDescription());
        cv.put("photo_url", group.getPhotoUrl());
        cv.put("owner_id", group.getOwnerId());
        cv.put("admin_ids_json", mapBooleanToJson(group.getAdminIds()));
        cv.put("member_ids_json", mapBooleanToJson(group.getMemberIds()));
        cv.put("announcement_only", group.isAnnouncementOnly() ? 1 : 0);
        cv.put("created_at", group.getCreatedAt());
        cv.put("updated_at", group.getUpdatedAt());
        cv.put("invite_code", group.getInviteCode());
        db.insertWithOnConflict(TABLE_GROUPS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    @Nullable
    public synchronized ChatGroup getGroup(@NonNull String groupId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_GROUPS, null, "group_id = ?", new String[]{groupId}, null, null, null)) {
            if (c.moveToFirst()) {
                ChatGroup g = new ChatGroup();
                g.setGroupId(c.getString(c.getColumnIndexOrThrow("group_id")));
                g.setName(c.getString(c.getColumnIndexOrThrow("name")));
                g.setDescription(c.getString(c.getColumnIndexOrThrow("description")));
                g.setPhotoUrl(c.getString(c.getColumnIndexOrThrow("photo_url")));
                g.setOwnerId(c.getString(c.getColumnIndexOrThrow("owner_id")));
                g.setAdminIds(jsonToBooleanMap(c.getString(c.getColumnIndexOrThrow("admin_ids_json"))));
                g.setMemberIds(jsonToBooleanMap(c.getString(c.getColumnIndexOrThrow("member_ids_json"))));
                g.setAnnouncementOnly(c.getInt(c.getColumnIndexOrThrow("announcement_only")) == 1);
                g.setCreatedAt(c.getLong(c.getColumnIndexOrThrow("created_at")));
                g.setUpdatedAt(c.getLong(c.getColumnIndexOrThrow("updated_at")));
                g.setInviteCode(c.getString(c.getColumnIndexOrThrow("invite_code")));
                return g;
            }
        }
        return null;
    }

    // ==================== PENDING OFFLINE OUTBOX ====================

    public synchronized void enqueueOutboxMessage(@NonNull ChatConversation conv, @NonNull ChatMessage msg) {
        if (msg.getClientLocalId() == null || msg.getConversationId() == null || msg.getMessageId() == null) {
            return;
        }
        try {
            JSONObject payload = new JSONObject();
            payload.put("messageId", msg.getMessageId());
            payload.put("conversationId", msg.getConversationId());
            payload.put("senderId", msg.getSenderId());
            payload.put("senderName", msg.getSenderName());
            payload.put("text", msg.getText());
            payload.put("timestamp", msg.getTimestamp());
            payload.put("clientLocalId", msg.getClientLocalId());
            payload.put("forwarded", msg.isForwarded());
            if (msg.getForwardedFromConversationId() != null) {
                payload.put("forwardedFromConversationId", msg.getForwardedFromConversationId());
            }
            if (msg.getReplyToMessageId() != null) {
                payload.put("replyToMessageId", msg.getReplyToMessageId());
                payload.put("replyToSenderName", msg.getReplyToSenderName());
                payload.put("replyToText", msg.getReplyToText());
            }
            JSONArray participants = new JSONArray();
            for (String participantKey : conv.getParticipantIds().keySet()) {
                participants.put(participantKey);
            }
            payload.put("participantKeys", participants);

            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("client_local_id", msg.getClientLocalId());
            cv.put("conversation_id", msg.getConversationId());
            cv.put("message_id", msg.getMessageId());
            cv.put("action_type", ACTION_SEND_MESSAGE);
            cv.put("payload_json", payload.toString());
            cv.put("created_at", msg.getTimestamp());
            cv.put("retry_count", 0);
            db.insertWithOnConflict(TABLE_PENDING_OUTBOX, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (JSONException ignored) {
        }
    }

    @NonNull
    public synchronized List<OutboxItem> getPendingOutboxItems() {
        List<OutboxItem> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_PENDING_OUTBOX, null, null, null, null, null, "created_at ASC")) {
            while (c.moveToNext()) {
                list.add(new OutboxItem(
                        c.getString(c.getColumnIndexOrThrow("client_local_id")),
                        c.getString(c.getColumnIndexOrThrow("conversation_id")),
                        c.getString(c.getColumnIndexOrThrow("message_id")),
                        c.getString(c.getColumnIndexOrThrow("action_type")),
                        c.getString(c.getColumnIndexOrThrow("payload_json")),
                        c.getLong(c.getColumnIndexOrThrow("created_at")),
                        c.getInt(c.getColumnIndexOrThrow("retry_count"))
                ));
            }
        }
        return list;
    }

    public synchronized int getPendingOutboxCount() {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_PENDING_OUTBOX, null)) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    public synchronized void removeOutboxItem(@NonNull String clientLocalId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_PENDING_OUTBOX, "client_local_id = ?", new String[]{clientLocalId});
    }

    public synchronized void incrementOutboxRetry(@NonNull String clientLocalId) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("UPDATE " + TABLE_PENDING_OUTBOX + " SET retry_count = retry_count + 1 WHERE client_local_id = ?",
                new Object[]{clientLocalId});
    }

    // ==================== BLOCKED USERS ====================

    public synchronized void setBlockedUser(@NonNull String targetUserId, boolean blocked) {
        SQLiteDatabase db = getWritableDatabase();
        if (blocked) {
            ContentValues cv = new ContentValues();
            cv.put("target_user_id", targetUserId);
            cv.put("blocked_at", System.currentTimeMillis());
            db.insertWithOnConflict(TABLE_BLOCKED_USERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } else {
            db.delete(TABLE_BLOCKED_USERS, "target_user_id = ?", new String[]{targetUserId});
        }
    }

    public synchronized void replaceBlockedUsers(@NonNull List<String> userIds) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_BLOCKED_USERS, null, null);
            long now = System.currentTimeMillis();
            for (String uid : userIds) {
                ContentValues cv = new ContentValues();
                cv.put("target_user_id", uid);
                cv.put("blocked_at", now);
                db.insertWithOnConflict(TABLE_BLOCKED_USERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public synchronized boolean isUserBlockedLocally(@NonNull String targetUserId) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_BLOCKED_USERS, new String[]{"target_user_id"},
                "target_user_id = ?", new String[]{targetUserId}, null, null, null)) {
            return c.moveToFirst();
        }
    }

    @NonNull
    public synchronized List<String> getBlockedUsers() {
        List<String> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_BLOCKED_USERS, new String[]{"target_user_id"},
                null, null, null, null, "blocked_at DESC")) {
            while (c.moveToNext()) {
                out.add(c.getString(0));
            }
        }
        return out;
    }

    // ==================== STARRED MESSAGES ====================

    public synchronized void setStarredMessage(@NonNull ChatMessage msg, boolean star) {
        if (msg.getMessageId() == null) return;
        SQLiteDatabase db = getWritableDatabase();
        if (star) {
            ContentValues cv = new ContentValues();
            cv.put("message_id", msg.getMessageId());
            cv.put("conversation_id", msg.getConversationId());
            cv.put("sender_id", msg.getSenderId());
            cv.put("sender_name", msg.getSenderName());
            cv.put("text", msg.getText());
            cv.put("timestamp", msg.getTimestamp());
            db.insertWithOnConflict(TABLE_STARRED_MESSAGES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } else {
            db.delete(TABLE_STARRED_MESSAGES, "message_id = ?", new String[]{msg.getMessageId()});
        }
    }

    public synchronized void replaceStarredMessages(@NonNull List<ChatMessage> list) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_STARRED_MESSAGES, null, null);
            for (ChatMessage msg : list) {
                if (msg.getMessageId() == null) continue;
                ContentValues cv = new ContentValues();
                cv.put("message_id", msg.getMessageId());
                cv.put("conversation_id", msg.getConversationId());
                cv.put("sender_id", msg.getSenderId());
                cv.put("sender_name", msg.getSenderName());
                cv.put("text", msg.getText());
                cv.put("timestamp", msg.getTimestamp());
                db.insertWithOnConflict(TABLE_STARRED_MESSAGES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    @NonNull
    public synchronized List<ChatMessage> getStarredMessages() {
        List<ChatMessage> out = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_STARRED_MESSAGES, null, null, null,
                null, null, "timestamp DESC")) {
            while (c.moveToNext()) {
                ChatMessage m = new ChatMessage();
                m.setMessageId(c.getString(c.getColumnIndexOrThrow("message_id")));
                m.setConversationId(c.getString(c.getColumnIndexOrThrow("conversation_id")));
                m.setSenderId(c.getString(c.getColumnIndexOrThrow("sender_id")));
                m.setSenderName(c.getString(c.getColumnIndexOrThrow("sender_name")));
                m.setText(c.getString(c.getColumnIndexOrThrow("text")));
                m.setTimestamp(c.getLong(c.getColumnIndexOrThrow("timestamp")));
                out.add(m);
            }
        }
        return out;
    }

    // ==================== MAINTENANCE ====================

    public synchronized void clearAllData() {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_USERS, null, null);
            db.delete(TABLE_CONVERSATIONS, null, null);
            db.delete(TABLE_MESSAGES, null, null);
            db.delete(TABLE_GROUPS, null, null);
            db.delete(TABLE_PENDING_OUTBOX, null, null);
            db.delete(TABLE_BLOCKED_USERS, null, null);
            db.delete(TABLE_STARRED_MESSAGES, null, null);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public synchronized void wipeDatabaseFile() {
        close();
        appContext.deleteDatabase(dbName);
    }

    // ==================== JSON SERIALIZATION HELPERS ====================

    private String mapBooleanToJson(@Nullable Map<String, Boolean> map) {
        if (map == null || map.isEmpty()) return "{}";
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, Boolean> e : map.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    obj.put(e.getKey(), e.getValue());
                }
            }
        } catch (JSONException ignored) {
        }
        return obj.toString();
    }

    private Map<String, Boolean> jsonToBooleanMap(@Nullable String json) {
        Map<String, Boolean> out = new LinkedHashMap<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                out.put(k, obj.optBoolean(k, false));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private String mapIntegerToJson(@Nullable Map<String, Integer> map) {
        if (map == null || map.isEmpty()) return "{}";
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, Integer> e : map.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    obj.put(e.getKey(), e.getValue());
                }
            }
        } catch (JSONException ignored) {
        }
        return obj.toString();
    }

    private Map<String, Integer> jsonToIntegerMap(@Nullable String json) {
        Map<String, Integer> out = new LinkedHashMap<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                out.put(k, obj.optInt(k, 0));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private String mapLongToJson(@Nullable Map<String, Long> map) {
        if (map == null || map.isEmpty()) return "{}";
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, Long> e : map.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    obj.put(e.getKey(), e.getValue());
                }
            }
        } catch (JSONException ignored) {
        }
        return obj.toString();
    }

    private Map<String, Long> jsonToLongMap(@Nullable String json) {
        Map<String, Long> out = new LinkedHashMap<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                out.put(k, obj.optLong(k, 0L));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private String mapStringToJson(@Nullable Map<String, String> map) {
        if (map == null || map.isEmpty()) return "{}";
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, String> e : map.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    obj.put(e.getKey(), e.getValue());
                }
            }
        } catch (JSONException ignored) {
        }
        return obj.toString();
    }

    private Map<String, String> jsonToStringMap(@Nullable String json) {
        Map<String, String> out = new LinkedHashMap<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                out.put(k, obj.optString(k, ""));
            }
        } catch (JSONException ignored) {
        }
        return out;
    }

    private String mapObjectToJson(@Nullable Map<String, Object> map) {
        if (map == null || map.isEmpty()) return "{}";
        JSONObject obj = new JSONObject();
        try {
            for (Map.Entry<String, Object> e : map.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    obj.put(e.getKey(), e.getValue());
                }
            }
        } catch (JSONException ignored) {
        }
        return obj.toString();
    }

    private Map<String, Object> jsonToObjectMap(@Nullable String json) {
        Map<String, Object> out = new HashMap<>();
        if (json == null || json.isEmpty()) return out;
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                Object val = obj.opt(k);
                if (val != null && val != JSONObject.NULL) {
                    out.put(k, val);
                }
            }
        } catch (JSONException ignored) {
        }
        return out;
    }
}
