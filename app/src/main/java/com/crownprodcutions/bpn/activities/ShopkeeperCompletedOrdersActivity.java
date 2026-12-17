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
import java.util.List;

public class ShopkeeperCompletedOrdersActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shopkeeper_completed_orders);
        enforceRoleOrRedirect("shopkeeper");
        wireBackButton(findViewById(R.id.btnBackCompletedOrders));

        TextView emptyView = findViewById(R.id.textEmptyCompletedOrders);
        RecyclerView recycler = findViewById(R.id.recyclerCompletedShopOrders);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        List<Order> completedOrders = new ArrayList<>();
        OrderListAdapter adapter = new OrderListAdapter(completedOrders, order -> {
            Intent next = new Intent(this, OrderReceiptDetailsActivity.class);
            next.putExtra("order_id", order.id);
            startActivity(next);
        });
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
                            .collection("orders")
                            .whereEqualTo("shopId", shopId)
                            .whereEqualTo("status", "completed")
                            .orderBy("updatedAt", Query.Direction.DESCENDING)
                            .limit(50)
                            .get()
                            .addOnSuccessListener(snap -> {
                                completedOrders.clear();
                                for (DocumentSnapshot doc : snap.getDocuments()) {
                                    Order o = doc.toObject(Order.class);
                                    if (o != null) {
                                        o.id = doc.getId();
                                        completedOrders.add(o);
                                    }
                                }
                                adapter.notifyDataSetChanged();
                                setEmptyState(emptyView, completedOrders.isEmpty(), null);
                            })
                            .addOnFailureListener(e -> showToast("Error loading completed orders: " + e.getMessage()));
                });
    }
}
