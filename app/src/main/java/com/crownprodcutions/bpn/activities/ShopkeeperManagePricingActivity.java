package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.repositories.ShopRepository;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.List;

public class ShopkeeperManagePricingActivity extends BaseBpnActivity {
    private Shop currentShop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_manage_pricing);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackManagePricing));

        EditText editA4SglBw = findViewById(R.id.editPriceA4SglBw);
        EditText editA4SglColor = findViewById(R.id.editPriceA4SglColor);
        EditText editA4DblBw = findViewById(R.id.editPriceA4DblBw);
        EditText editBinding = findViewById(R.id.editPriceBinding);
        EditText editDelivery = findViewById(R.id.editPriceDelivery);
        Button btnSave = findViewById(R.id.btnSaveShopPricing);

        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid != null) {
            FirebaseManager.getInstance().getFirestore()
                    .collection("shops")
                    .whereEqualTo("ownerUid", uid)
                    .limit(1)
                    .get()
                    .addOnSuccessListener(snap -> {
                        if (snap.isEmpty()) return;
                        DocumentSnapshot doc = snap.getDocuments().get(0);
                        String shopId = doc.getId();
                        ShopRepository.getInstance().fetchShopById(shopId, new ShopRepository.SingleShopCallback() {
                            @Override
                            public void onLoaded(Shop shop) {
                                currentShop = shop;
                                setIfPresent(editA4SglBw, shop.pricing.get("a4-sgl-blackandwhite"));
                                setIfPresent(editA4SglColor, shop.pricing.get("a4-sgl-colour"));
                                setIfPresent(editA4DblBw, shop.pricing.get("a4-dbl-blackandwhite"));
                                editBinding.setText(String.valueOf(shop.bindingCharge));
                                editDelivery.setText(String.valueOf(shop.deliveryCharge));
                            }

                            @Override
                            public void onError(String message) {
                                showToast(message);
                            }
                        });
                    });
        }

        btnSave.setOnClickListener(v -> {
            if (currentShop == null) {
                showToast("Shop pricing not loaded yet.");
                return;
            }
            try {
                double pSglBw = parsePositive(editA4SglBw.getText().toString());
                double pSglColor = parsePositive(editA4SglColor.getText().toString());
                double pDblBw = parsePositive(editA4DblBw.getText().toString());
                double pBind = parseNonNegative(editBinding.getText().toString());
                double pDeliv = parseNonNegative(editDelivery.getText().toString());

                currentShop.pricing.put("a4-sgl-blackandwhite", pSglBw);
                currentShop.pricing.put("a4-sgl-colour", pSglColor);
                currentShop.pricing.put("a4-dbl-blackandwhite", pDblBw);
                currentShop.bindingCharge = pBind;
                currentShop.deliveryCharge = pDeliv;
                btnSave.setEnabled(false);

                ShopRepository.getInstance().saveShopProfile(
                        currentShop,
                        () -> runOnUiThread(() -> {
                            btnSave.setEnabled(true);
                            showToast("Shop pricing keys saved.");
                            finish();
                        }),
                        new ShopRepository.ShopsCallback() {
                            @Override
                            public void onLoaded(List<Shop> shops) {}

                            @Override
                            public void onError(String message) {
                                runOnUiThread(() -> {
                                    btnSave.setEnabled(true);
                                    showToast("Failed to save pricing: " + message);
                                });
                            }
                        }
                );
            } catch (IllegalArgumentException ex) {
                showToast(ex.getMessage());
            }
        });
    }

    private void setIfPresent(EditText editText, Double value) {
        if (value != null) {
            editText.setText(String.valueOf(value));
        }
    }

    private double parsePositive(String raw) {
        double v = Double.parseDouble(raw.trim());
        if (v <= 0) throw new IllegalArgumentException("Per-page pricing values must be greater than zero.");
        return v;
    }

    private double parseNonNegative(String raw) {
        double v = Double.parseDouble(raw.trim());
        if (v < 0) throw new IllegalArgumentException("Charges cannot be negative.");
        return v;
    }
}
