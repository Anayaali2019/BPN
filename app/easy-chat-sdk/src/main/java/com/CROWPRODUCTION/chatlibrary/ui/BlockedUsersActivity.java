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

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.UserAdapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays users blocked by the current user and lets them unblock any entry.
 */
public class BlockedUsersActivity extends AppCompatActivity {

    private ProgressBar progressLoading;
    private TextView txtEmpty;
    private UserAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_blocked_users);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_blocked_users));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);
        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_blocked);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new UserAdapter(false, "Unblock", user ->
                ChatSDK.getChatRepository().unblockUser(user.getUserId(), new ChatOperationCallback<Void>() {
                    @Override public void onSuccess(Void r) { loadBlocked(); }
                    @Override public void onError(@NonNull ChatError e) {
                        Toast.makeText(BlockedUsersActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }));
        recycler.setAdapter(adapter);

        loadBlocked();
    }

    private void loadBlocked() {
        progressLoading.setVisibility(View.VISIBLE);
        ChatSDK.getChatRepository().loadBlockedUsers(new ChatOperationCallback<List<String>>() {
            @Override
            public void onSuccess(List<String> ids) {
                if (ids.isEmpty()) {
                    progressLoading.setVisibility(View.GONE);
                    adapter.setUsers(new ArrayList<>());
                    txtEmpty.setVisibility(View.VISIBLE);
                    return;
                }
                List<ChatUser> resolved = new ArrayList<>();
                final int[] remaining = {ids.size()};
                for (String uid : ids) {
                    ChatSDK.getUserRepository().fetchUser(uid, new ChatOperationCallback<ChatUser>() {
                        @Override public void onSuccess(ChatUser user) {
                            resolved.add(user);
                            if (--remaining[0] == 0) render(resolved);
                        }
                        @Override public void onError(@NonNull ChatError error) {
                            resolved.add(new ChatUser(uid, uid));
                            if (--remaining[0] == 0) render(resolved);
                        }
                    });
                }
            }

            @Override
            public void onError(@NonNull ChatError error) {
                progressLoading.setVisibility(View.GONE);
                txtEmpty.setVisibility(View.VISIBLE);
                txtEmpty.setText(error.getMessage());
            }
        });
    }

    private void render(List<ChatUser> users) {
        progressLoading.setVisibility(View.GONE);
        adapter.setUsers(users);
        txtEmpty.setVisibility(users.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
