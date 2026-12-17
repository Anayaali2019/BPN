package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.utils.PriceFormatter;

public class ShopkeeperJobDetailsActivity extends BaseBpnActivity {
    private Order currentOrder;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_job_details);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackJobDetails));

        String orderId = getIntent().getStringExtra("order_id");
        TextView body = findViewById(R.id.textJobDetailsBody);

        if (orderId != null) {
            FirebaseManager.getInstance().getFirestore()
                    .collection("orders")
                    .document(orderId)
                    .get()
                    .addOnSuccessListener(doc -> {
                        if (!doc.exists()) {
                            showToast("Job not found.");
                            finish();
                            return;
                        }
                        currentOrder = doc.toObject(Order.class);
                        if (currentOrder != null) {
                            currentOrder.id = doc.getId();
                            String specs = String.format(
                                    "Order ID: %s\nCustomer: %s\nService: %s\nDocument: %s\nPages: %s (%s)\n"
                                            + "Copies: %d\nPaper: %s · %s · %s\n"
                                            + "Binding: %s · Lamination: %s\n"
                                            + "Fulfillment: %s\nEstimated Total: %s\nInstructions: %s",
                                    currentOrder.id,
                                    currentOrder.customerName != null ? currentOrder.customerName : "Customer",
                                    currentOrder.service,
                                    currentOrder.documentName,
                                    currentOrder.pageCount != null ? String.valueOf(currentOrder.pageCount) : "N/A",
                                    currentOrder.pageSelection != null ? currentOrder.pageSelection : "all",
                                    currentOrder.copies,
                                    currentOrder.paperSize,
                                    currentOrder.colorMode,
                                    currentOrder.sideMode,
                                    currentOrder.binding ? "Yes" : "No",
                                    currentOrder.lamination ? "Yes" : "No",
                                    currentOrder.fulfillmentType,
                                    PriceFormatter.format(currentOrder.currency, currentOrder.estimatedTotal),
                                    currentOrder.instructions != null && !currentOrder.instructions.isEmpty()
                                            ? currentOrder.instructions : "None"
                            );
                            body.setText(specs);
                        }
                    })
                    .addOnFailureListener(e -> showToast("Failed to load job: " + e.getMessage()));
        }

        findViewById(R.id.btnSubmitBidForJob).setOnClickListener(v -> {
            if (currentOrder == null) return;
            Intent intent = new Intent(this, ShopkeeperSubmitQuotationActivity.class);
            intent.putExtra("order_id", currentOrder.id);
            startActivity(intent);
        });

        findViewById(R.id.btnChatCustomerFromJob).setOnClickListener(v -> {
            if (currentOrder == null || currentOrder.customerUid == null) {
                showToast("Customer details unavailable.");
                return;
            }
            Intent chat = new Intent(this, ChatLaunchActivity.class);
            chat.putExtra("target_uid", currentOrder.customerUid);
            chat.putExtra("target_name", currentOrder.customerName);
            startActivity(chat);
        });
    }
}
