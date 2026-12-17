package com.crownprodcutions.bpn;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DELAY = 3000; // 3 seconds
    private static final String TAG = "SplashActivity";

    // Intent for navigation after splash
    private Intent intent;

    // Public user variables - accessible throughout the app to reduce Firebase reads
    public static String currentUserId = "";
    public static String currentUserEmail = "";
    public static String currentUserDisplayName = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.screen_splash);

        // Initialize Firebase
        initializeFirebase();

        // Check for existing session and navigate accordingly
        new Handler(getMainLooper()).postDelayed(this::navigateAfterSplash, SPLASH_DELAY);
    }

    private void initializeFirebase() {
        try {
            // Check if Firebase is already initialized
            if (!FirebaseApp.getApps(this).isEmpty()) {
                return;
            }

            // Load google-services.json manually - if the gradle plugin processed it,
            // FirebaseApp.getApps() will already have the default app initialized.
            // We only need to initialize if the plugin didn't process the json.
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseOptions options = new FirebaseOptions.Builder()
                        .setApplicationId("1:133272635489:android:c9356f21a5559558808220")
                        .setApiKey("AIzaSyCf1bMUmRkeDt9eA_H_ne82HlzRBDY9p0U")
                        .setProjectId("bpnetwork-977bd")
                        .build();

                FirebaseApp.initializeApp(this, options);
                Log.d(TAG, "Firebase initialized successfully with manual options");
            } else {
                Log.d(TAG, "Firebase already initialized via google-services.json plugin");
            }

        } catch (Exception e) {
            Log.e(TAG, "Firebase initialization error", e);
            // Continue even if Firebase init fails - navigation will handle it
        }
    }

    private void navigateAfterSplash() {
        // Get current user from FirebaseAuth - single read, store in public variables
        FirebaseAuth mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        if (user != null) {
            // User is already authenticated - store user info in public variables
            currentUserId = user.getUid();
            currentUserEmail = user.getEmail();
            currentUserDisplayName = user.getDisplayName() != null ? user.getDisplayName() : user.getEmail().split("@")[0];

            Log.d(TAG, "User already logged in: " + currentUserEmail);

            // Go to dashboard with pre-loaded user info
            intent = new Intent(SplashActivity.this, DashboardActivity.class);
        } else {
            // No user - clear public vars and go to login
            currentUserId = "";
            currentUserEmail = "";
            currentUserDisplayName = "";
            Log.d(TAG, "No user logged in - navigating to login");

            intent = new Intent(SplashActivity.this, LoginActivity.class);
        }

        // Clear the back stack so the user cannot go back to splash
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
