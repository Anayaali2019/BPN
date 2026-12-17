package com.CROWPRODUCTION.chatlibrary.ui.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.ChatThemeConfig;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.internal.AvatarLoader;
import com.CROWPRODUCTION.chatlibrary.internal.DateTimeFormatterUtil;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter rendering conversation summaries with unread count, mute state,
 * verified admin badge, and online presence dot.
 */
public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ViewHolder> {

    public interface OnConversationClickListener {
        void onConversationClick(@NonNull ChatConversation conversation);
        void onConversationLongClick(@NonNull ChatConversation conversation);
    }

    private final List<ChatConversation> items = new ArrayList<>();
    private final String currentUserId;
    private final OnConversationClickListener listener;

    public ConversationAdapter(@NonNull String currentUserId,
                               @NonNull OnConversationClickListener listener) {
        this.currentUserId = currentUserId;
        this.listener = listener;
    }

    public void setConversations(@NonNull List<ChatConversation> conversations) {
        items.clear();
        items.addAll(conversations);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.crowproduction_chat_item_conversation, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatConversation conv = items.get(position);
        ChatThemeConfig theme = ThemeManager.getTheme();

        holder.title.setText(conv.getTitle().isEmpty() ? conv.getConversationId() : conv.getTitle());
        holder.title.setTextColor(ThemeManager.resolveColor(
                holder.itemView.getContext(),
                theme.getConversationTitleColor(),
                R.color.crowproduction_chat_color_text_primary
        ));
        ThemeManager.applyFont(holder.itemView.getContext(), holder.title);

        String preview = conv.getLastMessageText();
        holder.lastMessage.setText(preview != null && !preview.isEmpty() ? preview : "Tap to start chatting");
        holder.lastMessage.setTextColor(ThemeManager.resolveColor(
                holder.itemView.getContext(),
                theme.getConversationSubtitleColor(),
                R.color.crowproduction_chat_color_text_secondary
        ));

        holder.time.setText(DateTimeFormatterUtil.formatConversationListTime(conv.getLastMessageTimestamp()));

        if (ChatConversation.TYPE_GROUP.equals(conv.getType())) {
            AvatarLoader.loadGroupAvatar(holder.itemView.getContext(), conv.getAvatarUrl(), holder.avatar);
        } else {
            AvatarLoader.loadUserAvatar(holder.itemView.getContext(), conv.getAvatarUrl(), holder.avatar);
        }

        holder.verifiedBadge.setVisibility(conv.isAdminVerified() ? View.VISIBLE : View.GONE);
        holder.onlineDot.setVisibility(
                ChatConversation.TYPE_PRIVATE.equals(conv.getType()) && conv.isOtherUserOnline()
                        ? View.VISIBLE : View.GONE);
        holder.mutedIcon.setVisibility(conv.isMutedBy(currentUserId) ? View.VISIBLE : View.GONE);

        int unread = conv.getUnreadCountForUser(currentUserId);
        if (unread > 0) {
            holder.unreadBadge.setVisibility(View.VISIBLE);
            holder.unreadBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
        } else {
            holder.unreadBadge.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> listener.onConversationClick(conv));
        holder.itemView.setOnLongClickListener(v -> {
            listener.onConversationLongClick(conv);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView avatar;
        final View onlineDot;
        final TextView title;
        final ImageView verifiedBadge;
        final TextView time;
        final TextView lastMessage;
        final ImageView mutedIcon;
        final TextView unreadBadge;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            avatar = itemView.findViewById(R.id.crowproduction_chat_img_conv_avatar);
            onlineDot = itemView.findViewById(R.id.crowproduction_chat_view_online_dot);
            title = itemView.findViewById(R.id.crowproduction_chat_text_conv_title);
            verifiedBadge = itemView.findViewById(R.id.crowproduction_chat_img_conv_verified);
            time = itemView.findViewById(R.id.crowproduction_chat_text_conv_time);
            lastMessage = itemView.findViewById(R.id.crowproduction_chat_text_conv_last_message);
            mutedIcon = itemView.findViewById(R.id.crowproduction_chat_img_conv_muted);
            unreadBadge = itemView.findViewById(R.id.crowproduction_chat_text_unread_badge);
        }
    }
}
