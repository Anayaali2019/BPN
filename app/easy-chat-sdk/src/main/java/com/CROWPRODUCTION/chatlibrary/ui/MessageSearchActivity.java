package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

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
import com.CROWPRODUCTION.chatlibrary.internal.DateTimeFormatterUtil;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Searches messages within a single conversation or across all user conversations.
 */
public class MessageSearchActivity extends AppCompatActivity {

    public static final String EXTRA_CONVERSATION_ID = "crowproduction_chat_extra_conversation_id";

    @Nullable private String conversationId;
    private ProgressBar progressLoading;
    private TextView txtEmpty;
    private SearchResultAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_message_search);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }
        conversationId = getIntent().getStringExtra(EXTRA_CONVERSATION_ID);

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_message_search));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        EditText editQuery = findViewById(R.id.crowproduction_chat_edit_search_messages);
        Button btnSearch = findViewById(R.id.crowproduction_chat_btn_run_search);
        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);

        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_search_results);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        adapter = new SearchResultAdapter(msg -> {
            if (msg.getConversationId() != null) {
                ChatSDK.openConversation(this, msg.getConversationId());
            }
        });
        recycler.setAdapter(adapter);

        btnSearch.setOnClickListener(v -> {
            progressLoading.setVisibility(View.VISIBLE);
            txtEmpty.setVisibility(View.GONE);
            ChatSDK.getChatRepository().searchMessages(conversationId, editQuery.getText().toString(),
                    new ChatOperationCallback<List<ChatMessage>>() {
                        @Override
                        public void onSuccess(List<ChatMessage> result) {
                            progressLoading.setVisibility(View.GONE);
                            adapter.setResults(result);
                            txtEmpty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
                        }

                        @Override
                        public void onError(@NonNull ChatError error) {
                            progressLoading.setVisibility(View.GONE);
                            txtEmpty.setVisibility(View.VISIBLE);
                            txtEmpty.setText(error.getMessage());
                        }
                    });
        });
    }

    private static class SearchResultAdapter extends RecyclerView.Adapter<SearchResultAdapter.Holder> {
        interface Click { void onClick(@NonNull ChatMessage msg); }
        private final List<ChatMessage> items = new ArrayList<>();
        private final Click click;

        SearchResultAdapter(Click click) { this.click = click; }

        void setResults(List<ChatMessage> list) {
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
            holder.itemView.setOnClickListener(v -> click.onClick(m));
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
