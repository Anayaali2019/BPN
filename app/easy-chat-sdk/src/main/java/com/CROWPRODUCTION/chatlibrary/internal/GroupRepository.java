package com.CROWPRODUCTION.chatlibrary.internal;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.ChatSDKConfig;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Offline-first repository for group chat creation, local SQLite caching,
 * member management, ownership transfer, and announcement-only enforcement.
 */
public class GroupRepository {

    private final ChatSDKConfig config;
    private final DatabasePaths paths;
    private final CallbackDispatcher dispatcher;
    private final LocalChatDatabase localDb;

    public GroupRepository(@NonNull ChatSDKConfig config,
                           @NonNull DatabasePaths paths,
                           @NonNull CallbackDispatcher dispatcher,
                           @NonNull LocalChatDatabase localDb) {
        this.config = config;
        this.paths = paths;
        this.dispatcher = dispatcher;
        this.localDb = localDb;
    }

    @Nullable
    public ChatGroup getCachedGroup(@NonNull String groupId) {
        return localDb.getGroup(groupId);
    }

    public void createGroup(@NonNull String name,
                            @Nullable String description,
                            @Nullable String photoUrl,
                            boolean announcementOnly,
                            @NonNull List<String> memberIds,
                            @NonNull ChatOperationCallback<ChatGroup> callback) {
        if (!config.getFeatureConfig().isGroupChatEnabled()
                || !config.getFeatureConfig().isGroupCreationEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED,
                    "Group creation is disabled by configuration"));
            return;
        }
        String cleanName = name.trim();
        if (cleanName.isEmpty()) {
            callback.onError(new ChatError(ChatError.Code.VALIDATION_ERROR, "Group name cannot be empty"));
            return;
        }
        if (announcementOnly && !config.getFeatureConfig().isAnnouncementGroupsEnabled()) {
            callback.onError(new ChatError(ChatError.Code.FEATURE_DISABLED,
                    "Announcement groups are disabled by configuration"));
            return;
        }

        String currentUserId = config.getCurrentUserId();
        String groupId = "grp_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        String inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        Map<String, Boolean> members = new HashMap<>();
        members.put(DatabasePaths.sanitizeKey(currentUserId), true);
        for (String id : memberIds) {
            if (id != null && !id.trim().isEmpty()) {
                members.put(DatabasePaths.sanitizeKey(id), true);
            }
        }

        Map<String, Boolean> admins = new HashMap<>();
        admins.put(DatabasePaths.sanitizeKey(currentUserId), true);

        long now = System.currentTimeMillis();
        Map<String, Object> groupMap = new HashMap<>();
        groupMap.put("groupId", groupId);
        groupMap.put("name", cleanName);
        groupMap.put("description", description != null ? description.trim() : "");
        groupMap.put("photoUrl", photoUrl != null && !photoUrl.trim().isEmpty() ? photoUrl.trim() : null);
        groupMap.put("ownerId", currentUserId);
        groupMap.put("adminIds", admins);
        groupMap.put("memberIds", members);
        groupMap.put("announcementOnly", announcementOnly);
        groupMap.put("inviteCode", inviteCode);
        groupMap.put("createdAt", ServerValue.TIMESTAMP);
        groupMap.put("updatedAt", ServerValue.TIMESTAMP);

        Map<String, Object> convMap = new HashMap<>();
        convMap.put("conversationId", groupId);
        convMap.put("groupId", groupId);
        convMap.put("type", ChatConversation.TYPE_GROUP);
        convMap.put("title", cleanName);
        convMap.put("avatarUrl", photoUrl != null && !photoUrl.trim().isEmpty() ? photoUrl.trim() : null);
        convMap.put("participantIds", members);
        convMap.put("createdAt", ServerValue.TIMESTAMP);
        convMap.put("lastMessageTimestamp", now);
        convMap.put("lastMessageText", "Group created");

        ChatGroup localGroup = new ChatGroup();
        localGroup.setGroupId(groupId);
        localGroup.setName(cleanName);
        localGroup.setDescription(description);
        localGroup.setPhotoUrl(photoUrl);
        localGroup.setOwnerId(currentUserId);
        localGroup.setAdminIds(admins);
        localGroup.setMemberIds(members);
        localGroup.setAnnouncementOnly(announcementOnly);
        localGroup.setInviteCode(inviteCode);
        localGroup.setCreatedAt(now);
        localDb.upsertGroup(localGroup);

        ChatConversation localConv = new ChatConversation();
        localConv.setConversationId(groupId);
        localConv.setGroupId(groupId);
        localConv.setType(ChatConversation.TYPE_GROUP);
        localConv.setTitle(cleanName);
        localConv.setAvatarUrl(photoUrl);
        localConv.setParticipantIds(members);
        localConv.setCreatedAt(now);
        localConv.setLastMessageTimestamp(now);
        localConv.setLastMessageText("Group created");
        localDb.upsertConversation(localConv);

        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/groups/" + groupId, groupMap);
        updates.put(root + "/conversations/" + groupId, convMap);
        for (String memberKey : members.keySet()) {
            updates.put(root + "/userConversations/" + memberKey + "/" + groupId, convMap);
        }

        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    dispatcher.dispatchGroupCreated(localGroup);
                    callback.onSuccess(localGroup);
                })
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR,
                                "Failed to create group: " + e.getMessage(), e)));
    }

    public void fetchGroup(@NonNull String groupId, @NonNull ChatOperationCallback<ChatGroup> callback) {
        ChatGroup cached = localDb.getGroup(groupId);
        if (cached != null) {
            callback.onSuccess(cached);
            // Quietly refresh from server in background without blocking caller
            fetchGroupFromServer(groupId, null);
            return;
        }
        fetchGroupFromServer(groupId, callback);
    }

    private void fetchGroupFromServer(@NonNull String groupId,
                                      @Nullable ChatOperationCallback<ChatGroup> callback) {
        paths.group(groupId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ChatGroup group = snapshot.getValue(ChatGroup.class);
                if (group == null) {
                    if (callback != null) {
                        callback.onError(new ChatError(ChatError.Code.DATABASE_ERROR,
                                "Group not found: " + groupId));
                    }
                    return;
                }
                group.setGroupId(groupId);
                localDb.upsertGroup(group);
                if (callback != null) {
                    callback.onSuccess(group);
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

    public void updateGroupInfo(@NonNull ChatGroup group,
                                @NonNull String newName,
                                @Nullable String newDescription,
                                @Nullable String newPhotoUrl,
                                boolean announcementOnly,
                                @NonNull ChatOperationCallback<Void> callback) {
        String currentUserId = config.getCurrentUserId();
        if (!group.isAdmin(currentUserId)) {
            callback.onError(new ChatError(ChatError.Code.PERMISSION_DENIED,
                    "Only group administrators can update group details"));
            return;
        }
        String cleanName = newName.trim();
        if (cleanName.isEmpty()) {
            callback.onError(new ChatError(ChatError.Code.VALIDATION_ERROR, "Group name cannot be empty"));
            return;
        }
        group.setName(cleanName);
        group.setDescription(newDescription != null ? newDescription.trim() : "");
        group.setPhotoUrl(newPhotoUrl != null && !newPhotoUrl.trim().isEmpty() ? newPhotoUrl.trim() : null);
        group.setAnnouncementOnly(announcementOnly);
        group.setUpdatedAt(System.currentTimeMillis());
        localDb.upsertGroup(group);

        ChatConversation conv = localDb.getConversation(group.getGroupId());
        if (conv != null) {
            conv.setTitle(cleanName);
            conv.setAvatarUrl(group.getPhotoUrl());
            localDb.upsertConversation(conv);
        }

        String root = config.getDatabaseRootPath();
        String gid = group.getGroupId();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/groups/" + gid + "/name", cleanName);
        updates.put(root + "/groups/" + gid + "/description", group.getDescription());
        updates.put(root + "/groups/" + gid + "/photoUrl", group.getPhotoUrl());
        updates.put(root + "/groups/" + gid + "/announcementOnly", announcementOnly);
        updates.put(root + "/groups/" + gid + "/updatedAt", ServerValue.TIMESTAMP);
        updates.put(root + "/conversations/" + gid + "/title", cleanName);
        updates.put(root + "/conversations/" + gid + "/avatarUrl", group.getPhotoUrl());
        for (String memberKey : group.getMemberIds().keySet()) {
            updates.put(root + "/userConversations/" + memberKey + "/" + gid + "/title", cleanName);
            updates.put(root + "/userConversations/" + memberKey + "/" + gid + "/avatarUrl", group.getPhotoUrl());
        }

        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void addMember(@NonNull ChatGroup group,
                          @NonNull String targetUserId,
                          @NonNull ChatOperationCallback<Void> callback) {
        String currentUserId = config.getCurrentUserId();
        if (!group.isAdmin(currentUserId)) {
            callback.onError(new ChatError(ChatError.Code.PERMISSION_DENIED,
                    "Only group administrators can add members"));
            return;
        }
        String gid = group.getGroupId();
        String memberKey = DatabasePaths.sanitizeKey(targetUserId);
        group.getMemberIds().put(memberKey, true);
        localDb.upsertGroup(group);

        String root = config.getDatabaseRootPath();
        Map<String, Object> userConv = new HashMap<>();
        userConv.put("conversationId", gid);
        userConv.put("groupId", gid);
        userConv.put("type", ChatConversation.TYPE_GROUP);
        userConv.put("title", group.getName());
        userConv.put("avatarUrl", group.getPhotoUrl());
        userConv.put("lastMessageTimestamp", System.currentTimeMillis());

        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/groups/" + gid + "/memberIds/" + memberKey, true);
        updates.put(root + "/conversations/" + gid + "/participantIds/" + memberKey, true);
        updates.put(root + "/userConversations/" + memberKey + "/" + gid, userConv);

        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    dispatcher.dispatchGroupMemberAdded(gid, targetUserId);
                    callback.onSuccess(null);
                })
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void removeMember(@NonNull ChatGroup group,
                             @NonNull String targetUserId,
                             @NonNull ChatOperationCallback<Void> callback) {
        String currentUserId = config.getCurrentUserId();
        boolean isSelfLeave = currentUserId.equals(targetUserId);
        if (!isSelfLeave && !group.isAdmin(currentUserId)) {
            callback.onError(new ChatError(ChatError.Code.PERMISSION_DENIED,
                    "Only group administrators can remove other members"));
            return;
        }
        if (group.isOwner(targetUserId) && group.getMemberIds().size() > 1) {
            callback.onError(new ChatError(ChatError.Code.PERMISSION_DENIED,
                    "Transfer group ownership before leaving the group"));
            return;
        }
        String gid = group.getGroupId();
        String memberKey = DatabasePaths.sanitizeKey(targetUserId);
        group.getMemberIds().remove(memberKey);
        group.getAdminIds().remove(memberKey);
        localDb.upsertGroup(group);

        String root = config.getDatabaseRootPath();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/groups/" + gid + "/memberIds/" + memberKey, null);
        updates.put(root + "/groups/" + gid + "/adminIds/" + memberKey, null);
        updates.put(root + "/conversations/" + gid + "/participantIds/" + memberKey, null);
        updates.put(root + "/userConversations/" + memberKey + "/" + gid, null);

        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> {
                    dispatcher.dispatchGroupMemberRemoved(gid, targetUserId);
                    callback.onSuccess(null);
                })
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void setAdminRole(@NonNull ChatGroup group,
                             @NonNull String targetUserId,
                             boolean makeAdmin,
                             @NonNull ChatOperationCallback<Void> callback) {
        if (!group.isAdmin(config.getCurrentUserId())) {
            callback.onError(new ChatError(ChatError.Code.PERMISSION_DENIED,
                    "Only administrators can change member roles"));
            return;
        }
        if (group.isOwner(targetUserId) && !makeAdmin) {
            callback.onError(new ChatError(ChatError.Code.PERMISSION_DENIED,
                    "Cannot demote the group owner"));
            return;
        }
        String memberKey = DatabasePaths.sanitizeKey(targetUserId);
        if (makeAdmin) {
            group.getAdminIds().put(memberKey, true);
        } else {
            group.getAdminIds().remove(memberKey);
        }
        localDb.upsertGroup(group);

        paths.group(group.getGroupId()).child("adminIds").child(memberKey)
                .setValue(makeAdmin ? true : null)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }

    public void transferOwnership(@NonNull ChatGroup group,
                                  @NonNull String newOwnerId,
                                  @NonNull ChatOperationCallback<Void> callback) {
        if (!group.isOwner(config.getCurrentUserId())) {
            callback.onError(new ChatError(ChatError.Code.PERMISSION_DENIED,
                    "Only the group owner can transfer ownership"));
            return;
        }
        String newOwnerKey = DatabasePaths.sanitizeKey(newOwnerId);
        group.setOwnerId(newOwnerId);
        group.getAdminIds().put(newOwnerKey, true);
        group.getMemberIds().put(newOwnerKey, true);
        localDb.upsertGroup(group);

        String root = config.getDatabaseRootPath();
        String gid = group.getGroupId();
        Map<String, Object> updates = new HashMap<>();
        updates.put(root + "/groups/" + gid + "/ownerId", newOwnerId);
        updates.put(root + "/groups/" + gid + "/adminIds/" + newOwnerKey, true);
        updates.put(root + "/groups/" + gid + "/memberIds/" + newOwnerKey, true);

        config.getRealtimeDatabaseReference().updateChildren(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(
                        new ChatError(ChatError.Code.DATABASE_ERROR, e.getMessage(), e)));
    }
}
