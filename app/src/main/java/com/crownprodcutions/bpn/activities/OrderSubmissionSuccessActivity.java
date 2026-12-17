package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;

public class OrderSubmissionSuccessActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_submission_success);

        String orderId = getIntent().getStringExtra("order_id");
        TextView info = findViewById(R.id.textOrderSuccessInfo);
        info.setText("Order " + orderId + " is now open for shop quotations. Bidding countdown is 5 minutes (server timestamp).");

        findViewById(R.id.btnViewQuotationsNow).setOnClickListener(v -> {
            Intent intent = new Intent(this, QuotationBiddingListActivity.class);
            intent.putExtra("order_id", orderId);
            startActivity(intent);
            finish();
        });

        findViewById(R.id.btnBackHomeSuccess).setOnClickListener(v -> {
            startActivity(new Intent(this, CustomerDashboardActivity.class));
            finishAffinity();
        });
    }
}
