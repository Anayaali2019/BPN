package com.crownprodcutions.bpn;

import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;

public class RegistrationActivity extends AppCompatActivity {

    private FirebaseAuth firebaseAuth;
    private RadioGroup rgRoleSelection;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registration);

        firebaseAuth = FirebaseAuth.getInstance();

        rgRoleSelection = findViewById(R.id.rg_role_selection);
        Button btnRegister = findViewById(R.id.btn_register);

        if (btnRegister != null) {
            btnRegister.setOnClickListener(v -> {
                int selectedId = rgRoleSelection.getCheckedRadioButtonId();
                if (selectedId == -1) {
                    Toast.makeText(this, "Please select a role", Toast.LENGTH_SHORT).show();
                    return;
                }

                String selectedRole;
                if (selectedId == R.id.rb_customer) {
                    selectedRole = "customer";
                } else if (selectedId == R.id.rb_printing_shop) {
                    selectedRole = "printing_shop";
                } else if (selectedId == R.id.rb_admin) {
                    selectedRole = "admin";
                } else {
                    selectedRole = "customer";
                }

                // TODO: Register user with selected role
                // This will create user in Firebase Auth and appropriate role document in Firestore
                Log.d("RegistrationActivity", "Selected role: " + selectedRole);

                // Navigate to appropriate next screen based on role
                navigateBasedOnRole(selectedRole);
            });
        }
    }

    private void navigateBasedOnRole(String role) {
        // Finish this activity and navigate based on selected role
        // Customer -> Login/Welcome, Printing Shop -> Shop onboarding, Admin -> Admin panel
        finish();
    }
}