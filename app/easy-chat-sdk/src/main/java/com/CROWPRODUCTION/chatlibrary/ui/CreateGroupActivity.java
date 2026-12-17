package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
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
import com.CROWPRODUCTION.chatlibrary.ui.adapters.UserAdapter;

import java.util.List;

/**
 * Screen for creating a new group chat (including optional announcement-only mode).
 */
public class CreateGroupActivity extends AppCompatActivity {

    private EditText editName;
    private EditText editDesc;
    private EditText editPhotoUrl;
    private SwitchCompat switchAnnouncement;
    private UserAdapter userAdapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_create_group);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_create_group));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        editName = findViewById(R.id.crowproduction_chat_edit_group_name);
        editDesc = findViewById(R.id.crowproduction_chat_edit_group_description);
        editPhotoUrl = findViewById(R.id.crowproduction_chat_edit_group_photo_url);
        switchAnnouncement = findViewById(R.id.crowproduction_chat_switch_announcement_only);
        switchAnnouncement.setVisibility(
                ChatSDK.getConfig().getFeatureConfig().isAnnouncementGroupsEnabled() ? View.VISIBLE : View.GONE);

        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_select_members);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        userAdapter = new UserAdapter(true, null, user -> {});
        recycler.setAdapter(userAdapter);

        ChatSDK.getUserRepository().discoverUsers(null, ChatSDK.getCurrentUserId(),
                new ChatOperationCallback<List<ChatUser>>() {
                    @Override public void onSuccess(List<ChatUser> result) { userAdapter.setUsers(result); }
                    @Override public void onError(@NonNull ChatError error) {}
                });

        Button btnCreate = findViewById(R.id.crowproduction_chat_btn_create_group_submit);
        btnCreate.setOnClickListener(v -> {
            btnCreate.setEnabled(false);
            ChatSDK.getGroupRepository().createGroup(
                    editName.getText().toString(),
                    editDesc.getText().toString(),
                    editPhotoUrl.getText().toString(),
                    switchAnnouncement.isChecked(),
                    userAdapter.getSelectedUserIds(),
                    new ChatOperationCallback<ChatGroup>() {
                        @Override
                        public void onSuccess(ChatGroup group) {
                            ChatSDK.openGroup(CreateGroupActivity.this, group.getGroupId());
                            finish();
                        }

                        @Override
                        public void onError(@NonNull ChatError error) {
                            btnCreate.setEnabled(true);
                            Toast.makeText(CreateGroupActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }
}
