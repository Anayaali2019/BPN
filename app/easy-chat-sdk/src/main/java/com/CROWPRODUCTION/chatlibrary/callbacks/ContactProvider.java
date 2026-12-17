package com.CROWPRODUCTION.chatlibrary.callbacks;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;

import java.util.List;

/**
 * Optional host-provided contact provider allowing applications to supply
 * custom contacts without exposing or uploading the user's device address book.
 */
public interface ContactProvider {

    interface ContactCallback {
        void onContactsLoaded(@NonNull List<ChatUser> users);

        void onError(@NonNull ChatError error);
    }

    void fetchContacts(@Nullable String query, @NonNull ContactCallback callback);
}
