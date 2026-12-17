package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.LocationManager;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.models.User;
import com.crownprodcutions.bpn.repositories.ShopRepository;
import com.crownprodcutions.bpn.repositories.UserRepository;
import com.google.firebase.auth.FirebaseUser;
import java.util.ArrayList;

public class ShopkeeperRegistrationActivity extends BaseBpnActivity {
    private double latitude = 0.0;
    private double longitude = 0.0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_registration);

        EditText editShopName = findViewById(R.id.editShopName);
        EditText editOwnerName = findViewById(R.id.editOwnerName);
        EditText editPhone = findViewById(R.id.editShopPhone);
        EditText editAddress = findViewById(R.id.editShopAddress);
        EditText editHours = findViewById(R.id.editShopHours);
        EditText editDeliveryCharge = findViewById(R.id.editDeliveryCharge);
        CheckBox checkPrint = findViewById(R.id.checkServicePrint);
        CheckBox checkPhotocopy = findViewById(R.id.checkServicePhotocopy);
        CheckBox checkDelivery = findViewById(R.id.checkDeliveryAvailable);
        TextView textCoords = findViewById(R.id.textCapturedCoords);
        ProgressBar progress = findViewById(R.id.progressShopReg);

        findViewById(R.id.btnUseCurrentLocation).setOnClickListener(v -> {
            LocationManager.getInstance().getLastKnownLocation(this, new LocationManager.CoordinatesCallback() {
                @Override
                public void onLocationAvailable(double lat, double lng) {
                    latitude = lat;
                    longitude = lng;
                    textCoords.setText(String.format("Coordinates: %.4f, %.4f", lat, lng));
                }

                @Override
                public void onLocationUnavailable(String reason) {
                    showToast(reason);
                }
            });
        });

        findViewById(R.id.btnSubmitShopRegistration).setOnClickListener(v -> {
            String shopName = editShopName.getText().toString().trim();
            String ownerName = editOwnerName.getText().toString().trim();
            String phone = editPhone.getText().toString().trim();
            String address = editAddress.getText().toString().trim();
            if (shopName.isEmpty() || ownerName.isEmpty() || phone.isEmpty() || address.isEmpty()) {
                showToast("Please complete all required shop details.");
                return;
            }
            FirebaseUser currentUser = FirebaseManager.getInstance().getAuth().getCurrentUser();
            if (currentUser == null) {
                startActivity(new Intent(this, LoginActivity.class));
                finish();
                return;
            }

            setLoadingState(progress, true);
            UserRepository.getInstance().registerUserProfile(this, currentUser, "shopkeeper", phone,
                    new UserRepository.UserCallback() {
                        @Override
                        public void onLoaded(User user) {
                            Shop shop = new Shop();
                            shop.id = "shop_" + currentUser.getUid();
                            shop.ownerUid = currentUser.getUid();
                            shop.ownerName = ownerName;
                            shop.name = shopName;
                            shop.contactPhone = phone;
                            shop.address = address;
                            shop.city = "";
                            shop.latitude = latitude;
                            shop.longitude = longitude;
                            shop.workingHours = editHours.getText().toString().trim();
                            shop.deliveryAvailable = checkDelivery.isChecked();
                            String delivText = editDeliveryCharge.getText().toString().trim();
                            shop.deliveryCharge = delivText.isEmpty() ? 0.0 : Double.parseDouble(delivText);
                            shop.services = new ArrayList<>();
                            if (checkPrint.isChecked()) shop.services.add("PRINT");
                            if (checkPhotocopy.isChecked()) shop.services.add("PHOTOCOPY");
                            shop.isOpen = true;
                            shop.pricing.put("a4-sgl-blackandwhite", 8.0);
                            shop.pricing.put("a4-sgl-colour", 25.0);
                            shop.pricing.put("a4-dbl-blackandwhite", 6.0);

                            ShopRepository.getInstance().saveShopProfile(shop, () -> {
                                setLoadingState(progress, false);
                                startActivity(new Intent(ShopkeeperRegistrationActivity.this, AccountStatusActivity.class));
                                finish();
                            }, new ShopRepository.ShopsCallback() {
                                @Override
                                public void onLoaded(java.util.List<Shop> shops) {}

                                @Override
                                public void onError(String message) {
                                    setLoadingState(progress, false);
                                    showToast(message);
                                }
                            });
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
