package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.NotificationAdapter;
import com.crownprodcutions.bpn.managers.NotificationManager;
import com.crownprodcutions.bpn.models.NotificationItem;
import java.util.ArrayList;
import java.util.List;

public class NotificationsListActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notifications_list);
        wireBackButton(findViewById(R.id.btnBackNotifList));

        TextView emptyView = findViewById(R.id.textEmptyNotifications);
        RecyclerView recycler = findViewById(R.id.recyclerNotifications);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        List<NotificationItem> list = new ArrayList<>();
        NotificationAdapter adapter = new NotificationAdapter(list);
        recycler.setAdapter(adapter);

        NotificationManager.getInstance().fetchNotificationHistory(new NotificationManager.NotificationsCallback() {
            @Override
            public void onLoaded(List<NotificationItem> items) {
                runOnUiThread(() -> {
                    list.clear();
                    list.addAll(items);
                    adapter.notifyDataSetChanged();
                    setEmptyState(emptyView, list.isEmpty(), null);
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setEmptyState(emptyView, true, "Unable to fetch notifications.");
                    showToast(message);
                });
            }
        });
    }
}
