package com.CROWPRODUCTION.chatlibrary.callbacks;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.models.ChatError;

/**
 * Callback invoked when opening a private, group, or admin conversation via ChatSDK.
 */
public interface ChatOpenCallback {
    void onSuccess(@NonNull String conversationId);

    void onError(@NonNull ChatError error);
}
