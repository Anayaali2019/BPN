package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.OrderListAdapter;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.repositories.OrderRepository;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;

public class CustomerOrdersListActivity extends BaseBpnActivity {
    private ListenerRegistration listener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_orders_list);
        wireBackButton(findViewById(R.id.btnBackOrdersList));

        TextView empty = findViewById(R.id.textEmptyCustomerOrders);
        RecyclerView recycler = findViewById(R.id.recyclerCustomerOrders);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        List<Order> list = new ArrayList<>();
        OrderListAdapter adapter = new OrderListAdapter(list, order -> {
            Intent next = new Intent(this, OrderTrackingActivity.class);
            next.putExtra("order_id", order.id);
            startActivity(next);
        });
        recycler.setAdapter(adapter);

        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid == null) return;
        listener = OrderRepository.getInstance().listenCustomerOrders(uid, 50,
                new OrderRepository.OrdersListCallback() {
                    @Override
                    public void onLoaded(List<Order> orders) {
                        list.clear();
                        list.addAll(orders);
                        adapter.notifyDataSetChanged();
                        setEmptyState(empty, list.isEmpty(), null);
                    }

                    @Override
                    public void onError(String message) {
                        showToast(message);
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (listener != null) listener.remove();
    }
}
