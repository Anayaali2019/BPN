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

public class ShopkeeperEditProfileActivity extends BaseBpnActivity {
    private Shop currentShop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_edit_profile);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackEditShop));

        EditText editName = findViewById(R.id.editProfileShopName);
        EditText editHours = findViewById(R.id.editProfileShopHours);
        EditText editAddress = findViewById(R.id.editProfileShopAddress);
        Button btnSave = findViewById(R.id.btnSaveShopProfile);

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
                        currentShop = doc.toObject(Shop.class);
                        if (currentShop != null) {
                            currentShop.id = doc.getId();
                            editName.setText(currentShop.name != null ? currentShop.name : "");
                            editHours.setText(currentShop.workingHours != null ? currentShop.workingHours : "");
                            editAddress.setText(currentShop.address != null ? currentShop.address : "");
                        }
                    });
        }

        btnSave.setOnClickListener(v -> {
            if (currentShop == null) {
                showToast("Shop profile not loaded yet.");
                return;
            }
            String name = editName.getText().toString().trim();
            String hours = editHours.getText().toString().trim();
            String address = editAddress.getText().toString().trim();
            if (name.isEmpty() || address.isEmpty()) {
                showToast("Shop name and address are required.");
                return;
            }

            currentShop.name = name;
            currentShop.workingHours = hours;
            currentShop.address = address;
            btnSave.setEnabled(false);

            ShopRepository.getInstance().saveShopProfile(
                    currentShop,
                    () -> runOnUiThread(() -> {
                        btnSave.setEnabled(true);
                        showToast("Shop profile updated.");
                        finish();
                    }),
                    new ShopRepository.ShopsCallback() {
                        @Override
                        public void onLoaded(List<Shop> shops) {}

                        @Override
                        public void onError(String message) {
                            runOnUiThread(() -> {
                                btnSave.setEnabled(true);
                                showToast("Update failed: " + message);
                            });
                        }
                    }
            );
        });
    }
}
