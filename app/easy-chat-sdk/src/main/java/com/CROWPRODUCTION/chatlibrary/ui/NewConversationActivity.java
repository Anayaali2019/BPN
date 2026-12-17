package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.ChatFeatureConfig;
import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOpenCallback;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.UserAdapter;

import java.util.List;

/**
 * New conversation launcher offering Create Group, Contact Discovery, Support Chat, and direct user selection.
 */
public class NewConversationActivity extends AppCompatActivity {

    private UserAdapter adapter;
    private ProgressBar progressLoading;
    private TextView txtEmpty;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_new_conversation);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_new_conversation));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        ChatFeatureConfig features = ChatSDK.getConfig().getFeatureConfig();
        View btnGroup = findViewById(R.id.crowproduction_chat_action_create_group);
        View btnDiscover = findViewById(R.id.crowproduction_chat_action_discover_contacts);
        View btnSupport = findViewById(R.id.crowproduction_chat_action_admin_support);

        btnGroup.setVisibility(features.isGroupChatEnabled() && features.isGroupCreationEnabled()
                ? View.VISIBLE : View.GONE);
        btnDiscover.setVisibility(features.isContactDiscoveryEnabled() ? View.VISIBLE : View.GONE);
        btnSupport.setVisibility(features.isAdminChatEnabled() && ChatSDK.getConfig().getAdminConfig().isEnabled()
                ? View.VISIBLE : View.GONE);

        btnGroup.setOnClickListener(v -> ChatSDK.openCreateGroup(this));
        btnDiscover.setOnClickListener(v -> ChatSDK.openContactDiscovery(this));
        btnSupport.setOnClickListener(v -> ChatSDK.openAdminChat(this, new ChatOpenCallback() {
            @Override public void onSuccess(@NonNull String conversationId) { finish(); }
            @Override public void onError(@NonNull ChatError error) {
                Toast.makeText(NewConversationActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }));

        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);
        RecyclerView recyclerUsers = findViewById(R.id.crowproduction_chat_recycler_users);
        recyclerUsers.setLayoutManager(new LinearLayoutManager(this));
        recyclerUsers.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new UserAdapter(false, null, user -> {
            ChatSDK.getCallbackDispatcher().dispatchUserSelected(user);
            ChatSDK.openChat(this, user.getUserId(), new ChatOpenCallback() {
                @Override public void onSuccess(@NonNull String conversationId) { finish(); }
                @Override public void onError(@NonNull ChatError error) {
                    Toast.makeText(NewConversationActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
        recyclerUsers.setAdapter(adapter);

        progressLoading.setVisibility(View.VISIBLE);
        ChatSDK.getUserRepository().discoverUsers(null, ChatSDK.getCurrentUserId(),
                new ChatOperationCallback<List<ChatUser>>() {
                    @Override
                    public void onSuccess(List<ChatUser> result) {
                        progressLoading.setVisibility(View.GONE);
                        adapter.setUsers(result);
                        txtEmpty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        progressLoading.setVisibility(View.GONE);
                        txtEmpty.setVisibility(View.VISIBLE);
                        txtEmpty.setText(error.getMessage());
                    }
                });
    }
}
