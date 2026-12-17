package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Quotation;

public class QuotationComparisonActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quotation_comparison);
        wireBackButton(findViewById(R.id.btnBackCompareQuotes));

        TextView body = findViewById(R.id.textComparisonBody);
        String orderId = getIntent().getStringExtra("order_id");
        if (orderId == null) return;

        FirebaseManager.getInstance().getFirestore().collection("quotations")
                .whereEqualTo("orderId", orderId)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        body.setText("No quotations available to compare yet.");
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < snap.size(); i++) {
                        Quotation q = snap.getDocuments().get(i).toObject(Quotation.class);
                        if (q != null) {
                            sb.append(q.shopName)
                              .append("\nPrint Subtotal: PKR ").append(q.printingSubtotal)
                              .append(" · Finishing: PKR ").append(q.finishingCharges)
                              .append(" · Delivery: PKR ").append(q.deliveryCharge)
                              .append("\nTotal: PKR ").append(q.totalAmount).append("\n\n");
                        }
                    }
                    body.setText(sb.toString());
                });
    }
}
