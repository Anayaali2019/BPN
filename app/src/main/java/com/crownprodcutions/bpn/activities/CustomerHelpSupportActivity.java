package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import com.crownprodcutions.bpn.R;

public class CustomerHelpSupportActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_help_support);
        wireBackButton(findViewById(R.id.btnBackHelp));

        findViewById(R.id.btnReportSupportIssue).setOnClickListener(v ->
                startActivity(new Intent(this, ReportIssueActivity.class)));
    }
}
