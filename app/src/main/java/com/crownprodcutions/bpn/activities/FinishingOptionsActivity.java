package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.EditText;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.OrderDraft;

public class FinishingOptionsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_finishing_options);
        wireBackButton(findViewById(R.id.btnBackFinishing));

        OrderDraft draft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (draft == null) draft = new OrderDraft();

        CheckBox checkBinding = findViewById(R.id.checkBinding);
        CheckBox checkLamination = findViewById(R.id.checkLamination);
        EditText editInstructions = findViewById(R.id.editAdditionalInstructions);

        OrderDraft finalDraft = draft;
        findViewById(R.id.btnFinishingNext).setOnClickListener(v -> {
            finalDraft.binding = checkBinding.isChecked();
            finalDraft.lamination = checkLamination.isChecked();
            finalDraft.instructions = editInstructions.getText().toString().trim();

            Intent next = new Intent(this, DeliverySelectionActivity.class);
            next.putExtra("order_draft", finalDraft);
            startActivity(next);
        });
    }
}
