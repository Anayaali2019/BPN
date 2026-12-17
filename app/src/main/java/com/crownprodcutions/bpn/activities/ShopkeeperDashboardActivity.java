package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Switch;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.AdConfigurationManager;
import com.crownprodcutions.bpn.managers.AuthenticationManager;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.models.User;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class ShopkeeperDashboardActivity extends BaseBpnActivity {
    private Shop currentShop;
    private Switch switchShopOpen;
    private TextView textStats;
    private boolean bindingSwitch = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_dashboard);
        enforceRoleOrRedirect("shopkeeper");

        User current = SessionManager.getInstance().getCachedUser(this);
        TextView header = findViewById(R.id.textShopkeeperHeader);
        if (current != null && current.fullName != null) {
            header.setText(current.fullName + " · Shop Console");
        }

        switchShopOpen = findViewById(R.id.switchShopOpen);
        textStats = findViewById(R.id.textShopkeeperStats);

        switchShopOpen.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (bindingSwitch || currentShop == null) return;
            Map<String, Object> update = new HashMap<>();
            update.put("isOpen", isChecked);
            update.put("updatedAt", FieldValue.serverTimestamp());
            FirebaseManager.getInstance().getFirestore()
                    .collection("shops")
                    .document(currentShop.id)
                    .update(update)
                    .addOnSuccessListener(unused -> {
                        currentShop.isOpen = isChecked;
                        showToast(isChecked ? "Shop is now OPEN for print jobs." : "Shop marked CLOSED.");
                    })
                    .addOnFailureListener(e -> {
                        bindingSwitch = true;
                        switchShopOpen.setChecked(!isChecked);
                        bindingSwitch = false;
                        showToast("Failed to update shop availability: " + e.getMessage());
                    });
        });

        findViewById(R.id.btnShopkeeperNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsListActivity.class)));

        findViewById(R.id.btnIncomingJobs).setOnClickListener(v ->
                startActivity(new Intent(this, ShopkeeperIncomingJobsActivity.class)));

        findViewById(R.id.btnActiveShopOrders).setOnClickListener(v ->
                startActivity(new Intent(this, ShopkeeperActiveOrdersActivity.class)));

        findViewById(R.id.btnCompletedShopOrders).setOnClickListener(v ->
                startActivity(new Intent(this, ShopkeeperCompletedOrdersActivity.class)));

        findViewById(R.id.btnManagePricing).setOnClickListener(v ->
                startActivity(new Intent(this, ShopkeeperManagePricingActivity.class)));

        findViewById(R.id.btnEditShopProfile).setOnClickListener(v ->
                startActivity(new Intent(this, ShopkeeperEditProfileActivity.class)));

        findViewById(R.id.btnShopkeeperReviews).setOnClickListener(v ->
                startActivity(new Intent(this, ShopkeeperReviewsActivity.class)));

        findViewById(R.id.btnShopkeeperSignOut).setOnClickListener(v ->
                AuthenticationManager.getInstance().signOut(this, () -> {
                    Intent login = new Intent(this, LoginActivity.class);
                    login.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(login);
                    finish();
                }));

        AdConfigurationManager.getInstance().loadBannerInto(
                this,
                findViewById(R.id.adBannerShopkeeper),
                true
        );
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadShopSummary();
    }

    private void loadShopSummary() {
        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid == null) return;

        FirebaseManager.getInstance().getFirestore()
                .collection("shops")
                .whereEqualTo("ownerUid", uid)
                .limit(1)
                .get()
                .addOnSuccessListener(snap -> {
                    if (snap.isEmpty()) {
                        textStats.setText("No shop profile linked yet. Open Edit Shop Profile to configure your shop.");
                        return;
                    }
                    DocumentSnapshot doc = snap.getDocuments().get(0);
                    Shop s = doc.toObject(Shop.class);
                    if (s == null) return;
                    s.id = doc.getId();
                    currentShop = s;

                    bindingSwitch = true;
                    switchShopOpen.setChecked(s.isOpen);
                    bindingSwitch = false;

                    FirebaseManager.getInstance().getFirestore()
                            .collection("orders")
                            .whereEqualTo("shopId", s.id)
                            .get()
                            .addOnSuccessListener(ordersSnap -> {
                                int activeCount = 0;
                                int completedCount = 0;
                                for (DocumentSnapshot oDoc : ordersSnap.getDocuments()) {
                                    String st = oDoc.getString("status");
                                    if ("completed".equalsIgnoreCase(st)) {
                                        completedCount++;
                                    } else if (Arrays.asList(
                                            "awaiting_payment",
                                            "payment_under_verification",
                                            "payment_approved",
                                            "accepted_by_shop",
                                            "processing",
                                            "ready_for_pickup",
                                            "out_for_delivery"
                                    ).contains(st)) {
                                        activeCount++;
                                    }
                                }
                                textStats.setText(String.format(
                                        "Shop: %s (%s)\nRating: %.1f (%d reviews)\nActive Orders: %d · Completed: %d",
                                        s.name != null ? s.name : "Print Shop",
                                        s.status != null ? s.status.replace('_', ' ') : "active",
                                        s.ratingAverage,
                                        s.reviewCount,
                                        activeCount,
                                        completedCount
                                ));
                            })
                            .addOnFailureListener(e -> textStats.setText("Shop: " + s.name));
                })
                .addOnFailureListener(e -> showToast("Failed to load shop profile: " + e.getMessage()));
    }
}
