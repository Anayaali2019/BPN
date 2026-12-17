package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.Payment;

public class PaymentHistoryActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_history);
        wireBackButton(findViewById(R.id.btnBackPayHistory));

        TextView body = findViewById(R.id.textPaymentHistoryBody);
        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid == null) return;

        FirebaseManager.getInstance().getFirestore().collection("payments")
                .whereEqualTo("customerUid", uid)
                .limit(25)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        body.setText("No payment records submitted yet.");
                        return;
                    }
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < snap.size(); i++) {
                        Payment p = snap.getDocuments().get(i).toObject(Payment.class);
                        if (p != null) {
                            sb.append("Order ").append(p.orderId)
                              .append(" · PKR ").append(p.submittedAmount)
                              .append(" · ").append(p.status).append("\nRef: ")
                              .append(p.bankReference).append("\n\n");
                        }
                    }
                    body.setText(sb.toString());
                });
    }
}
