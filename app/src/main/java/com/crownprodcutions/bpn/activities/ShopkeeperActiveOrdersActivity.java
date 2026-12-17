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

public class ShopkeeperActiveOrdersActivity extends BaseBpnActivity {
    private final List<Order> activeOrders = new ArrayList<>();
    private OrderListAdapter adapter;
    private TextView emptyView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_active_orders);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackActiveOrders));

        emptyView = findViewById(R.id.textEmptyActiveOrders);
        RecyclerView recycler = findViewById(R.id.recyclerActiveShopOrders);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderListAdapter(activeOrders, order -> {
            Intent next = new Intent(this, ShopkeeperOrderFulfillmentActivity.class);
            next.putExtra("order_id", order.id);
            startActivity(next);
        });
        recycler.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadActiveOrders();
    }

    private void loadActiveOrders() {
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
                            .collection("orders")
                            .whereEqualTo("shopId", shopId)
                            .whereIn("status", Arrays.asList(
                                    "awaiting_payment",
                                    "payment_under_verification",
                                    "payment_approved",
                                    "accepted_by_shop",
                                    "processing",
                                    "ready_for_pickup",
                                    "out_for_delivery"
                            ))
                            .orderBy("updatedAt", Query.Direction.DESCENDING)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(snap -> {
                                activeOrders.clear();
                                for (DocumentSnapshot doc : snap.getDocuments()) {
                                    Order o = doc.toObject(Order.class);
                                    if (o != null) {
                                        o.id = doc.getId();
                                        activeOrders.add(o);
                                    }
                                }
                                adapter.notifyDataSetChanged();
                                setEmptyState(emptyView, activeOrders.isEmpty(), null);
                            })
                            .addOnFailureListener(e -> showToast("Error loading active orders: " + e.getMessage()));
                });
    }
}
