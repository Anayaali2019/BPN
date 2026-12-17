package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.ShopListAdapter;
import com.crownprodcutions.bpn.models.OrderDraft;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.repositories.ShopRepository;
import java.util.ArrayList;
import java.util.List;

public class ShopDiscoveryActivity extends BaseBpnActivity {
    private final List<Shop> shopsList = new ArrayList<>();
    private ShopListAdapter adapter;
    private ProgressBar progress;
    private TextView emptyText;
    private String activeServiceFilter = "";
    private String searchQuery = "";
    private OrderDraft pendingDraft;

    private final ActivityResultLauncher<Intent> filterLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    activeServiceFilter = result.getData().getStringExtra("service_filter");
                    loadShops();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_discovery);
        wireBackButton(findViewById(R.id.btnBackDiscovery));

        pendingDraft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (pendingDraft != null && pendingDraft.service != null) {
            activeServiceFilter = pendingDraft.service;
        }

        progress = findViewById(R.id.progressShops);
        emptyText = findViewById(R.id.textEmptyShops);
        EditText editSearch = findViewById(R.id.editSearchShops);

        RecyclerView recycler = findViewById(R.id.recyclerShops);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ShopListAdapter(shopsList, shop -> {
            if (pendingDraft != null) {
                pendingDraft.shopId = shop.id;
                pendingDraft.shopName = shop.name;
                Intent next = new Intent(this, PrintOptionsActivity.class);
                next.putExtra("order_draft", pendingDraft);
                startActivity(next);
            } else {
                Intent next = new Intent(this, ShopDetailsActivity.class);
                next.putExtra("shop_id", shop.id);
                startActivity(next);
            }
        });
        recycler.setAdapter(adapter);

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString().trim();
                loadShops();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btnOpenFilters).setOnClickListener(v ->
                filterLauncher.launch(new Intent(this, ShopFilterActivity.class)));
        findViewById(R.id.btnNearbyShopsView).setOnClickListener(v ->
                startActivity(new Intent(this, NearbyShopsMapActivity.class)));

        loadShops();
    }

    private void loadShops() {
        setLoadingState(progress, true);
        ShopRepository.getInstance().fetchActiveShops(activeServiceFilter, searchQuery, null, null,
                new ShopRepository.ShopsCallback() {
                    @Override
                    public void onLoaded(List<Shop> shops) {
                        runOnUiThread(() -> {
                            setLoadingState(progress, false);
                            shopsList.clear();
                            shopsList.addAll(shops);
                            adapter.notifyDataSetChanged();
                            setEmptyState(emptyText, shopsList.isEmpty(), null);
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
