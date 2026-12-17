package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.AuthenticationManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.User;

public class CustomerProfileActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_profile);
        wireBackButton(findViewById(R.id.btnBackProfile));

        User user = SessionManager.getInstance().getCachedUser(this);
        TextView name = findViewById(R.id.textProfileName);
        TextView email = findViewById(R.id.textProfileEmail);
        if (user != null) {
            name.setText(user.fullName);
            email.setText(user.email);
        }

        findViewById(R.id.btnSavedAddresses).setOnClickListener(v ->
                startActivity(new Intent(this, CustomerSavedAddressesActivity.class)));
        findViewById(R.id.btnFavoriteShops).setOnClickListener(v ->
                startActivity(new Intent(this, CustomerFavoritesActivity.class)));
        findViewById(R.id.btnPaymentHistory).setOnClickListener(v ->
                startActivity(new Intent(this, PaymentHistoryActivity.class)));
        findViewById(R.id.btnCustomerSettings).setOnClickListener(v ->
                startActivity(new Intent(this, CustomerSettingsActivity.class)));
        findViewById(R.id.btnHelpSupport).setOnClickListener(v ->
                startActivity(new Intent(this, CustomerHelpSupportActivity.class)));

        findViewById(R.id.btnSignOutCustomer).setOnClickListener(v ->
                AuthenticationManager.getInstance().signOut(this, () -> {
                    startActivity(new Intent(this, LoginActivity.class));
                    finishAffinity();
                }));
    }
}
