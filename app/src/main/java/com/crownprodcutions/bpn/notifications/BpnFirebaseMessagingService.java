package com.crownprodcutions.bpn.notifications;

import androidx.annotation.NonNull;
import com.crownprodcutions.bpn.managers.NotificationManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.repositories.UserRepository;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class BpnFirebaseMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid != null && !uid.isEmpty()) {
            UserRepository.getInstance().updateLastLoginAndFcm(uid, token);
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        String title = "BPN Print Update";
        String body = "You have a new update.";
        if (remoteMessage.getNotification() != null) {
            if (remoteMessage.getNotification().getTitle() != null) {
                title = remoteMessage.getNotification().getTitle();
            }
            if (remoteMessage.getNotification().getBody() != null) {
                body = remoteMessage.getNotification().getBody();
            }
        }
        NotificationManager.getInstance().showLocalNotification(this, title, body);
    }
}
