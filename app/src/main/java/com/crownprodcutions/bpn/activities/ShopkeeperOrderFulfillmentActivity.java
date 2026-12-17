package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.repositories.OrderRepository;
import com.crownprodcutions.bpn.utils.PriceFormatter;
import com.google.firebase.firestore.ListenerRegistration;

public class ShopkeeperOrderFulfillmentActivity extends BaseBpnActivity {
    private Order currentOrder;
    private ListenerRegistration listener;
    private TextView summaryView;
    private Button btnProcessing;
    private Button btnReady;
    private Button btnCompleted;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_order_fulfillment);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackFulfillment));

        String orderId = getIntent().getStringExtra("order_id");
        summaryView = findViewById(R.id.textFulfillmentSummary);
        btnProcessing = findViewById(R.id.btnMarkProcessing);
        btnReady = findViewById(R.id.btnMarkReady);
        btnCompleted = findViewById(R.id.btnMarkCompleted);

        if (orderId != null) {
            listener = FirebaseManager.getInstance().getFirestore()
                    .collection("orders")
                    .document(orderId)
                    .addSnapshotListener((doc, e) -> {
                        if (doc == null || !doc.exists()) return;
                        currentOrder = doc.toObject(Order.class);
                        if (currentOrder != null) {
                            currentOrder.id = doc.getId();
                            renderOrderState();
                        }
                    });
        }

        btnProcessing.setOnClickListener(v -> triggerTransition("processing"));
        btnReady.setOnClickListener(v -> {
            if (currentOrder == null) return;
            String readyStatus = "delivery".equalsIgnoreCase(currentOrder.fulfillmentType)
                    ? "out_for_delivery"
                    : "ready_for_pickup";
            triggerTransition(readyStatus);
        });
        btnCompleted.setOnClickListener(v -> triggerTransition("completed"));
    }

    private void renderOrderState() {
        double total = currentOrder.finalTotal != null ? currentOrder.finalTotal : currentOrder.estimatedTotal;
        boolean paymentLocked = currentOrder.prepaymentRequired
                && !"approved".equalsIgnoreCase(currentOrder.paymentStatus);

        String lockBanner = paymentLocked
                ? "PAYMENT LOCKED: Admin must verify and approve customer payment before printing starts."
                : "Payment cleared. Ready for shop fulfillment.";

        summaryView.setText(String.format(
                "Order: %s\nCustomer: %s\nDocument: %s (%d copies)\n"
                        + "Amount: %s\nOrder Status: %s\nPayment Status: %s\n\n%s",
                currentOrder.id,
                currentOrder.customerName != null ? currentOrder.customerName : "Customer",
                currentOrder.documentName,
                currentOrder.copies,
                PriceFormatter.format(currentOrder.currency, total),
                currentOrder.status,
                currentOrder.paymentStatus,
                lockBanner
        ));

        btnProcessing.setEnabled(!paymentLocked && (
                "payment_approved".equalsIgnoreCase(currentOrder.status)
                        || "accepted_by_shop".equalsIgnoreCase(currentOrder.status)
        ));
        btnReady.setEnabled(!paymentLocked && "processing".equalsIgnoreCase(currentOrder.status));
        btnCompleted.setEnabled(!paymentLocked && (
                "ready_for_pickup".equalsIgnoreCase(currentOrder.status)
                        || "out_for_delivery".equalsIgnoreCase(currentOrder.status)
        ));
    }

    private void triggerTransition(String nextStatus) {
        if (currentOrder == null) return;
        OrderRepository.getInstance().transitionOrderStatus(
                currentOrder.id,
                nextStatus,
                new OrderRepository.OrderCallback() {
                    @Override
                    public void onSuccess(Order order) {
                        runOnUiThread(() -> {
                            currentOrder = order;
                            renderOrderState();
                            showToast("Order updated to " + nextStatus.replace('_', ' '));
                        });
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> showToast(message));
                    }
                }
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }
}
