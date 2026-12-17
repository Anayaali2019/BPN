package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.ShopListAdapter;
import com.crownprodcutions.bpn.managers.LocationManager;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.repositories.ShopRepository;
import java.util.ArrayList;
import java.util.List;

public class NearbyShopsMapActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_shops_map);
        wireBackButton(findViewById(R.id.btnBackNearby));

        TextView header = findViewById(R.id.textNearbyLocationHeader);
        ProgressBar progress = findViewById(R.id.progressNearby);
        RecyclerView recycler = findViewById(R.id.recyclerNearbyShops);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        List<Shop> list = new ArrayList<>();
        ShopListAdapter adapter = new ShopListAdapter(list, shop -> {
            Intent intent = new Intent(this, ShopDetailsActivity.class);
            intent.putExtra("shop_id", shop.id);
            startActivity(intent);
        });
        recycler.setAdapter(adapter);

        setLoadingState(progress, true);
        LocationManager.getInstance().getLastKnownLocation(this, new LocationManager.CoordinatesCallback() {
            @Override
            public void onLocationAvailable(double latitude, double longitude) {
                header.setText(String.format("Nearby Shops (%.3f, %.3f)", latitude, longitude));
                fetch(latitude, longitude, progress, list, adapter);
            }

            @Override
            public void onLocationUnavailable(String reason) {
                header.setText(reason);
                fetch(null, null, progress, list, adapter);
            }
        });
    }

    private void fetch(Double lat, Double lng, ProgressBar progress, List<Shop> list, ShopListAdapter adapter) {
        ShopRepository.getInstance().fetchActiveShops(null, null, lat, lng, new ShopRepository.ShopsCallback() {
            @Override
            public void onLoaded(List<Shop> shops) {
                runOnUiThread(() -> {
                    setLoadingState(progress, false);
                    list.clear();
                    list.addAll(shops);
                    adapter.notifyDataSetChanged();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setLoadingState(progress, false);
                    showToast(message);
                });
            }
        });
    }
}
