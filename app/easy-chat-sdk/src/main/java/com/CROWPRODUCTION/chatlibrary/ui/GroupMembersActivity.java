package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.GroupMemberAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages group members: add member, remove member, promote/demote admin, and transfer ownership.
 */
public class GroupMembersActivity extends AppCompatActivity {

    public static final String EXTRA_GROUP_ID = "crowproduction_chat_extra_group_id";

    private String groupId;
    @Nullable private ChatGroup group;
    private View addMemberBar;
    private EditText editAddMemberId;
    private GroupMemberAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_group_members);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }
        groupId = getIntent().getStringExtra(EXTRA_GROUP_ID);
        if (groupId == null) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_group_members));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        addMemberBar = findViewById(R.id.crowproduction_chat_layout_add_member);
        editAddMemberId = findViewById(R.id.crowproduction_chat_edit_add_member_id);
        Button btnAdd = findViewById(R.id.crowproduction_chat_btn_add_member);

        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_members);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new GroupMemberAdapter(new ChatGroup(), this::onMemberClicked);
        recycler.setAdapter(adapter);

        btnAdd.setOnClickListener(v -> {
            if (group == null) return;
            String uid = editAddMemberId.getText().toString().trim();
            if (uid.isEmpty()) return;
            ChatSDK.getGroupRepository().addMember(group, uid, new ChatOperationCallback<Void>() {
                @Override
                public void onSuccess(Void r) {
                    editAddMemberId.setText("");
                    loadGroupAndMembers();
                }

                @Override
                public void onError(@NonNull ChatError e) {
                    Toast.makeText(GroupMembersActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });

        loadGroupAndMembers();
    }

    private void loadGroupAndMembers() {
        ChatSDK.getGroupRepository().fetchGroup(groupId, new ChatOperationCallback<ChatGroup>() {
            @Override
            public void onSuccess(ChatGroup g) {
                group = g;
                addMemberBar.setVisibility(g.isAdmin(ChatSDK.getCurrentUserId()) ? View.VISIBLE : View.GONE);

                List<String> memberIds = new ArrayList<>(g.getMemberIds().keySet());
                List<ChatUser> resolved = new ArrayList<>();
                if (memberIds.isEmpty()) {
                    adapter.update(g, resolved);
                    return;
                }
                final int[] remaining = {memberIds.size()};
                for (String uid : memberIds) {
                    ChatSDK.getUserRepository().fetchUser(uid, new ChatOperationCallback<ChatUser>() {
                        @Override
                        public void onSuccess(ChatUser user) {
                            resolved.add(user);
                            if (--remaining[0] == 0) adapter.update(g, resolved);
                        }

                        @Override
                        public void onError(@NonNull ChatError error) {
                            resolved.add(new ChatUser(uid, uid));
                            if (--remaining[0] == 0) adapter.update(g, resolved);
                        }
                    });
                }
            }

            @Override
            public void onError(@NonNull ChatError error) {
                Toast.makeText(GroupMembersActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void onMemberClicked(@NonNull ChatUser member) {
        if (group == null) return;
        String current = ChatSDK.getCurrentUserId();
        if (!group.isAdmin(current) || current.equals(member.getUserId())) {
            return;
        }
        boolean targetIsAdmin = group.isAdmin(member.getUserId());
        List<String> options = new ArrayList<>();
        options.add(targetIsAdmin ? "Demote from Admin" : "Make Group Admin");
        if (group.isOwner(current)) {
            options.add("Transfer Ownership");
        }
        options.add("Remove Member");

        new AlertDialog.Builder(this)
                .setTitle(member.getDisplayName())
                .setItems(options.toArray(new String[0]), (d, which) -> {
                    String choice = options.get(which);
                    if (choice.contains("Admin")) {
                        ChatSDK.getGroupRepository().setAdminRole(group, member.getUserId(), !targetIsAdmin,
                                new ChatOperationCallback<Void>() {
                                    @Override public void onSuccess(Void r) { loadGroupAndMembers(); }
                                    @Override public void onError(@NonNull ChatError e) {
                                        Toast.makeText(GroupMembersActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                });
                    } else if (choice.contains("Transfer")) {
                        ChatSDK.getGroupRepository().transferOwnership(group, member.getUserId(),
                                new ChatOperationCallback<Void>() {
                                    @Override public void onSuccess(Void r) { loadGroupAndMembers(); }
                                    @Override public void onError(@NonNull ChatError e) {
                                        Toast.makeText(GroupMembersActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                });
                    } else {
                        ChatSDK.getGroupRepository().removeMember(group, member.getUserId(),
                                new ChatOperationCallback<Void>() {
                                    @Override public void onSuccess(Void r) { loadGroupAndMembers(); }
                                    @Override public void onError(@NonNull ChatError e) {
                                        Toast.makeText(GroupMembersActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                                    }
                                });
                    }
                })
                .show();
    }
}
