package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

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
import com.CROWPRODUCTION.chatlibrary.internal.ChatRepository;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.ConversationAdapter;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * Displays archived conversations with unarchive and open actions.
 */
public class ArchivedConversationsActivity extends AppCompatActivity {

    private ConversationAdapter adapter;
    private ProgressBar progressLoading;
    private TextView txtEmpty;
    @Nullable private ValueEventListener listener;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_archived_conversations);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_archived));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);
        RecyclerView recyclerView = findViewById(R.id.crowproduction_chat_recycler_archived);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new ConversationAdapter(ChatSDK.getCurrentUserId(), new ConversationAdapter.OnConversationClickListener() {
            @Override
            public void onConversationClick(@NonNull ChatConversation conversation) {
                ChatSDK.openConversation(ArchivedConversationsActivity.this, conversation.getConversationId());
            }

            @Override
            public void onConversationLongClick(@NonNull ChatConversation conversation) {
                new AlertDialog.Builder(ArchivedConversationsActivity.this)
                        .setTitle(conversation.getTitle())
                        .setPositiveButton(R.string.crowproduction_chat_string_unarchive, (d, w) ->
                                ChatSDK.getChatRepository().setArchived(conversation.getConversationId(), false,
                                        new ChatOperationCallback<Void>() {
                                            @Override public void onSuccess(Void r) {}
                                            @Override public void onError(@NonNull ChatError e) {}
                                        }))
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });
        recyclerView.setAdapter(adapter);

        progressLoading.setVisibility(View.VISIBLE);
        listener = ChatSDK.getChatRepository().observeUserConversations(true,
                new ChatRepository.ConversationsListener() {
                    @Override
                    public void onConversationsUpdated(@NonNull List<ChatConversation> conversations) {
                        progressLoading.setVisibility(View.GONE);
                        adapter.setConversations(conversations);
                        txtEmpty.setVisibility(conversations.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        progressLoading.setVisibility(View.GONE);
                        txtEmpty.setVisibility(View.VISIBLE);
                        txtEmpty.setText(error.getMessage());
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (listener != null && ChatSDK.isInitialized()) {
            ChatSDK.getChatRepository().removeUserConversationsListener(listener);
        }
        super.onDestroy();
    }
}
