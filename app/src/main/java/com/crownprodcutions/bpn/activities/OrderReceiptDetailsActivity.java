package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Order;

public class OrderReceiptDetailsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_receipt_details);
        wireBackButton(findViewById(R.id.btnBackReceiptDetails));

        String orderId = getIntent().getStringExtra("order_id");
        TextView body = findViewById(R.id.textReceiptDetailsBody);
        if (orderId == null) return;

        FirebaseManager.getInstance().getFirestore().collection("orders").document(orderId).get()
                .addOnSuccessListener(doc -> {
                    Order o = doc.toObject(Order.class);
                    if (o != null) {
                        double total = o.finalTotal != null ? o.finalTotal : o.estimatedTotal;
                        body.setText(String.format(
                                "Order ID: %s\nDocument: %s\nPages: %s\nCopies: %d\nPaper: %s (%s, %s)\nFulfillment: %s\nPayment Status: %s\nTotal: %s %.2f",
                                doc.getId(), o.documentName, o.pageCount, o.copies, o.paperSize,
                                o.colorMode, o.sideMode, o.fulfillmentType, o.paymentStatus,
                                o.currency != null ? o.currency : "PKR", total));
                    }
                });
    }
}
