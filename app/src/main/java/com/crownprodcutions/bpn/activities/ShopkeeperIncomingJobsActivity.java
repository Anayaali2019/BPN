package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.OrderListAdapter;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.Order;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ShopkeeperIncomingJobsActivity extends BaseBpnActivity {
    private final List<Order> incomingJobs = new ArrayList<>();
    private OrderListAdapter adapter;
    private TextView emptyView;
    private String myShopId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_incoming_jobs);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackIncomingJobs));

        emptyView = findViewById(R.id.textEmptyIncomingJobs);
        RecyclerView recycler = findViewById(R.id.recyclerIncomingJobs);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderListAdapter(incomingJobs, order -> {
            Intent next = new Intent(this, ShopkeeperJobDetailsActivity.class);
            next.putExtra("order_id", order.id);
            startActivity(next);
        });
        recycler.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        resolveShopAndLoadJobs();
    }

    private void resolveShopAndLoadJobs() {
        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid == null) return;

        FirebaseManager.getInstance().getFirestore()
                .collection("shops")
                .whereEqualTo("ownerUid", uid)
                .limit(1)
                .get()
                .addOnSuccessListener(shopSnap -> {
                    myShopId = shopSnap.isEmpty() ? null : shopSnap.getDocuments().get(0).getId();
                    loadOpenJobs();
                })
                .addOnFailureListener(e -> loadOpenJobs());
    }

    private void loadOpenJobs() {
        FirebaseManager.getInstance().getFirestore()
                .collection("orders")
                .whereIn("status", Arrays.asList("submitted", "awaiting_quotation", "awaiting_customer_selection"))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .get()
                .addOnSuccessListener(snap -> {
                    incomingJobs.clear();
                    long now = System.currentTimeMillis();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Order o = doc.toObject(Order.class);
                        if (o == null) continue;
                        o.id = doc.getId();
                        boolean targetedToOtherShop = o.shopId != null && !o.shopId.isEmpty()
                                && myShopId != null && !myShopId.equals(o.shopId);
                        boolean expired = o.biddingExpiresAt != null && now > o.biddingExpiresAt;
                        if (!targetedToOtherShop && !expired) {
                            incomingJobs.add(o);
                        }
                    }
                    adapter.notifyDataSetChanged();
                    setEmptyState(emptyView, incomingJobs.isEmpty(), null);
                })
                .addOnFailureListener(e -> {
                    setEmptyState(emptyView, true, "Unable to load incoming jobs: " + e.getMessage());
                    showToast("Error loading jobs: " + e.getMessage());
                });
    }
}
