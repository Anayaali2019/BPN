package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.repositories.ShopRepository;
import java.util.Map;

public class ShopPricingTableActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_pricing_table);
        wireBackButton(findViewById(R.id.btnBackPricingTable));

        TextView body = findViewById(R.id.textPricingMatrixBody);
        String shopId = getIntent().getStringExtra("shop_id");
        if (shopId == null) return;

        ShopRepository.getInstance().fetchShopById(shopId, new ShopRepository.SingleShopCallback() {
            @Override
            public void onLoaded(Shop shop) {
                StringBuilder sb = new StringBuilder();
                for (Map.Entry<String, Double> entry : shop.pricing.entrySet()) {
                    sb.append(entry.getKey()).append(" : PKR ").append(entry.getValue()).append(" / page\n");
                }
                sb.append("\nBinding: PKR ").append(shop.bindingCharge);
                sb.append("\nLamination: PKR ").append(shop.laminationCharge);
                sb.append("\nDelivery: PKR ").append(shop.deliveryCharge);
                body.setText(sb.toString());
            }

            @Override
            public void onError(String message) {
                showToast(message);
            }
        });
    }
}
