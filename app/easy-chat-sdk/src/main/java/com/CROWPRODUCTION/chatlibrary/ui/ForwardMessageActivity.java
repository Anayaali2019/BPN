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
import com.CROWPRODUCTION.chatlibrary.internal.ChatRepository;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.ConversationAdapter;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * Allows the user to select a destination conversation to forward a text message.
 */
public class ForwardMessageActivity extends AppCompatActivity {

    public static final String EXTRA_MESSAGE_TEXT = "crowproduction_chat_extra_forward_text";
    public static final String EXTRA_SOURCE_CONVERSATION_ID = "crowproduction_chat_extra_forward_source";

    private String messageText;
    @Nullable private String sourceConversationId;
    private ProgressBar progressLoading;
    private ConversationAdapter adapter;
    @Nullable private ValueEventListener listener;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_forward_message);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }
        messageText = getIntent().getStringExtra(EXTRA_MESSAGE_TEXT);
        sourceConversationId = getIntent().getStringExtra(EXTRA_SOURCE_CONVERSATION_ID);
        if (messageText == null || messageText.trim().isEmpty()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_forward_message));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView preview = findViewById(R.id.crowproduction_chat_text_forward_preview);
        preview.setText("Forwarding: " + messageText);

        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_forward_targets);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new ConversationAdapter(ChatSDK.getCurrentUserId(), new ConversationAdapter.OnConversationClickListener() {
            @Override
            public void onConversationClick(@NonNull ChatConversation target) {
                ChatSDK.getChatRepository().sendTextMessage(
                        target,
                        messageText,
                        null,
                        true,
                        sourceConversationId,
                        new ChatOperationCallback<ChatMessage>() {
                            @Override
                            public void onSuccess(ChatMessage result) {
                                Toast.makeText(ForwardMessageActivity.this, "Forwarded to " + target.getTitle(), Toast.LENGTH_SHORT).show();
                                finish();
                            }

                            @Override
                            public void onError(@NonNull ChatError error) {
                                Toast.makeText(ForwardMessageActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
                            }
                        }
                );
            }

            @Override public void onConversationLongClick(@NonNull ChatConversation conversation) {}
        });
        recycler.setAdapter(adapter);

        progressLoading.setVisibility(View.VISIBLE);
        listener = ChatSDK.getChatRepository().observeUserConversations(false,
                new ChatRepository.ConversationsListener() {
                    @Override
                    public void onConversationsUpdated(@NonNull List<ChatConversation> conversations) {
                        progressLoading.setVisibility(View.GONE);
                        adapter.setConversations(conversations);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        progressLoading.setVisibility(View.GONE);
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
