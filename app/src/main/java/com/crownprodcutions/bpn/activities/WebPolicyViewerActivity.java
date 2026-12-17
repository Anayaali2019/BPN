package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import com.crownprodcutions.bpn.R;

public class WebPolicyViewerActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_web_policy_viewer);
        wireBackButton(findViewById(R.id.btnBackPolicy));
    }
}
