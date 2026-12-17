package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.repositories.OrderRepository;

public class QuotationDetailsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quotation_details);
        wireBackButton(findViewById(R.id.btnBackQuoteDetail));

        String quotationId = getIntent().getStringExtra("quotation_id");
        String orderId = getIntent().getStringExtra("order_id");
        String shopName = getIntent().getStringExtra("shop_name");
        double total = getIntent().getDoubleExtra("total_amount", 0.0);
        String notes = getIntent().getStringExtra("notes");

        TextView body = findViewById(R.id.textQuoteDetailBody);
        ProgressBar progress = findViewById(R.id.progressAcceptQuote);
        body.setText(String.format("Shop: %s\nQuotation ID: %s\nTotal Payable: PKR %.2f\nNotes: %s",
                shopName, quotationId, total, notes != null ? notes : "Standard"));

        findViewById(R.id.btnAcceptQuotation).setOnClickListener(v -> {
            if (quotationId == null) return;
            setLoadingState(progress, true);
            OrderRepository.getInstance().acceptQuotation(quotationId, new OrderRepository.OrderCallback() {
                @Override
                public void onSuccess(Order order) {
                    runOnUiThread(() -> {
                        setLoadingState(progress, false);
                        Intent next = new Intent(QuotationDetailsActivity.this, PaymentInstructionsActivity.class);
                        next.putExtra("order_id", order.id);
                        next.putExtra("amount", total);
                        startActivity(next);
                        finish();
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        setLoadingState(progress, false);
                        showToast(message);
                    });
                }
            });
        });
    }
}
