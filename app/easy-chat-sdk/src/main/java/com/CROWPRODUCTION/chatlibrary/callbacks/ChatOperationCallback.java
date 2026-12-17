package com.CROWPRODUCTION.chatlibrary.callbacks;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.models.ChatError;

/**
 * Generic asynchronous operation callback for SDK internal and public operations.
 */
public interface ChatOperationCallback<T> {
    void onSuccess(T result);

    void onError(@NonNull ChatError error);
}
