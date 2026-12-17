package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FileUploadManager;
import com.crownprodcutions.bpn.managers.PaymentManager;
import com.crownprodcutions.bpn.models.Payment;

public class PaymentReceiptUploadActivity extends BaseBpnActivity {
    private String uploadedReceiptId;
    private TextView textStatus;
    private Button btnSubmit;
    private ProgressBar progress;

    private final ActivityResultLauncher<String[]> receiptPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                setLoadingState(progress, true);
                FileUploadManager.getInstance().uploadDocument(this, uri, "payment_receipt",
                        new FileUploadManager.UploadCallback() {
                            @Override
                            public void onUploaded(String docId, String originalName, Integer pageCount, String pageCountStatus) {
                                runOnUiThread(() -> {
                                    setLoadingState(progress, false);
                                    uploadedReceiptId = docId;
                                    textStatus.setText("Attached receipt: " + originalName);
                                    btnSubmit.setEnabled(true);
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_receipt_upload);
        wireBackButton(findViewById(R.id.btnBackUploadReceipt));

        String orderId = getIntent().getStringExtra("order_id");
        EditText editBankName = findViewById(R.id.editBankName);
        EditText editBankRef = findViewById(R.id.editBankReference);
        textStatus = findViewById(R.id.textReceiptUploadStatus);
        btnSubmit = findViewById(R.id.btnSubmitPaymentReceipt);
        progress = findViewById(R.id.progressReceiptSubmit);

        findViewById(R.id.btnPickReceiptImage).setOnClickListener(v ->
                receiptPicker.launch(new String[]{"image/jpeg", "image/png", "application/pdf"}));

        btnSubmit.setOnClickListener(v -> {
            String bank = editBankName.getText().toString().trim();
            String ref = editBankRef.getText().toString().trim();
            if (bank.isEmpty() || ref.isEmpty() || uploadedReceiptId == null) {
                showToast("Provide bank name, transaction reference, and receipt file.");
                return;
            }
            setLoadingState(progress, true);
            PaymentManager.getInstance().submitBankTransferReceipt(orderId, bank, ref, uploadedReceiptId,
                    new PaymentManager.PaymentCallback() {
                        @Override
                        public void onSubmitted(Payment payment) {
                            runOnUiThread(() -> {
                                setLoadingState(progress, false);
                                Intent next = new Intent(PaymentReceiptUploadActivity.this,
                                        PaymentVerificationStatusActivity.class);
                                next.putExtra("order_id", orderId);
                                next.putExtra("payment_status", payment.status);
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
