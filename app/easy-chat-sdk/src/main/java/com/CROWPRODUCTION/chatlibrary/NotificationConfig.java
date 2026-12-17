package com.CROWPRODUCTION.chatlibrary;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Configures FCM token registration endpoints, custom auth headers, and Android notification channels.
 */
public class NotificationConfig {

    @Nullable
    private final String registrationEndpointUrl;
    @Nullable
    private final String messageNotifyEndpointUrl;
    private final Map<String, String> authHeaders;
    private final String channelId;
    private final String channelName;
    private final String channelDescription;
    @DrawableRes
    private final int smallIconResId;
    private final boolean autoShowNotification;

    private NotificationConfig(Builder builder) {
        this.registrationEndpointUrl = builder.registrationEndpointUrl;
        this.messageNotifyEndpointUrl = builder.messageNotifyEndpointUrl;
        this.authHeaders = Collections.unmodifiableMap(new HashMap<>(builder.authHeaders));
        this.channelId = builder.channelId;
        this.channelName = builder.channelName;
        this.channelDescription = builder.channelDescription;
        this.smallIconResId = builder.smallIconResId;
        this.autoShowNotification = builder.autoShowNotification;
    }

    @NonNull
    public static NotificationConfig defaults() {
        return new Builder().build();
    }

    @Nullable
    public String getRegistrationEndpointUrl() {
        return registrationEndpointUrl;
    }

    @Nullable
    public String getMessageNotifyEndpointUrl() {
        return messageNotifyEndpointUrl;
    }

    @NonNull
    public Map<String, String> getAuthHeaders() {
        return authHeaders;
    }

    @NonNull
    public String getChannelId() {
        return channelId;
    }

    @NonNull
    public String getChannelName() {
        return channelName;
    }

    @NonNull
    public String getChannelDescription() {
        return channelDescription;
    }

    public int getSmallIconResId() {
        return smallIconResId;
    }

    public boolean isAutoShowNotification() {
        return autoShowNotification;
    }

    public static class Builder {
        @Nullable
        private String registrationEndpointUrl;
        @Nullable
        private String messageNotifyEndpointUrl;
        private final Map<String, String> authHeaders = new HashMap<>();
        private String channelId = "crowproduction_chat_messages";
        private String channelName = "Chat Messages";
        private String channelDescription = "Incoming private, group, and support messages";
        private int smallIconResId = 0;
        private boolean autoShowNotification = true;

        public Builder setRegistrationEndpointUrl(@Nullable String url) {
            this.registrationEndpointUrl = url;
            return this;
        }

        public Builder setMessageNotifyEndpointUrl(@Nullable String url) {
            this.messageNotifyEndpointUrl = url;
            return this;
        }

        public Builder addAuthHeader(@NonNull String key, @NonNull String value) {
            this.authHeaders.put(key, value);
            return this;
        }

        public Builder setAuthHeaders(@NonNull Map<String, String> headers) {
            this.authHeaders.clear();
            this.authHeaders.putAll(headers);
            return this;
        }

        public Builder setChannelId(@NonNull String channelId) {
            this.channelId = channelId;
            return this;
        }

        public Builder setChannelName(@NonNull String channelName) {
            this.channelName = channelName;
            return this;
        }

        public Builder setChannelDescription(@NonNull String channelDescription) {
            this.channelDescription = channelDescription;
            return this;
        }

        public Builder setSmallIconResId(@DrawableRes int smallIconResId) {
            this.smallIconResId = smallIconResId;
            return this;
        }

        public Builder setAutoShowNotification(boolean autoShowNotification) {
            this.autoShowNotification = autoShowNotification;
            return this;
        }

        public NotificationConfig build() {
            return new NotificationConfig(this);
        }
    }
}
