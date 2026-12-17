package com.crownprodcutions.bpn.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.CheckBox;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import java.util.HashMap;
import java.util.Map;

public class NotificationSettingsActivity extends BaseBpnActivity {
    private static final String PREFS = "bpn_notification_prefs";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_notification_settings);
        wireBackButton(findViewById(R.id.btnBackNotifSettings));

        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        CheckBox checkOrders = findViewById(R.id.checkOrderAlerts);
        CheckBox checkPayments = findViewById(R.id.checkPaymentAlerts);
        checkOrders.setChecked(prefs.getBoolean("orders_enabled", true));
        checkPayments.setChecked(prefs.getBoolean("payments_enabled", true));

        findViewById(R.id.btnSaveNotifPrefs).setOnClickListener(v -> {
            boolean ordersEnabled = checkOrders.isChecked();
            boolean paymentsEnabled = checkPayments.isChecked();

            prefs.edit()
                    .putBoolean("orders_enabled", ordersEnabled)
                    .putBoolean("payments_enabled", paymentsEnabled)
                    .apply();

            if (ordersEnabled) {
                FirebaseMessaging.getInstance().subscribeToTopic("bpn_orders");
            } else {
                FirebaseMessaging.getInstance().unsubscribeFromTopic("bpn_orders");
            }

            String uid = SessionManager.getInstance().getCurrentUid();
            if (uid != null) {
                Map<String, Object> doc = new HashMap<>();
                doc.put("notifyOrders", ordersEnabled);
                doc.put("notifyPayments", paymentsEnabled);
                FirebaseManager.getInstance().getFirestore()
                        .collection("users")
                        .document(uid)
                        .set(doc, SetOptions.merge());
            }
            showToast("Notification preferences saved.");
            finish();
        });
    }
}
