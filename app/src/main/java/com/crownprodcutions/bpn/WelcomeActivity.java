package com.crownprodcutions.bpn;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.Button;
import android.widget.TextView;
import android.view.View;

public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        // Set up welcome title
        TextView welcomeTitle = findViewById(R.id.welcome_title);
        if (welcomeTitle != null) {
            welcomeTitle.setText("Bulk Printing Network");
        }

        // Set up subtitle
        TextView welcomeSubtitle = findViewById(R.id.welcome_subtitle);
        if (welcomeSubtitle != null) {
            welcomeSubtitle.setText("Connecting customers with printing shops");
        }

        // Set up Login button
        Button btnLogin = findViewById(R.id.btn_login);
        if (btnLogin != null) {
            btnLogin.setOnClickListener(v -> {
                // Navigate to login screen
                // Use the public user variables from SplashActivity
                String userId = SplashActivity.currentUserId;
                // Proceed to login
                // Finish this welcome activity and go to login
                finish();
            });
        }

        // Set up Continue as Guest button
        Button btnGuest = findViewById(R.id.btn_guest);
        if (btnGuest != null) {
            btnGuest.setOnClickListener(v -> {
                // Clear user vars and proceed without login
                SplashActivity.currentUserId = "";
                SplashActivity.currentUserEmail = "";
                SplashActivity.currentUserDisplayName = "";
                // Proceed to main app screen
                finish();
            });
        }
    }
}