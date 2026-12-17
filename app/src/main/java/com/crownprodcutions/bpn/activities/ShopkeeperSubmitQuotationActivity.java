package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.Quotation;
import com.crownprodcutions.bpn.repositories.OrderRepository;
import com.crownprodcutions.bpn.utils.PriceFormatter;

public class ShopkeeperSubmitQuotationActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_submit_quotation);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackSubmitQuote));

        String orderId = getIntent().getStringExtra("order_id");
        EditText editNotes = findViewById(R.id.editQuotationNotes);
        ProgressBar progress = findViewById(R.id.progressSubmitQuote);
        Button btnConfirm = findViewById(R.id.btnConfirmSubmitQuote);

        btnConfirm.setOnClickListener(v -> {
            if (orderId == null || orderId.isEmpty()) {
                showToast("Missing order reference.");
                return;
            }
            String notes = editNotes.getText().toString().trim();
            btnConfirm.setEnabled(false);
            setLoadingState(progress, true);

            OrderRepository.getInstance().submitQuotation(orderId, notes, new OrderRepository.QuotationCallback() {
                @Override
                public void onSuccess(Quotation quotation) {
                    runOnUiThread(() -> {
                        setLoadingState(progress, false);
                        btnConfirm.setEnabled(true);
                        showToast("Quotation sent: " + PriceFormatter.format("PKR", quotation.totalAmount));
                        finish();
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() -> {
                        setLoadingState(progress, false);
                        btnConfirm.setEnabled(true);
                        showToast("Failed to submit quotation: " + message);
                    });
                }
            });
        });
    }
}
