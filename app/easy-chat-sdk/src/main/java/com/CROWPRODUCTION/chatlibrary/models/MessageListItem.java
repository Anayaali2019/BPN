package com.CROWPRODUCTION.chatlibrary.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * RecyclerView wrapper representing either a date separator header or a ChatMessage item.
 */
public class MessageListItem {

    public static final int VIEW_TYPE_DATE_HEADER = 0;
    public static final int VIEW_TYPE_OUTGOING = 1;
    public static final int VIEW_TYPE_INCOMING = 2;

    private final int itemType;
    @Nullable
    private final String dateLabel;
    @Nullable
    private final ChatMessage message;

    private MessageListItem(int itemType, @Nullable String dateLabel, @Nullable ChatMessage message) {
        this.itemType = itemType;
        this.dateLabel = dateLabel;
        this.message = message;
    }

    @NonNull
    public static MessageListItem dateHeader(@NonNull String dateLabel) {
        return new MessageListItem(VIEW_TYPE_DATE_HEADER, dateLabel, null);
    }

    @NonNull
    public static MessageListItem message(@NonNull ChatMessage message, @NonNull String currentUserId) {
        int type = currentUserId.equals(message.getSenderId())
                ? VIEW_TYPE_OUTGOING
                : VIEW_TYPE_INCOMING;
        return new MessageListItem(type, null, message);
    }

    public int getItemType() {
        return itemType;
    }

    @Nullable
    public String getDateLabel() {
        return dateLabel;
    }

    @Nullable
    public ChatMessage getMessage() {
        return message;
    }
}
