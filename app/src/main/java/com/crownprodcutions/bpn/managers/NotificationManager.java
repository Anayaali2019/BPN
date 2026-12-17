package com.crownprodcutions.bpn.managers;

import android.app.NotificationChannel;
import android.content.Context;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.NotificationItem;
import com.crownprodcutions.bpn.utils.ApiClient;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

public class NotificationManager {
    public static final String CHANNEL_ORDERS = "bpn_orders_channel";
    private static volatile NotificationManager instance;

    public interface NotificationsCallback {
        void onLoaded(List<NotificationItem> items);
        void onError(String message);
    }

    private NotificationManager() {}

    public static NotificationManager getInstance() {
        if (instance == null) {
            synchronized (NotificationManager.class) {
                if (instance == null) {
                    instance = new NotificationManager();
                }
            }
        }
        return instance;
    }

    public void createNotificationChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ORDERS,
                    "BPN Orders & Payments",
                    android.app.NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Order status updates, quotations, and payment verifications");
            android.app.NotificationManager sysManager =
                    context.getSystemService(android.app.NotificationManager.class);
            if (sysManager != null) {
                sysManager.createNotificationChannel(channel);
            }
        }
    }

    public void showLocalNotification(Context context, String title, String body) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ORDERS)
                .setSmallIcon(R.drawable.bg_button_gold)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        android.app.NotificationManager sysManager =
                (android.app.NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (sysManager != null) {
            sysManager.notify((int) (System.currentTimeMillis() % Integer.MAX_VALUE), builder.build());
        }
    }

    public void fetchNotificationHistory(NotificationsCallback callback) {
        ApiClient.get("/api/notifications", true, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String body) {
                JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
                JsonArray arr = obj.getAsJsonArray("notifications");
                List<NotificationItem> items = new ArrayList<>();
                for (JsonElement el : arr) {
                    items.add(ApiClient.getGson().fromJson(el, NotificationItem.class));
                }
                callback.onLoaded(items);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }
}
