package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;

public class PaymentVerificationStatusActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_verification_status);
        wireBackButton(findViewById(R.id.btnBackPayStatus));

        String orderId = getIntent().getStringExtra("order_id");
        String status = getIntent().getStringExtra("payment_status");
        TextView card = findViewById(R.id.textPaymentStatusCard);
        card.setText("Order: " + orderId + "\nPayment Status: " + (status != null ? status : "pending_verification")
                + "\n\nAn administrator will verify your bank transfer against the accepted quotation before shop printing begins.");

        findViewById(R.id.btnGoToOrderTracking).setOnClickListener(v -> {
            Intent next = new Intent(this, OrderTrackingActivity.class);
            next.putExtra("order_id", orderId);
            startActivity(next);
            finish();
        });
    }
}
