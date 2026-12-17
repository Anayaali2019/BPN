package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.CROWPRODUCTION.chatlibrary.internal.DateTimeFormatterUtil;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays all starred messages for the current user with open and unstar actions.
 */
public class StarredMessagesActivity extends AppCompatActivity {

    private ProgressBar progressLoading;
    private TextView txtEmpty;
    private StarredAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_starred_messages);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_starred_messages));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);
        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_starred);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new StarredAdapter(new StarredAdapter.Listener() {
            @Override
            public void onOpen(@NonNull ChatMessage msg) {
                if (msg.getConversationId() != null) {
                    ChatSDK.openConversation(StarredMessagesActivity.this, msg.getConversationId());
                }
            }

            @Override
            public void onLongClick(@NonNull ChatMessage msg) {
                new AlertDialog.Builder(StarredMessagesActivity.this)
                        .setTitle(R.string.crowproduction_chat_string_unstar)
                        .setPositiveButton(R.string.crowproduction_chat_string_unstar, (d, w) -> {
                            if (msg.getConversationId() != null) {
                                ChatSDK.getChatRepository().toggleStarMessage(
                                        msg.getConversationId(), msg, false,
                                        new ChatOperationCallback<Void>() {
                                            @Override public void onSuccess(Void r) { loadStarred(); }
                                            @Override public void onError(@NonNull ChatError e) {}
                                        });
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            }
        });
        recycler.setAdapter(adapter);

        loadStarred();
    }

    private void loadStarred() {
        progressLoading.setVisibility(View.VISIBLE);
        ChatSDK.getChatRepository().loadStarredMessages(new ChatOperationCallback<List<ChatMessage>>() {
            @Override
            public void onSuccess(List<ChatMessage> result) {
                progressLoading.setVisibility(View.GONE);
                adapter.setItems(result);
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

    private static class StarredAdapter extends RecyclerView.Adapter<StarredAdapter.Holder> {
        interface Listener {
            void onOpen(@NonNull ChatMessage msg);
            void onLongClick(@NonNull ChatMessage msg);
        }

        private final List<ChatMessage> items = new ArrayList<>();
        private final Listener listener;

        StarredAdapter(Listener listener) { this.listener = listener; }

        void setItems(List<ChatMessage> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.crowproduction_chat_item_starred_message, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            ChatMessage m = items.get(position);
            holder.sender.setText(m.getSenderName() != null ? m.getSenderName() : m.getSenderId());
            holder.time.setText(DateTimeFormatterUtil.formatDateTime(m.getTimestamp()));
            holder.body.setText(m.getText());
            holder.itemView.setOnClickListener(v -> listener.onOpen(m));
            holder.itemView.setOnLongClickListener(v -> {
                listener.onLongClick(m);
                return true;
            });
        }

        @Override public int getItemCount() { return items.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView sender, time, body;
            Holder(@NonNull View itemView) {
                super(itemView);
                sender = itemView.findViewById(R.id.crowproduction_chat_text_starred_sender);
                time = itemView.findViewById(R.id.crowproduction_chat_text_starred_time);
                body = itemView.findViewById(R.id.crowproduction_chat_text_starred_body);
            }
        }
    }
}
