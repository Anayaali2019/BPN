package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.ReviewAdapter;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.Review;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.ArrayList;
import java.util.List;

public class ShopkeeperReviewsActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_reviews);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackShopkeeperReviews));

        TextView emptyView = findViewById(R.id.textEmptyShopkeeperReviews);
        RecyclerView recycler = findViewById(R.id.recyclerShopkeeperReviews);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        List<Review> reviews = new ArrayList<>();
        ReviewAdapter adapter = new ReviewAdapter(reviews);
        recycler.setAdapter(adapter);

        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid == null) return;

        FirebaseManager.getInstance().getFirestore()
                .collection("shops")
                .whereEqualTo("ownerUid", uid)
                .limit(1)
                .get()
                .addOnSuccessListener(shopSnap -> {
                    if (shopSnap.isEmpty()) {
                        setEmptyState(emptyView, true, null);
                        return;
                    }
                    String shopId = shopSnap.getDocuments().get(0).getId();
                    FirebaseManager.getInstance().getFirestore()
                            .collection("reviews")
                            .whereEqualTo("shopId", shopId)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(snap -> {
                                reviews.clear();
                                for (DocumentSnapshot doc : snap.getDocuments()) {
                                    Review r = doc.toObject(Review.class);
                                    if (r != null) reviews.add(r);
                                }
                                adapter.notifyDataSetChanged();
                                setEmptyState(emptyView, reviews.isEmpty(), null);
                            })
                            .addOnFailureListener(e -> showToast("Failed to load reviews: " + e.getMessage()));
                });
    }
}
