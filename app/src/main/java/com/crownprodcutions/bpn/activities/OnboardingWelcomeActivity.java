package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import com.crownprodcutions.bpn.R;

public class OnboardingWelcomeActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding_welcome);
        findViewById(R.id.btnGetStarted).setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}
