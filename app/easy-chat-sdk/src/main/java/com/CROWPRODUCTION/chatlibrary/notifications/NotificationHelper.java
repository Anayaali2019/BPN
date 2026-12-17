package com.CROWPRODUCTION.chatlibrary.notifications;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.NotificationConfig;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.ui.AdminChatActivity;
import com.CROWPRODUCTION.chatlibrary.ui.GroupChatActivity;
import com.CROWPRODUCTION.chatlibrary.ui.PrivateChatActivity;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages notification channels, Android 13+ notification permissions,
 * deep-linking intents, and safe notification rendering.
 */
public final class NotificationHelper {

    public static final String EXTRA_CONVERSATION_ID = "crowproduction_chat_extra_conversation_id";
    public static final String EXTRA_CONVERSATION_TYPE = "crowproduction_chat_extra_conversation_type";
    public static final String EXTRA_FROM_NOTIFICATION = "crowproduction_chat_extra_from_notification";

    private NotificationHelper() {
    }

    public static void ensureNotificationChannel(@NonNull Context context, @NonNull NotificationConfig config) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    config.getChannelId(),
                    config.getChannelName(),
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription(config.getChannelDescription());
            NotificationManager manager = context.getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    public static boolean hasNotificationPermission(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public static void requestNotificationPermissionIfNeeded(@NonNull Activity activity, int requestCode) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission(activity)) {
            ActivityCompat.requestPermissions(activity,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    requestCode);
        }
    }

    public static boolean isCrowChatPayload(@Nullable Map<String, String> data) {
        return data != null && "crowproduction_chat".equals(data.get("sdk"));
    }

    public static void handleRemoteMessage(@NonNull Context context,
                                           @Nullable Map<String, String> data,
                                           @Nullable String fallbackTitle,
                                           @Nullable String fallbackBody) {
        if (data == null || !isCrowChatPayload(data)) {
            return;
        }
        if (ChatSDK.isInitialized() && !ChatSDK.getConfig().getFeatureConfig().isPushNotificationsEnabled()) {
            return;
        }

        String conversationId = data.get("conversationId");
        String conversationType = data.get("conversationType");
        String senderId = data.get("senderId");
        String title = data.get("title") != null ? data.get("title") : fallbackTitle;
        String body = data.get("body") != null ? data.get("body") : fallbackBody;

        if (conversationId == null || conversationId.trim().isEmpty()) {
            return;
        }
        if (ChatSDK.isInitialized() && ChatSDK.getCurrentUserId().equals(senderId)) {
            return; // Never notify the sender of their own message
        }
        if (ChatSDK.isInitialized() && conversationId.equals(ChatSDK.getActiveConversationId())) {
            return; // Suppress notification while user is actively viewing this conversation
        }

        NotificationConfig config = ChatSDK.isInitialized()
                ? ChatSDK.getConfig().getNotificationConfig()
                : NotificationConfig.defaults();

        if (!config.isAutoShowNotification() || !hasNotificationPermission(context)) {
            return;
        }

        ensureNotificationChannel(context, config);

        Intent intent = buildDeepLinkIntent(context, conversationId,
                conversationType != null ? conversationType : ChatConversation.TYPE_PRIVATE);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                conversationId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        int iconRes = config.getSmallIconResId() != 0
                ? config.getSmallIconResId()
                : R.drawable.crowproduction_chat_ic_notification;

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, config.getChannelId())
                .setSmallIcon(iconRes)
                .setContentTitle(title != null ? title : context.getString(R.string.crowproduction_chat_string_new_message))
                .setContentText(body != null ? body : "")
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat.from(context).notify(conversationId.hashCode(), builder.build());
    }

    @NonNull
    public static Intent buildDeepLinkIntent(@NonNull Context context,
                                             @NonNull String conversationId,
                                             @NonNull String conversationType) {
        Class<?> targetClass = PrivateChatActivity.class;
        if (ChatConversation.TYPE_GROUP.equals(conversationType)) {
            targetClass = GroupChatActivity.class;
        } else if (ChatConversation.TYPE_ADMIN.equals(conversationType)) {
            targetClass = AdminChatActivity.class;
        }
        Intent intent = new Intent(context, targetClass);
        intent.putExtra(EXTRA_CONVERSATION_ID, conversationId);
        intent.putExtra(EXTRA_CONVERSATION_TYPE, conversationType);
        intent.putExtra(EXTRA_FROM_NOTIFICATION, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return intent;
    }

    public static void dispatchIntentIfFromNotification(@Nullable Intent intent) {
        if (intent == null || !intent.getBooleanExtra(EXTRA_FROM_NOTIFICATION, false)) {
            return;
        }
        String conversationId = intent.getStringExtra(EXTRA_CONVERSATION_ID);
        String conversationType = intent.getStringExtra(EXTRA_CONVERSATION_TYPE);
        if (conversationId != null && ChatSDK.isInitialized()) {
            Map<String, String> payload = new HashMap<>();
            payload.put("conversationId", conversationId);
            if (conversationType != null) {
                payload.put("conversationType", conversationType);
            }
            ChatSDK.notifyNotificationClicked(
                    conversationId,
                    conversationType != null ? conversationType : ChatConversation.TYPE_PRIVATE,
                    payload
            );
        }
    }
}
