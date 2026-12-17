package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.CROWPRODUCTION.chatlibrary.internal.DateTimeFormatterUtil;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Displays per-recipient database-confirmed delivery and read timestamps for a message.
 */
public class MessageInfoActivity extends AppCompatActivity {

    public static final String EXTRA_MESSAGE = "crowproduction_chat_extra_message";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_message_info);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }
        ChatMessage msg = (ChatMessage) getIntent().getSerializableExtra(EXTRA_MESSAGE);
        if (msg == null) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_message_info));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        TextView txtMsg = findViewById(R.id.crowproduction_chat_text_info_message);
        TextView txtSent = findViewById(R.id.crowproduction_chat_text_info_sent_time);
        txtMsg.setText(msg.getText());
        txtSent.setText("Sent: " + DateTimeFormatterUtil.formatDateTime(msg.getTimestamp()));

        Set<String> recipients = new LinkedHashSet<>();
        recipients.addAll(msg.getDeliveredTo().keySet());
        recipients.addAll(msg.getReadBy().keySet());
        recipients.remove(msg.getSenderId());

        List<ReceiptRow> rows = new ArrayList<>();
        for (String uid : recipients) {
            Long deliveredAt = msg.getDeliveredTo().get(uid);
            Long readAt = msg.getReadBy().get(uid);
            rows.add(new ReceiptRow(uid, deliveredAt != null ? deliveredAt : 0L, readAt != null ? readAt : 0L));
        }

        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_receipts);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));
        recycler.setAdapter(new ReceiptAdapter(rows));
    }

    private static class ReceiptRow {
        final String userId;
        final long deliveredAt;
        final long readAt;

        ReceiptRow(String userId, long deliveredAt, long readAt) {
            this.userId = userId;
            this.deliveredAt = deliveredAt;
            this.readAt = readAt;
        }
    }

    private static class ReceiptAdapter extends RecyclerView.Adapter<ReceiptAdapter.Holder> {
        private final List<ReceiptRow> rows;

        ReceiptAdapter(List<ReceiptRow> rows) { this.rows = rows; }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.crowproduction_chat_item_receipt_user, parent, false);
            return new Holder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            ReceiptRow r = rows.get(position);
            holder.user.setText(r.userId);
            holder.delivered.setText(r.deliveredAt > 0
                    ? "Delivered: " + DateTimeFormatterUtil.formatDateTime(r.deliveredAt)
                    : "Delivered: Pending");
            holder.read.setText(r.readAt > 0
                    ? "Read: " + DateTimeFormatterUtil.formatDateTime(r.readAt)
                    : "Read: Not yet");
        }

        @Override public int getItemCount() { return rows.size(); }

        static class Holder extends RecyclerView.ViewHolder {
            final TextView user, delivered, read;
            Holder(@NonNull View itemView) {
                super(itemView);
                user = itemView.findViewById(R.id.crowproduction_chat_text_receipt_user);
                delivered = itemView.findViewById(R.id.crowproduction_chat_text_receipt_delivered);
                read = itemView.findViewById(R.id.crowproduction_chat_text_receipt_read);
            }
        }
    }
}
