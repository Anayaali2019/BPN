package com.CROWPRODUCTION.chatlibrary.models;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Represents a structured error returned by CrowProduction Chat SDK callbacks and operations.
 */
public class ChatError {

    public enum Code {
        NOT_INITIALIZED,
        INVALID_USER_ID,
        SELF_CHAT_NOT_ALLOWED,
        USER_NOT_FOUND,
        USER_BLOCKED,
        PERMISSION_DENIED,
        NETWORK_ERROR,
        DATABASE_ERROR,
        FEATURE_DISABLED,
        GROUP_READ_ONLY,
        VALIDATION_ERROR,
        NOTIFICATION_ERROR
    }

    private final Code code;
    private final String message;
    @Nullable
    private final Throwable cause;

    public ChatError(@NonNull Code code, @NonNull String message) {
        this(code, message, null);
    }

    public ChatError(@NonNull Code code, @NonNull String message, @Nullable Throwable cause) {
        this.code = code;
        this.message = message;
        this.cause = cause;
    }

    @NonNull
    public Code getCode() {
        return code;
    }

    @NonNull
    public String getMessage() {
        return message;
    }

    @Nullable
    public Throwable getCause() {
        return cause;
    }

    @NonNull
    @Override
    public String toString() {
        return "ChatError{" +
                "code=" + code +
                ", message='" + message + '\'' +
                '}';
    }
}
