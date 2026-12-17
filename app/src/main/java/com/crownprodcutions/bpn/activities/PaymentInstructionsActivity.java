package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.AppConfigurationManager;
import com.crownprodcutions.bpn.models.PlatformConfig;

public class PaymentInstructionsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_instructions);
        wireBackButton(findViewById(R.id.btnBackPayInstr));

        String orderId = getIntent().getStringExtra("order_id");
        double amount = getIntent().getDoubleExtra("amount", 0.0);

        PlatformConfig cfg = AppConfigurationManager.getInstance().getConfig(this);
        PlatformConfig.BankInstructions bank = cfg.bankTransferInstructions;

        TextView body = findViewById(R.id.textBankInstructionsBody);
        body.setText(String.format(
                "Order: %s\nAmount Due: %s %.2f\n\nBank: %s\nTitle: %s\nAccount: %s\nIBAN: %s\n\n%s",
                orderId,
                cfg.currency,
                amount,
                bank != null && bank.bankName != null ? bank.bankName : "Habib Bank Limited (HBL)",
                bank != null && bank.accountTitle != null ? bank.accountTitle : "BPN Print Services",
                bank != null && bank.accountNumber != null ? bank.accountNumber : "0042-79014829-03",
                bank != null && bank.iban != null ? bank.iban : "PK36HABB0000427901482903",
                bank != null && bank.instructions != null ? bank.instructions : "Transfer the exact amount and upload your receipt."
        ));

        findViewById(R.id.btnProceedUploadReceipt).setOnClickListener(v -> {
            Intent next = new Intent(this, PaymentReceiptUploadActivity.class);
            next.putExtra("order_id", orderId);
            startActivity(next);
        });
    }
}
