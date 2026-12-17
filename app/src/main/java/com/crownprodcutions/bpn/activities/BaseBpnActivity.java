package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.User;

public abstract class BaseBpnActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    protected void showToast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_SHORT).show());
    }

    protected void setLoadingState(ProgressBar progressBar, boolean loading) {
        if (progressBar != null) {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        }
    }

    protected void setEmptyState(TextView emptyView, boolean isEmpty, String message) {
        if (emptyView != null) {
            emptyView.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
            if (message != null) {
                emptyView.setText(message);
            }
        }
    }

    protected void wireBackButton(View backButton) {
        if (backButton != null) {
            backButton.setOnClickListener(v -> finish());
        }
    }

    protected void enforceRoleOrRedirect(String requiredRole) {
        User current = SessionManager.getInstance().getCachedUser(this);
        if (current == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        if (current.isSuspended() || ("shopkeeper".equalsIgnoreCase(current.role) && !"active".equalsIgnoreCase(current.status))) {
            startActivity(new Intent(this, AccountStatusActivity.class));
            finish();
            return;
        }
        if (requiredRole != null && !requiredRole.equalsIgnoreCase(current.role)) {
            Intent redirect = current.isShopkeeper()
                    ? new Intent(this, ShopkeeperDashboardActivity.class)
                    : new Intent(this, CustomerDashboardActivity.class);
            startActivity(redirect);
            finish();
        }
    }
}
