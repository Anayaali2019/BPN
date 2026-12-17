package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ProgressBar;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.User;
import com.crownprodcutions.bpn.repositories.UserRepository;
import com.google.firebase.auth.FirebaseUser;

public class CustomerRegistrationActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_registration);

        EditText editPhone = findViewById(R.id.editCustomerPhone);
        ProgressBar progress = findViewById(R.id.progressCustomerReg);

        findViewById(R.id.btnCompleteCustomerReg).setOnClickListener(v -> {
            String phone = editPhone.getText().toString().trim();
            if (phone.length() < 7) {
                showToast("Enter a valid phone number.");
                return;
            }
            FirebaseUser currentUser = FirebaseManager.getInstance().getAuth().getCurrentUser();
            if (currentUser == null) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return;
            }
            setLoadingState(progress, true);
            UserRepository.getInstance().registerUserProfile(this, currentUser, "customer", phone,
                    new UserRepository.UserCallback() {
                        @Override
                        public void onLoaded(User user) {
                            setLoadingState(progress, false);
                            startActivity(new Intent(CustomerRegistrationActivity.this, CustomerDashboardActivity.class));
                            finish();
                        }

                        @Override
                        public void onNotFound() {
                            setLoadingState(progress, false);
                        }

                        @Override
                        public void onError(String message) {
                            setLoadingState(progress, false);
                            showToast(message);
                        }
                    });
        });
    }
}
