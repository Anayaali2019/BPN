package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.OrderDraft;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.repositories.ShopRepository;

public class ShopDetailsActivity extends BaseBpnActivity {
    private Shop loadedShop;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_details);
        wireBackButton(findViewById(R.id.btnBackShopDetails));

        String shopId = getIntent().getStringExtra("shop_id");
        TextView name = findViewById(R.id.textDetailShopName);
        TextView meta = findViewById(R.id.textDetailShopMeta);
        TextView delivery = findViewById(R.id.textDetailShopDelivery);

        if (shopId != null) {
            ShopRepository.getInstance().fetchShopById(shopId, new ShopRepository.SingleShopCallback() {
                @Override
                public void onLoaded(Shop shop) {
                    loadedShop = shop;
                    name.setText(shop.name);
                    meta.setText(String.format("%s · Rating %.1f (%d reviews) · %s",
                            shop.address, shop.ratingAverage, shop.reviewCount, shop.workingHours));
                    delivery.setText(shop.deliveryAvailable
                            ? "Delivery available (PKR " + shop.deliveryCharge + ") · Services: " + shop.services
                            : "Counter pickup only · Services: " + shop.services);
                }

                @Override
                public void onError(String message) {
                    showToast(message);
                }
            });
        }

        findViewById(R.id.btnViewPricingTable).setOnClickListener(v -> {
            if (loadedShop == null) return;
            Intent intent = new Intent(this, ShopPricingTableActivity.class);
            intent.putExtra("shop_id", loadedShop.id);
            startActivity(intent);
        });

        findViewById(R.id.btnViewShopReviews).setOnClickListener(v -> {
            if (loadedShop == null) return;
            Intent intent = new Intent(this, ShopReviewsActivity.class);
            intent.putExtra("shop_id", loadedShop.id);
            startActivity(intent);
        });

        findViewById(R.id.btnChatShopkeeper).setOnClickListener(v -> {
            if (loadedShop == null) return;
            Intent intent = new Intent(this, ChatLaunchActivity.class);
            intent.putExtra("target_uid", loadedShop.ownerUid);
            intent.putExtra("target_name", loadedShop.name);
            startActivity(intent);
        });

        findViewById(R.id.btnStartOrderWithShop).setOnClickListener(v -> {
            if (loadedShop == null) return;
            OrderDraft draft = new OrderDraft();
            draft.shopId = loadedShop.id;
            draft.shopName = loadedShop.name;
            Intent intent = new Intent(this, ServiceConfigurationActivity.class);
            intent.putExtra("order_draft", draft);
            startActivity(intent);
        });
    }
}
