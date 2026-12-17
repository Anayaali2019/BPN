package com.crownprodcutions.bpn.activities;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.crownprodcutions.bpn.R;

public class LocationPermissionActivity extends BaseBpnActivity {
    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                startActivity(new Intent(this, ShopDiscoveryActivity.class));
                finish();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location_permission);

        findViewById(R.id.btnAllowLocation).setOnClickListener(v ->
                permissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                }));

        findViewById(R.id.btnSkipLocation).setOnClickListener(v -> {
            startActivity(new Intent(this, ShopDiscoveryActivity.class));
            finish();
        });
    }
}
