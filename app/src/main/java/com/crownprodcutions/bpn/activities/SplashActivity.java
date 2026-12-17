package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.User;
import com.crownprodcutions.bpn.repositories.UserRepository;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        FirebaseUser firebaseUser = FirebaseManager.getInstance().getAuth().getCurrentUser();
        if (firebaseUser == null) {
            startActivity(new Intent(this, OnboardingWelcomeActivity.class));
            finish();
            return;
        }

        UserRepository.getInstance().fetchUserProfile(this, firebaseUser.getUid(), true, new UserRepository.UserCallback() {
            @Override
            public void onLoaded(User user) {
                routeAuthenticatedUser(user);
            }

            @Override
            public void onNotFound() {
                startActivity(new Intent(SplashActivity.this, RoleSelectionActivity.class));
                finish();
            }

            @Override
            public void onError(String message) {
                startActivity(new Intent(SplashActivity.this, LoginActivity.class));
                finish();
            }
        });
    }

    private void routeAuthenticatedUser(User user) {
        if (user.isSuspended() || (user.isShopkeeper() && !"active".equalsIgnoreCase(user.status))) {
            startActivity(new Intent(this, AccountStatusActivity.class));
        } else if (user.isShopkeeper()) {
            startActivity(new Intent(this, ShopkeeperDashboardActivity.class));
        } else {
            startActivity(new Intent(this, CustomerDashboardActivity.class));
        }
        finish();
    }
}
