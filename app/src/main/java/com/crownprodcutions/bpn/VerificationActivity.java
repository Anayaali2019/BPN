package com.crownprodcutions.bpn;

import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class VerificationActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private FirebaseUser firebaseUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_verification);

        firebaseAuth = FirebaseAuth.getInstance();
        firebaseUser = firebaseAuth.getCurrentUser();

        if (firebaseUser != null) {
            checkEmailVerificationStatus();
        }
    }

    private void checkEmailVerificationStatus() {
        if (firebaseUser.isEmailVerified()) {
            // Email verified, navigate to dashboard
            navigateToDashboard();
        } else {
            // Email not verified, show verification required UI
            // Send verification email
            firebaseUser.sendEmailVerification()
                    .addOnCompleteListener(task -> {
                        if (task.isSuccessful()) {
                            // Verification email sent
                            Log.d("VerificationActivity", "Email verification sent");
                        } else {
                            Log.w("VerificationActivity", "sendEmailVerification failed", task.getException());
                        }
                    });
        }
    }

    private void navigateToDashboard() {
        // User email verified, navigate to dashboard
        finish();
    }
}