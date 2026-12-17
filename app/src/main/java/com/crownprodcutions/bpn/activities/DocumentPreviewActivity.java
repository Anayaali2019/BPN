package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.OrderDraft;

public class DocumentPreviewActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_preview);
        wireBackButton(findViewById(R.id.btnBackDocPreview));

        OrderDraft draft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (draft == null) {
            finish();
            return;
        }

        TextView meta = findViewById(R.id.textDocPreviewMeta);
        meta.setText(String.format("Document: %s\nService: %s\nVerified Pages: %d\nDocument ID: %s",
                draft.documentName,
                draft.service,
                draft.pageCount != null ? draft.pageCount : 0,
                draft.documentId));

        findViewById(R.id.btnDocProceedToShop).setOnClickListener(v -> {
            Intent next = draft.shopId != null
                    ? new Intent(this, PrintOptionsActivity.class)
                    : new Intent(this, ShopDiscoveryActivity.class);
            next.putExtra("order_draft", draft);
            startActivity(next);
        });
    }
}
