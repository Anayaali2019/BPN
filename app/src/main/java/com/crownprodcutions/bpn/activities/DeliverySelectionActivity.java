package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.OrderDraft;

public class DeliverySelectionActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_delivery_selection);
        wireBackButton(findViewById(R.id.btnBackDelivery));

        OrderDraft draft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (draft == null) draft = new OrderDraft();

        RadioGroup radioGroup = findViewById(R.id.radioFulfillment);
        EditText editAddress = findViewById(R.id.editDeliveryAddress);

        radioGroup.setOnCheckedChangeListener((group, checkedId) ->
                editAddress.setVisibility(checkedId == R.id.radioDelivery ? View.VISIBLE : View.GONE));

        OrderDraft finalDraft = draft;
        findViewById(R.id.btnDeliveryNext).setOnClickListener(v -> {
            boolean isDelivery = radioGroup.getCheckedRadioButtonId() == R.id.radioDelivery;
            finalDraft.fulfillmentType = isDelivery ? "delivery" : "pickup";
            finalDraft.deliveryAddress = editAddress.getText().toString().trim();
            if (isDelivery && finalDraft.deliveryAddress.isEmpty()) {
                showToast("Enter delivery address.");
                return;
            }
            Intent next = new Intent(this, OrderSummaryActivity.class);
            next.putExtra("order_draft", finalDraft);
            startActivity(next);
        });
    }
}
