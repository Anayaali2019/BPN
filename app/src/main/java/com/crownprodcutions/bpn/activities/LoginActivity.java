package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.AuthenticationManager;
import com.crownprodcutions.bpn.models.User;
import com.crownprodcutions.bpn.repositories.UserRepository;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.messaging.FirebaseMessaging;

public class LoginActivity extends BaseBpnActivity {
    private ProgressBar progressLogin;
    private TextView textLoginError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        progressLogin = findViewById(R.id.progressLogin);
        textLoginError = findViewById(R.id.textLoginError);

        findViewById(R.id.btnGoogleSignIn).setOnClickListener(v -> startGoogleSignIn());
        findViewById(R.id.linkTermsPolicy).setOnClickListener(v ->
                startActivity(new Intent(this, WebPolicyViewerActivity.class)));
    }

    private void startGoogleSignIn() {
        textLoginError.setVisibility(View.GONE);
        setLoadingState(progressLogin, true);
        AuthenticationManager.getInstance().signInWithGoogleCredentialManager(this,
                new AuthenticationManager.AuthCallback() {
                    @Override
                    public void onSuccess(FirebaseUser firebaseUser) {
                        loadAccountProfile(firebaseUser.getUid());
                    }

                    @Override
                    public void onError(String message) {
                        setLoadingState(progressLogin, false);
                        textLoginError.setText(message);
                        textLoginError.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void loadAccountProfile(String uid) {
        UserRepository.getInstance().fetchUserProfile(this, uid, true, new UserRepository.UserCallback() {
            @Override
            public void onLoaded(User user) {
                setLoadingState(progressLogin, false);
                FirebaseMessaging.getInstance().getToken().addOnSuccessListener(token ->
                        UserRepository.getInstance().updateLastLoginAndFcm(uid, token));
                if (user.isSuspended() || (user.isShopkeeper() && !"active".equalsIgnoreCase(user.status))) {
                    startActivity(new Intent(LoginActivity.this, AccountStatusActivity.class));
                } else if (user.isShopkeeper()) {
                    startActivity(new Intent(LoginActivity.this, ShopkeeperDashboardActivity.class));
                } else {
                    startActivity(new Intent(LoginActivity.this, CustomerDashboardActivity.class));
                }
                finish();
            }

            @Override
            public void onNotFound() {
                setLoadingState(progressLogin, false);
                startActivity(new Intent(LoginActivity.this, RoleSelectionActivity.class));
                finish();
            }

            @Override
            public void onError(String message) {
                setLoadingState(progressLogin, false);
                textLoginError.setText(message);
                textLoginError.setVisibility(View.VISIBLE);
            }
        });
    }
}
