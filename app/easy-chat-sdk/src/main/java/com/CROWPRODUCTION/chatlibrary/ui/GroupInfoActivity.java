package com.CROWPRODUCTION.chatlibrary.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.AvatarLoader;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;

/**
 * Group information screen allowing admins to update details, toggle announcement mode,
 * share invite code, mute, manage members, or leave group.
 */
public class GroupInfoActivity extends AppCompatActivity {

    public static final String EXTRA_GROUP_ID = "crowproduction_chat_extra_group_id";

    private String groupId;
    @Nullable private ChatGroup group;

    private ImageView imgAvatar;
    private EditText editName;
    private EditText editDescription;
    private EditText editPhotoUrl;
    private SwitchCompat switchAnnouncement;
    private Button btnSave;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_group_info);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }
        groupId = getIntent().getStringExtra(EXTRA_GROUP_ID);
        if (groupId == null || groupId.trim().isEmpty()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_group_info));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        imgAvatar = findViewById(R.id.crowproduction_chat_img_group_avatar);
        editName = findViewById(R.id.crowproduction_chat_edit_group_name);
        editDescription = findViewById(R.id.crowproduction_chat_edit_group_description);
        editPhotoUrl = findViewById(R.id.crowproduction_chat_edit_group_photo_url);
        switchAnnouncement = findViewById(R.id.crowproduction_chat_switch_announcement_only);
        btnSave = findViewById(R.id.crowproduction_chat_btn_save_group);

        Button btnManageMembers = findViewById(R.id.crowproduction_chat_btn_manage_members);
        Button btnInvite = findViewById(R.id.crowproduction_chat_btn_invite_group);
        Button btnMute = findViewById(R.id.crowproduction_chat_btn_mute_group);
        Button btnLeave = findViewById(R.id.crowproduction_chat_btn_leave_group);

        btnManageMembers.setOnClickListener(v -> {
            Intent i = new Intent(this, GroupMembersActivity.class);
            i.putExtra(GroupMembersActivity.EXTRA_GROUP_ID, groupId);
            startActivity(i);
        });

        btnInvite.setOnClickListener(v -> {
            if (group == null) return;
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT,
                    "Join group \"" + group.getName() + "\" (Invite code: " + group.getInviteCode() + ")");
            startActivity(Intent.createChooser(share, "Share Group Invite"));
        });

        btnMute.setOnClickListener(v ->
                ChatSDK.getChatRepository().setMuted(groupId, true, new ChatOperationCallback<Void>() {
                    @Override public void onSuccess(Void r) {
                        Toast.makeText(GroupInfoActivity.this, "Group muted", Toast.LENGTH_SHORT).show();
                    }
                    @Override public void onError(@NonNull ChatError e) {}
                }));

        btnLeave.setOnClickListener(v -> {
            if (group == null) return;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.crowproduction_chat_string_leave_group)
                    .setMessage("Are you sure you want to leave this group?")
                    .setPositiveButton("Leave", (d, w) ->
                            ChatSDK.getGroupRepository().removeMember(group, ChatSDK.getCurrentUserId(),
                                    new ChatOperationCallback<Void>() {
                                        @Override public void onSuccess(Void r) { finish(); }
                                        @Override public void onError(@NonNull ChatError e) {
                                            Toast.makeText(GroupInfoActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                                        }
                                    }))
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        btnSave.setOnClickListener(v -> {
            if (group == null) return;
            ChatSDK.getGroupRepository().updateGroupInfo(
                    group,
                    editName.getText().toString(),
                    editDescription.getText().toString(),
                    editPhotoUrl.getText().toString(),
                    switchAnnouncement.isChecked(),
                    new ChatOperationCallback<Void>() {
                        @Override public void onSuccess(Void r) {
                            Toast.makeText(GroupInfoActivity.this, "Group updated", Toast.LENGTH_SHORT).show();
                        }
                        @Override public void onError(@NonNull ChatError e) {
                            Toast.makeText(GroupInfoActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        loadGroup();
    }

    private void loadGroup() {
        ChatSDK.getGroupRepository().fetchGroup(groupId, new ChatOperationCallback<ChatGroup>() {
            @Override
            public void onSuccess(ChatGroup result) {
                group = result;
                editName.setText(result.getName());
                editDescription.setText(result.getDescription());
                editPhotoUrl.setText(result.getPhotoUrl());
                switchAnnouncement.setChecked(result.isAnnouncementOnly());
                AvatarLoader.loadGroupAvatar(GroupInfoActivity.this, result.getPhotoUrl(), imgAvatar);

                boolean isAdmin = result.isAdmin(ChatSDK.getCurrentUserId());
                editName.setEnabled(isAdmin);
                editDescription.setEnabled(isAdmin);
                editPhotoUrl.setEnabled(isAdmin);
                switchAnnouncement.setEnabled(isAdmin && ChatSDK.getConfig().getFeatureConfig().isAnnouncementGroupsEnabled());
                btnSave.setVisibility(isAdmin ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(@NonNull ChatError error) {
                Toast.makeText(GroupInfoActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
