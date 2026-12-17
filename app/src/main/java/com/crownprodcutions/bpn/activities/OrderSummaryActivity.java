package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.PricingManager;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.models.OrderDraft;
import com.crownprodcutions.bpn.repositories.OrderRepository;
import com.crownprodcutions.bpn.utils.PriceFormatter;

public class OrderSummaryActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_summary);
        wireBackButton(findViewById(R.id.btnBackSummary));

        OrderDraft draft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (draft == null) {
            finish();
            return;
        }

        TextView summary = findViewById(R.id.textOrderSummaryDetails);
        TextView estimateText = findViewById(R.id.textEstimatedPrice);
        ProgressBar progress = findViewById(R.id.progressSubmitOrder);
        Button btnSubmit = findViewById(R.id.btnSubmitFinalOrder);

        summary.setText(String.format(
                "Service: %s\nShop: %s\nFile: %s (%d pages)\nPaper: %s · %s · %s\nCopies: %d · Pages: %s\nBinding: %s · Lamination: %s\nFulfillment: %s",
                draft.service,
                draft.shopName != null ? draft.shopName : "Any nearby shop",
                draft.documentName,
                draft.pageCount != null ? draft.pageCount : 0,
                draft.paperSize,
                draft.colorMode,
                draft.sideMode,
                draft.copies,
                draft.pageSelection,
                draft.binding ? "Yes" : "No",
                draft.lamination ? "Yes" : "No",
                draft.fulfillmentType
        ));

        PricingManager.getInstance().requestServerEstimate(draft, new PricingManager.EstimateCallback() {
            @Override
            public void onCalculated(double totalAmount, String pricingKey, String currency) {
                runOnUiThread(() -> {
                    draft.estimatedTotal = totalAmount;
                    estimateText.setText("Server Estimate (" + pricingKey + "): " + PriceFormatter.format(currency, totalAmount));
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> estimateText.setText("Estimate unavailable: " + message));
            }
        });

        btnSubmit.setOnClickListener(v -> {
            setLoadingState(progress, true);
            btnSubmit.setEnabled(false);
            OrderRepository.getInstance().createOrder(draft, new OrderRepository.OrderCallback() {
                @Override
                public void onSuccess(Order order) {
                    runOnUiThread(() -> {
                        setLoadingState(progress, false);
                        Intent next = new Intent(OrderSummaryActivity.this, OrderSubmissionSuccessActivity.class);
                        next.putExtra("order_id", order.id);
                        startActivity(next);
                        finish();
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        setLoadingState(progress, false);
                        btnSubmit.setEnabled(true);
                        showToast(message);
                    });
                }
            });
        });
    }
}
