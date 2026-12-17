package com.CROWPRODUCTION.chatlibrary.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.ChatFeatureConfig;
import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.ChatThemeConfig;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.internal.DateTimeFormatterUtil;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessageStatus;
import com.CROWPRODUCTION.chatlibrary.models.MessageListItem;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter rendering date separators and incoming/outgoing message bubbles
 * with real delivery/read status ticks, reply quotes, forwarded tags, stars, and reactions.
 */
public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnMessageActionListener {
        void onMessageClick(@NonNull ChatMessage message);
        void onMessageLongClick(@NonNull ChatMessage message);
    }

    private final List<MessageListItem> items = new ArrayList<>();
    private final String currentUserId;
    private final boolean isGroupChat;
    private final OnMessageActionListener listener;

    public MessageAdapter(@NonNull String currentUserId,
                          boolean isGroupChat,
                          @NonNull OnMessageActionListener listener) {
        this.currentUserId = currentUserId;
        this.isGroupChat = isGroupChat;
        this.listener = listener;
    }

    public void setMessages(@NonNull List<ChatMessage> sortedMessages) {
        items.clear();
        long previousTimestamp = 0L;
        for (ChatMessage msg : sortedMessages) {
            if (msg.isDeletedForUser(currentUserId)) {
                continue;
            }
            if (previousTimestamp == 0L || !DateTimeFormatterUtil.isSameDay(previousTimestamp, msg.getTimestamp())) {
                items.add(MessageListItem.dateHeader(DateTimeFormatterUtil.formatDateSeparator(msg.getTimestamp())));
            }
            items.add(MessageListItem.message(msg, currentUserId));
            previousTimestamp = msg.getTimestamp();
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).getItemType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        ChatThemeConfig theme = ThemeManager.getTheme();
        if (viewType == MessageListItem.VIEW_TYPE_DATE_HEADER) {
            View v = inflater.inflate(R.layout.crowproduction_chat_item_date_separator, parent, false);
            return new DateViewHolder(v);
        } else if (viewType == MessageListItem.VIEW_TYPE_OUTGOING) {
            int layoutId = theme.getCustomOutgoingMessageLayoutResId() != 0
                    ? theme.getCustomOutgoingMessageLayoutResId()
                    : R.layout.crowproduction_chat_item_message_outgoing;
            return new MessageViewHolder(inflater.inflate(layoutId, parent, false), true);
        } else {
            int layoutId = theme.getCustomIncomingMessageLayoutResId() != 0
                    ? theme.getCustomIncomingMessageLayoutResId()
                    : R.layout.crowproduction_chat_item_message_incoming;
            return new MessageViewHolder(inflater.inflate(layoutId, parent, false), false);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        MessageListItem item = items.get(position);
        if (holder instanceof DateViewHolder) {
            ((DateViewHolder) holder).label.setText(item.getDateLabel());
        } else if (holder instanceof MessageViewHolder && item.getMessage() != null) {
            bindMessage((MessageViewHolder) holder, item.getMessage());
        }
    }

    private void bindMessage(@NonNull MessageViewHolder holder, @NonNull ChatMessage msg) {
        Context ctx = holder.itemView.getContext();
        ChatThemeConfig theme = ThemeManager.getTheme();
        ChatFeatureConfig features = ChatSDK.isInitialized()
                ? ChatSDK.getConfig().getFeatureConfig()
                : ChatFeatureConfig.defaults();

        if (holder.bubbleContainer != null) {
            if (holder.outgoing) {
                ThemeManager.applyOutgoingBubble(ctx, holder.bubbleContainer);
            } else {
                ThemeManager.applyIncomingBubble(ctx, holder.bubbleContainer);
            }
        }

        if (holder.senderName != null) {
            if (!holder.outgoing && isGroupChat) {
                holder.senderName.setVisibility(View.VISIBLE);
                holder.senderName.setText(msg.getSenderName() != null ? msg.getSenderName() : msg.getSenderId());
            } else {
                holder.senderName.setVisibility(View.GONE);
            }
        }

        if (holder.forwardedLabel != null) {
            holder.forwardedLabel.setVisibility(msg.isForwarded() ? View.VISIBLE : View.GONE);
        }

        if (holder.replyQuote != null) {
            if (msg.getReplyToMessageId() != null && msg.getReplyToText() != null) {
                holder.replyQuote.setVisibility(View.VISIBLE);
                if (holder.quoteSender != null) {
                    holder.quoteSender.setText(msg.getReplyToSenderName() != null ? msg.getReplyToSenderName() : "");
                }
                if (holder.quoteBody != null) {
                    holder.quoteBody.setText(msg.getReplyToText());
                }
            } else {
                holder.replyQuote.setVisibility(View.GONE);
            }
        }

        if (holder.body != null) {
            holder.body.setText(msg.isDeletedForEveryone() ? "This message was deleted" : msg.getText());
            holder.body.setTextColor(ThemeManager.resolveColor(
                    ctx,
                    holder.outgoing ? theme.getOutgoingTextColor() : theme.getIncomingTextColor(),
                    holder.outgoing ? R.color.crowproduction_chat_color_outgoing_text
                            : R.color.crowproduction_chat_color_incoming_text
            ));
            ThemeManager.applyFont(ctx, holder.body);
        }

        if (holder.time != null) {
            holder.time.setText(DateTimeFormatterUtil.formatTime(msg.getTimestamp()));
            holder.time.setTextColor(ThemeManager.resolveColor(
                    ctx,
                    holder.outgoing ? theme.getOutgoingTimestampColor() : theme.getIncomingTimestampColor(),
                    holder.outgoing ? R.color.crowproduction_chat_color_outgoing_timestamp
                            : R.color.crowproduction_chat_color_incoming_timestamp
            ));
        }

        if (holder.editedLabel != null) {
            holder.editedLabel.setVisibility(msg.isEdited() && !msg.isDeletedForEveryone() ? View.VISIBLE : View.GONE);
        }

        if (holder.starredIcon != null) {
            holder.starredIcon.setVisibility(msg.isStarredByUser(currentUserId) ? View.VISIBLE : View.GONE);
        }

        if (holder.reactions != null) {
            if (!msg.getReactions().isEmpty() && !msg.isDeletedForEveryone()) {
                StringBuilder sb = new StringBuilder();
                for (String emoji : msg.getReactions().values()) {
                    sb.append(emoji);
                }
                holder.reactions.setVisibility(View.VISIBLE);
                holder.reactions.setText(sb.toString());
            } else {
                holder.reactions.setVisibility(View.GONE);
            }
        }

        if (holder.statusIcon != null && holder.outgoing) {
            holder.statusIcon.setVisibility(View.VISIBLE);
            ChatMessageStatus status = msg.computeStatusForSender(
                    currentUserId,
                    features.isDeliveryReceiptsEnabled(),
                    features.isReadReceiptsEnabled()
            );
            switch (status) {
                case SENDING:
                    holder.statusIcon.setImageResource(R.drawable.crowproduction_chat_ic_tick_clock);
                    break;
                case FAILED:
                    holder.statusIcon.setImageResource(R.drawable.crowproduction_chat_ic_tick_failed);
                    break;
                case READ:
                    holder.statusIcon.setImageResource(R.drawable.crowproduction_chat_ic_tick_read);
                    break;
                case DELIVERED:
                    holder.statusIcon.setImageResource(R.drawable.crowproduction_chat_ic_tick_delivered);
                    break;
                case SENT:
                default:
                    holder.statusIcon.setImageResource(R.drawable.crowproduction_chat_ic_tick_sent);
                    break;
            }
        }

        holder.itemView.setOnClickListener(v -> listener.onMessageClick(msg));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onMessageLongClick(msg);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class DateViewHolder extends RecyclerView.ViewHolder {
        final TextView label;

        DateViewHolder(@NonNull View itemView) {
            super(itemView);
            label = itemView.findViewById(R.id.crowproduction_chat_text_date_separator);
        }
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        final boolean outgoing;
        @Nullable final View bubbleContainer;
        @Nullable final TextView senderName;
        @Nullable final TextView forwardedLabel;
        @Nullable final View replyQuote;
        @Nullable final TextView quoteSender;
        @Nullable final TextView quoteBody;
        @Nullable final TextView body;
        @Nullable final TextView reactions;
        @Nullable final ImageView starredIcon;
        @Nullable final TextView editedLabel;
        @Nullable final TextView time;
        @Nullable final ImageView statusIcon;

        MessageViewHolder(@NonNull View itemView, boolean outgoing) {
            super(itemView);
            this.outgoing = outgoing;
            bubbleContainer = itemView.findViewById(R.id.crowproduction_chat_bubble_container);
            senderName = itemView.findViewById(R.id.crowproduction_chat_text_sender_name);
            forwardedLabel = itemView.findViewById(R.id.crowproduction_chat_text_forwarded_label);
            replyQuote = itemView.findViewById(R.id.crowproduction_chat_layout_reply_quote);
            quoteSender = itemView.findViewById(R.id.crowproduction_chat_text_quote_sender);
            quoteBody = itemView.findViewById(R.id.crowproduction_chat_text_quote_body);
            body = itemView.findViewById(R.id.crowproduction_chat_text_message_body);
            reactions = itemView.findViewById(R.id.crowproduction_chat_text_reactions);
            starredIcon = itemView.findViewById(R.id.crowproduction_chat_img_starred);
            editedLabel = itemView.findViewById(R.id.crowproduction_chat_text_edited_label);
            time = itemView.findViewById(R.id.crowproduction_chat_text_message_time);
            statusIcon = itemView.findViewById(R.id.crowproduction_chat_img_message_status);
        }
    }
}
