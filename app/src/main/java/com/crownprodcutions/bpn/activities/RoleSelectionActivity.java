package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import com.crownprodcutions.bpn.R;

public class RoleSelectionActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_selection);

        findViewById(R.id.cardRoleCustomer).setOnClickListener(v -> {
            startActivity(new Intent(this, CustomerRegistrationActivity.class));
        });
        findViewById(R.id.cardRoleShopkeeper).setOnClickListener(v -> {
            startActivity(new Intent(this, ShopkeeperRegistrationActivity.class));
        });
    }
}
