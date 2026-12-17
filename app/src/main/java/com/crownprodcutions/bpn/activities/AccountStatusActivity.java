package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.AuthenticationManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.User;
import com.crownprodcutions.bpn.repositories.UserRepository;

public class AccountStatusActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_status);

        TextView title = findViewById(R.id.textAccountStatusTitle);
        TextView body = findViewById(R.id.textAccountStatusBody);

        User cached = SessionManager.getInstance().getCachedUser(this);
        if (cached != null && cached.isSuspended()) {
            title.setText("Account Suspended");
            body.setText("Your account has been suspended by BPN administration. Contact support if you believe this is an error.");
        }

        findViewById(R.id.btnRefreshAccountStatus).setOnClickListener(v -> {
            String uid = SessionManager.getInstance().getCurrentUid();
            if (uid == null) return;
            UserRepository.getInstance().fetchUserProfile(this, uid, true, new UserRepository.UserCallback() {
                @Override
                public void onLoaded(User user) {
                    if ("active".equalsIgnoreCase(user.status)) {
                        Intent next = user.isShopkeeper()
                                ? new Intent(AccountStatusActivity.this, ShopkeeperDashboardActivity.class)
                                : new Intent(AccountStatusActivity.this, CustomerDashboardActivity.class);
                        startActivity(next);
                        finish();
                    } else {
                        showToast("Current status: " + user.status);
                    }
                }

                @Override
                public void onNotFound() {}

                @Override
                public void onError(String message) {
                    showToast(message);
                }
            });
        });

        findViewById(R.id.btnSignOutStatus).setOnClickListener(v ->
                AuthenticationManager.getInstance().signOut(this, () -> {
                    startActivity(new Intent(this, LoginActivity.class));
                    finish();
                }));
    }
}
