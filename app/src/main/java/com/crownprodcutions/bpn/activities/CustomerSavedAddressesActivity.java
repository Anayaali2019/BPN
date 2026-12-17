package com.crownprodcutions.bpn.activities;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;

public class CustomerSavedAddressesActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_saved_addresses);
        wireBackButton(findViewById(R.id.btnBackAddresses));

        SharedPreferences prefs = getSharedPreferences("bpn_addresses", MODE_PRIVATE);
        EditText editAddress = findViewById(R.id.editNewAddress);
        TextView display = findViewById(R.id.textSavedAddressDisplay);
        display.setText(prefs.getString("default_address", "No default delivery address saved."));

        findViewById(R.id.btnSaveAddress).setOnClickListener(v -> {
            String val = editAddress.getText().toString().trim();
            if (val.isEmpty()) {
                showToast("Enter a delivery address.");
                return;
            }
            prefs.edit().putString("default_address", val).apply();
            display.setText(val);
            editAddress.setText("");
            showToast("Default address saved.");
        });
    }
}
