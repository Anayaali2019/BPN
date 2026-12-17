package com.CROWPRODUCTION.chatlibrary.notifications;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * Optional FirebaseMessagingService adapter provided by CrowProduction Chat SDK.
 *
 * Host applications that already define their own FirebaseMessagingService should NOT
 * register this service; instead, forward incoming messages and refreshed tokens to:
 *   ChatSDK.handleRemoteMessage(this, remoteMessage.getData(), title, body);
 *   ChatSDK.registerFcmToken(token);
 */
public class CrowChatMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        if (ChatSDK.isInitialized()) {
            ChatSDK.registerFcmToken(token);
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        String title = remoteMessage.getNotification() != null ? remoteMessage.getNotification().getTitle() : null;
        String body = remoteMessage.getNotification() != null ? remoteMessage.getNotification().getBody() : null;
        ChatSDK.handleRemoteMessage(this, remoteMessage.getData(), title, body);
    }
}
