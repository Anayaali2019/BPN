package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import com.crownprodcutions.bpn.R;

public class CustomerSettingsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_settings);
        wireBackButton(findViewById(R.id.btnBackSettings));

        findViewById(R.id.btnOpenNotifSettings).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationSettingsActivity.class)));
        findViewById(R.id.btnOpenPolicyViewer).setOnClickListener(v ->
                startActivity(new Intent(this, WebPolicyViewerActivity.class)));
    }
}
