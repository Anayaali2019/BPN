package com.crownprodcutions.bpn;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.TextView;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class DashboardActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private TextView tvWelcome;
    private GridView gvRecentPrints;
    private Button btnUploadDocument;
    private Button btnViewPricing;
    private Button btnShopDirectory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        firebaseAuth = FirebaseAuth.getInstance();

        // Set up dashboard title
        tvWelcome = findViewById(R.id.tv_welcome);
        if (tvWelcome != null) {
            FirebaseUser user = firebaseAuth.getCurrentUser();
            if (user != null) {
                tvWelcome.setText("Welcome, " + user.getDisplayName());
            }
        }

        // Initialize UI elements
        gvRecentPrints = findViewById(R.id.gv_recent_prints);
        btnUploadDocument = findViewById(R.id.btn_upload_document);
        btnViewPricing = findViewById(R.id.btn_view_pricing);
        btnShopDirectory = findViewById(R.id.btn_shop_directory);

        // Set up click listeners
        if (btnUploadDocument != null) {
            btnUploadDocument.setOnClickListener(v -> {
                // Navigate to document upload screen
                // TODO: Implement upload flow
            });
        }

        if (btnViewPricing != null) {
            btnViewPricing.setOnClickListener(v -> {
                // Navigate to pricing screen
                // TODO: Implement pricing flow
            });
        }

        if (btnShopDirectory != null) {
            btnShopDirectory.setOnClickListener(v -> {
                // Navigate to shop directory
                // TODO: Implement shop directory flow
            });
        }
    }
}