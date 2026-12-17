package com.CROWPRODUCTION.chatlibrary.notifications;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.ChatSDKConfig;
import com.CROWPRODUCTION.chatlibrary.NotificationConfig;
import com.CROWPRODUCTION.chatlibrary.internal.CallbackDispatcher;
import com.CROWPRODUCTION.chatlibrary.internal.ConversationIdHelper;
import com.CROWPRODUCTION.chatlibrary.internal.DatabasePaths;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.google.firebase.database.ServerValue;

import org.json.JSONObject;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Registers FCM tokens both in Firebase RTDB (under user-owned path) and with the
 * host developer's custom notification backend endpoint with custom auth headers.
 */
public class TokenRegistrationClient {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ChatSDKConfig config;
    private final DatabasePaths paths;
    private final CallbackDispatcher dispatcher;

    public TokenRegistrationClient(@NonNull ChatSDKConfig config,
                                   @NonNull DatabasePaths paths,
                                   @NonNull CallbackDispatcher dispatcher) {
        this.config = config;
        this.paths = paths;
        this.dispatcher = dispatcher;
    }

    public void registerToken(@NonNull String fcmToken) {
        String cleanToken = fcmToken.trim();
        if (cleanToken.isEmpty()) {
            return;
        }
        dispatcher.dispatchFcmTokenReceived(cleanToken);

        // Store token under user-owned path in RTDB so backend workers can fan out safely
        String tokenHash = ConversationIdHelper.hashToken(cleanToken);
        Map<String, Object> tokenRecord = new HashMap<>();
        tokenRecord.put("token", cleanToken);
        tokenRecord.put("platform", "android");
        tokenRecord.put("updatedAt", ServerValue.TIMESTAMP);

        paths.fcmTokens(config.getCurrentUserId())
                .child(tokenHash)
                .setValue(tokenRecord);

        NotificationConfig notifConfig = config.getNotificationConfig();
        String endpoint = notifConfig.getRegistrationEndpointUrl();
        if (endpoint == null || endpoint.trim().isEmpty()) {
            return;
        }

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(endpoint.trim());
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                for (Map.Entry<String, String> header : notifConfig.getAuthHeaders().entrySet()) {
                    conn.setRequestProperty(header.getKey(), header.getValue());
                }

                JSONObject payload = new JSONObject();
                payload.put("userId", config.getCurrentUserId());
                payload.put("fcmToken", cleanToken);
                payload.put("platform", "android");

                byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body);
                }

                int code = conn.getResponseCode();
                if (code < 200 || code >= 300) {
                    dispatcher.dispatchNotificationRegistrationFailed(
                            new ChatError(ChatError.Code.NOTIFICATION_ERROR,
                                    "Notification backend returned HTTP " + code));
                }
            } catch (Exception e) {
                dispatcher.dispatchNotificationRegistrationFailed(
                        new ChatError(ChatError.Code.NOTIFICATION_ERROR,
                                "Failed to register FCM token: " + e.getMessage(), e));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    public void notifyMessageDispatch(@NonNull String conversationId,
                                      @NonNull String conversationType,
                                      @NonNull String messageId,
                                      @NonNull String senderName,
                                      @NonNull String messageText) {
        NotificationConfig notifConfig = config.getNotificationConfig();
        String endpoint = notifConfig.getMessageNotifyEndpointUrl();
        if (endpoint == null || endpoint.trim().isEmpty()
                || !config.getFeatureConfig().isPushNotificationsEnabled()) {
            return;
        }

        executor.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(endpoint.trim());
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                for (Map.Entry<String, String> header : notifConfig.getAuthHeaders().entrySet()) {
                    conn.setRequestProperty(header.getKey(), header.getValue());
                }

                JSONObject payload = new JSONObject();
                payload.put("conversationId", conversationId);
                payload.put("conversationType", conversationType);
                payload.put("messageId", messageId);
                payload.put("senderId", config.getCurrentUserId());
                payload.put("senderName", senderName);
                payload.put("text", messageText);

                byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body);
                }
                conn.getResponseCode();
            } catch (Exception ignored) {
                // Message delivery is persisted in RTDB; notification fan-out errors are non-fatal
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }
}
