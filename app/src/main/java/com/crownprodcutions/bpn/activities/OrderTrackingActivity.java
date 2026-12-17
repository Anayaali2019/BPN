package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Order;
import com.google.firebase.firestore.ListenerRegistration;

public class OrderTrackingActivity extends BaseBpnActivity {
    private Order currentOrder;
    private ListenerRegistration listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_tracking);
        wireBackButton(findViewById(R.id.btnBackTracking));

        String orderId = getIntent().getStringExtra("order_id");
        TextView title = findViewById(R.id.textTrackOrderTitle);
        TextView timeline = findViewById(R.id.textTrackOrderTimeline);

        if (orderId != null) {
            listener = FirebaseManager.getInstance().getFirestore().collection("orders").document(orderId)
                    .addSnapshotListener((doc, e) -> {
                        if (doc == null || !doc.exists()) return;
                        currentOrder = doc.toObject(Order.class);
                        if (currentOrder != null) {
                            currentOrder.id = doc.getId();
                            title.setText("Order " + currentOrder.id);
                            timeline.setText(String.format(
                                    "Status: %s\nPayment: %s\nShop: %s\nFile: %s\nCopies: %d · %s",
                                    currentOrder.status,
                                    currentOrder.paymentStatus,
                                    currentOrder.shopName != null ? currentOrder.shopName : "Awaiting quotation selection",
                                    currentOrder.documentName,
                                    currentOrder.copies,
                                    currentOrder.paperSize
                            ));
                        }
                    });
        }

        findViewById(R.id.btnTrackOpenQuotations).setOnClickListener(v -> {
            Intent intent = new Intent(this, QuotationBiddingListActivity.class);
            intent.putExtra("order_id", orderId);
            startActivity(intent);
        });

        findViewById(R.id.btnTrackPayOrder).setOnClickListener(v -> {
            Intent intent = new Intent(this, PaymentInstructionsActivity.class);
            intent.putExtra("order_id", orderId);
            intent.putExtra("amount", currentOrder != null && currentOrder.finalTotal != null ? currentOrder.finalTotal : 0.0);
            startActivity(intent);
        });

        findViewById(R.id.btnTrackChatShop).setOnClickListener(v -> {
            if (currentOrder == null || currentOrder.shopId == null) {
                showToast("Select a shop quotation before opening chat.");
                return;
            }
            FirebaseManager.getInstance().getFirestore().collection("shops").document(currentOrder.shopId).get()
                    .addOnSuccessListener(shopDoc -> {
                        String ownerUid = shopDoc.getString("ownerUid");
                        Intent chat = new Intent(this, ChatLaunchActivity.class);
                        chat.putExtra("target_uid", ownerUid);
                        chat.putExtra("target_name", currentOrder.shopName);
                        startActivity(chat);
                    });
        });

        findViewById(R.id.btnTrackReceiptDetails).setOnClickListener(v -> {
            Intent intent = new Intent(this, OrderReceiptDetailsActivity.class);
            intent.putExtra("order_id", orderId);
            startActivity(intent);
        });

        findViewById(R.id.btnTrackReviewOrder).setOnClickListener(v -> {
            if (currentOrder == null || !"completed".equalsIgnoreCase(currentOrder.status)) {
                showToast("Reviews are enabled once the order is completed.");
                return;
            }
            Intent intent = new Intent(this, SubmitReviewActivity.class);
            intent.putExtra("order_id", orderId);
            startActivity(intent);
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }
}
