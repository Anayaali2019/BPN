package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.OrderDraft;

public class ServiceConfigurationActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_service_configuration);
        wireBackButton(findViewById(R.id.btnBackServiceConfig));

        OrderDraft draft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (draft == null) draft = new OrderDraft();

        OrderDraft finalDraft = draft;
        findViewById(R.id.btnServicePrint).setOnClickListener(v -> {
            finalDraft.service = "PRINT";
            Intent next = new Intent(this, DocumentUploadActivity.class);
            next.putExtra("order_draft", finalDraft);
            startActivity(next);
        });

        findViewById(R.id.btnServicePhotocopy).setOnClickListener(v -> {
            finalDraft.service = "PHOTOCOPY";
            Intent next = new Intent(this, DocumentUploadActivity.class);
            next.putExtra("order_draft", finalDraft);
            startActivity(next);
        });
    }
}
