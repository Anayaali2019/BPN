package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.OrderListAdapter;
import com.crownprodcutions.bpn.managers.AdConfigurationManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.models.OrderDraft;
import com.crownprodcutions.bpn.models.User;
import com.crownprodcutions.bpn.repositories.OrderRepository;
import com.crownprodcutions.bpn.utils.TimeGreetingHelper;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;

public class CustomerDashboardActivity extends BaseBpnActivity {
    private String selectedService = "PRINT";
    private Button btnPrint;
    private Button btnPhotocopy;
    private ProgressBar progressRecent;
    private TextView textEmptyRecent;
    private final List<Order> recentOrders = new ArrayList<>();
    private OrderListAdapter adapter;
    private ListenerRegistration ordersListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        enforceRoleOrRedirect("customer");
        setContentView(R.layout.activity_customer_dashboard);

        TextView textGreeting = findViewById(R.id.textGreeting);
        TextView textName = findViewById(R.id.textCustomerName);
        btnPrint = findViewById(R.id.btnSelectPrint);
        btnPhotocopy = findViewById(R.id.btnSelectPhotocopy);
        progressRecent = findViewById(R.id.progressRecentJobs);
        textEmptyRecent = findViewById(R.id.textEmptyRecentJobs);

        textGreeting.setText(TimeGreetingHelper.getGreetingForCurrentTime());
        User user = SessionManager.getInstance().getCachedUser(this);
        if (user != null && user.fullName != null) {
            textName.setText(user.fullName);
        }

        btnPrint.setOnClickListener(v -> selectService("PRINT"));
        btnPhotocopy.setOnClickListener(v -> selectService("PHOTOCOPY"));

        findViewById(R.id.btnDashboardNext).setOnClickListener(v -> {
            OrderDraft draft = new OrderDraft();
            draft.service = selectedService;
            Intent intent = new Intent(this, DocumentUploadActivity.class);
            intent.putExtra("order_draft", draft);
            startActivity(intent);
        });

        findViewById(R.id.btnExploreShops).setOnClickListener(v ->
                startActivity(new Intent(this, ShopDiscoveryActivity.class)));
        findViewById(R.id.btnAllOrders).setOnClickListener(v ->
                startActivity(new Intent(this, CustomerOrdersListActivity.class)));
        findViewById(R.id.btnCustomerProfile).setOnClickListener(v ->
                startActivity(new Intent(this, CustomerProfileActivity.class)));
        findViewById(R.id.btnCustomerNotifications).setOnClickListener(v ->
                startActivity(new Intent(this, NotificationsListActivity.class)));

        RecyclerView recycler = findViewById(R.id.recyclerRecentJobs);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderListAdapter(recentOrders, order -> {
            Intent intent = new Intent(this, OrderTrackingActivity.class);
            intent.putExtra("order_id", order.id);
            startActivity(intent);
        });
        recycler.setAdapter(adapter);

        FrameLayout adContainer = findViewById(R.id.adBannerContainer);
        AdConfigurationManager.getInstance().loadBannerInto(this, adContainer, false);

        loadRecentJobs();
    }

    private void selectService(String service) {
        this.selectedService = service;
        boolean isPrint = "PRINT".equals(service);
        btnPrint.setBackgroundResource(isPrint ? R.drawable.bg_card_gold_border : R.drawable.bg_card_navy);
        btnPrint.setTextColor(getColor(isPrint ? R.color.bpn_gold : R.color.bpn_white));
        btnPhotocopy.setBackgroundResource(!isPrint ? R.drawable.bg_card_gold_border : R.drawable.bg_card_navy);
        btnPhotocopy.setTextColor(getColor(!isPrint ? R.color.bpn_gold : R.color.bpn_white));
    }

    private void loadRecentJobs() {
        String uid = SessionManager.getInstance().getCurrentUid();
        if (uid == null) return;
        setLoadingState(progressRecent, true);
        ordersListener = OrderRepository.getInstance().listenCustomerOrders(uid, 10,
                new OrderRepository.OrdersListCallback() {
                    @Override
                    public void onLoaded(List<Order> orders) {
                        setLoadingState(progressRecent, false);
                        recentOrders.clear();
                        recentOrders.addAll(orders);
                        adapter.notifyDataSetChanged();
                        setEmptyState(textEmptyRecent, recentOrders.isEmpty(), null);
                    }

                    @Override
                    public void onError(String message) {
                        setLoadingState(progressRecent, false);
                        showToast(message);
                    }
                });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ordersListener != null) {
            ordersListener.remove();
            ordersListener = null;
        }
    }
}
