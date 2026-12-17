package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.ReviewAdapter;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Review;
import java.util.ArrayList;
import java.util.List;

public class ShopReviewsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_reviews);
        wireBackButton(findViewById(R.id.btnBackReviews));

        String shopId = getIntent().getStringExtra("shop_id");
        TextView empty = findViewById(R.id.textEmptyReviews);
        RecyclerView recycler = findViewById(R.id.recyclerShopReviews);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        List<Review> list = new ArrayList<>();
        ReviewAdapter adapter = new ReviewAdapter(list);
        recycler.setAdapter(adapter);

        if (shopId == null) return;
        FirebaseManager.getInstance().getFirestore()
                .collection("reviews")
                .whereEqualTo("shopId", shopId)
                .limit(30)
                .get()
                .addOnSuccessListener(snap -> {
                    list.clear();
                    for (int i = 0; i < snap.size(); i++) {
                        Review r = snap.getDocuments().get(i).toObject(Review.class);
                        if (r != null) list.add(r);
                    }
                    adapter.notifyDataSetChanged();
                    setEmptyState(empty, list.isEmpty(), null);
                });
    }
}
