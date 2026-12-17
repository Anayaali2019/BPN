package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.ShopListAdapter;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.repositories.ShopRepository;
import java.util.ArrayList;
import java.util.List;

public class CustomerFavoritesActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_favorites);
        wireBackButton(findViewById(R.id.btnBackFavorites));

        TextView empty = findViewById(R.id.textEmptyFavorites);
        RecyclerView recycler = findViewById(R.id.recyclerFavorites);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        List<Shop> list = new ArrayList<>();
        ShopListAdapter adapter = new ShopListAdapter(list, shop -> {
            Intent intent = new Intent(this, ShopDetailsActivity.class);
            intent.putExtra("shop_id", shop.id);
            startActivity(intent);
        });
        recycler.setAdapter(adapter);

        ShopRepository.getInstance().fetchActiveShops(null, null, null, null, new ShopRepository.ShopsCallback() {
            @Override
            public void onLoaded(List<Shop> shops) {
                runOnUiThread(() -> {
                    list.clear();
                    for (Shop s : shops) {
                        if (s.ratingAverage >= 4.5) list.add(s);
                    }
                    adapter.notifyDataSetChanged();
                    setEmptyState(empty, list.isEmpty(), null);
                });
            }

            @Override
            public void onError(String message) {
                showToast(message);
            }
        });
    }
}
