package com.CROWPRODUCTION.chatlibrary.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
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
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOpenCallback;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.ChatRepository;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.ConversationAdapter;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Primary conversation list activity showing active private, group, and admin chats.
 */
public class ConversationListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ProgressBar progressLoading;
    private LinearLayout layoutEmpty;
    private TextView txtEmpty;
    private EditText editSearch;
    private ConversationAdapter adapter;

    private final List<ChatConversation> allConversations = new ArrayList<>();
    @Nullable private ValueEventListener conversationsListener;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_conversation_list);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        View root = findViewById(R.id.crowproduction_chat_root_conversations);
        ThemeManager.applyConversationListBackground(this, root);

        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.crowproduction_chat_recycler_conversations);
        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        layoutEmpty = findViewById(R.id.crowproduction_chat_layout_empty);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);
        editSearch = findViewById(R.id.crowproduction_chat_edit_search_chats);
        FloatingActionButton fab = findViewById(R.id.crowproduction_chat_fab_new_chat);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new ConversationAdapter(ChatSDK.getCurrentUserId(), new ConversationAdapter.OnConversationClickListener() {
            @Override
            public void onConversationClick(@NonNull ChatConversation conversation) {
                ChatSDK.openConversation(ConversationListActivity.this, conversation.getConversationId());
            }

            @Override
            public void onConversationLongClick(@NonNull ChatConversation conversation) {
                showConversationOptions(conversation);
            }
        });
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> ChatSDK.openNewConversation(this));

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterConversations(s != null ? s.toString() : "");
            }
        });

        observeConversations();
    }

    private void observeConversations() {
        progressLoading.setVisibility(View.VISIBLE);
        conversationsListener = ChatSDK.getChatRepository().observeUserConversations(
                false,
                new ChatRepository.ConversationsListener() {
                    @Override
                    public void onConversationsUpdated(@NonNull List<ChatConversation> conversations) {
                        progressLoading.setVisibility(View.GONE);
                        allConversations.clear();
                        allConversations.addAll(conversations);
                        filterConversations(editSearch.getText() != null ? editSearch.getText().toString() : "");
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        progressLoading.setVisibility(View.GONE);
                        layoutEmpty.setVisibility(View.VISIBLE);
                        txtEmpty.setText(error.getMessage());
                    }
                });
    }

    private void filterConversations(@NonNull String query) {
        String q = query.trim().toLowerCase(Locale.getDefault());
        List<ChatConversation> filtered = new ArrayList<>();
        for (ChatConversation conv : allConversations) {
            if (q.isEmpty() || conv.getTitle().toLowerCase(Locale.getDefault()).contains(q)
                    || (conv.getLastMessageText() != null && conv.getLastMessageText().toLowerCase(Locale.getDefault()).contains(q))) {
                filtered.add(conv);
            }
        }
        adapter.setConversations(filtered);
        layoutEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        if (filtered.isEmpty()) {
            txtEmpty.setText(q.isEmpty() ? R.string.crowproduction_chat_string_empty_chats
                    : R.string.crowproduction_chat_string_empty_search);
        }
    }

    private void showConversationOptions(@NonNull ChatConversation conv) {
        boolean muted = conv.isMutedBy(ChatSDK.getCurrentUserId());
        String[] options = {
                muted ? getString(R.string.crowproduction_chat_string_unmute)
                        : getString(R.string.crowproduction_chat_string_mute),
                getString(R.string.crowproduction_chat_string_archive)
        };
        new AlertDialog.Builder(this)
                .setTitle(conv.getTitle())
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        ChatSDK.getChatRepository().setMuted(conv.getConversationId(), !muted,
                                new ChatOperationCallback<Void>() {
                                    @Override public void onSuccess(Void r) {}
                                    @Override public void onError(@NonNull ChatError e) {}
                                });
                    } else if (which == 1) {
                        ChatSDK.getChatRepository().setArchived(conv.getConversationId(), true,
                                new ChatOperationCallback<Void>() {
                                    @Override public void onSuccess(Void r) {}
                                    @Override public void onError(@NonNull ChatError e) {}
                                });
                    }
                })
                .show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.crowproduction_chat_menu_conversations, menu);
        MenuItem support = menu.findItem(R.id.crowproduction_chat_menu_action_support);
        if (support != null) {
            support.setVisible(ChatSDK.getConfig().getAdminConfig().isEnabled()
                    && ChatSDK.getConfig().getFeatureConfig().isAdminChatEnabled());
        }
        MenuItem starred = menu.findItem(R.id.crowproduction_chat_menu_action_starred);
        if (starred != null) {
            starred.setVisible(ChatSDK.getConfig().getFeatureConfig().isStarredMessagesEnabled());
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.crowproduction_chat_menu_action_search) {
            startActivity(new Intent(this, MessageSearchActivity.class));
            return true;
        } else if (id == R.id.crowproduction_chat_menu_action_support) {
            ChatSDK.openAdminChat(this, new ChatOpenCallback() {
                @Override public void onSuccess(@NonNull String conversationId) {}
                @Override public void onError(@NonNull ChatError error) {
                    Toast.makeText(ConversationListActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
            return true;
        } else if (id == R.id.crowproduction_chat_menu_action_starred) {
            ChatSDK.openStarredMessages(this);
            return true;
        } else if (id == R.id.crowproduction_chat_menu_action_archived) {
            ChatSDK.openArchivedConversations(this);
            return true;
        } else if (id == R.id.crowproduction_chat_menu_action_settings) {
            ChatSDK.openChatSettings(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onDestroy() {
        if (conversationsListener != null && ChatSDK.isInitialized()) {
            ChatSDK.getChatRepository().removeUserConversationsListener(conversationsListener);
        }
        super.onDestroy();
    }
}
