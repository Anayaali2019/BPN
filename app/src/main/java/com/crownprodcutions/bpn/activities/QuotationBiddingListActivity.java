package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.adapters.QuotationAdapter;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Quotation;
import com.google.firebase.firestore.ListenerRegistration;
import java.util.ArrayList;
import java.util.List;

public class QuotationBiddingListActivity extends BaseBpnActivity {
    private final List<Quotation> quotations = new ArrayList<>();
    private QuotationAdapter adapter;
    private ListenerRegistration listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long expiresAtMs = 0L;
    private TextView countdownView;

    private final Runnable timerTick = new Runnable() {
        @Override
        public void run() {
            if (expiresAtMs > 0) {
                long remSec = (expiresAtMs - System.currentTimeMillis()) / 1000;
                countdownView.setText(remSec > 0
                        ? String.format("Bidding closes in %02d:%02d", remSec / 60, remSec % 60)
                        : "Bidding window expired (server verified)");
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_quotation_bidding_list);
        wireBackButton(findViewById(R.id.btnBackQuotations));

        String orderId = getIntent().getStringExtra("order_id");
        countdownView = findViewById(R.id.textBidCountdown);
        TextView empty = findViewById(R.id.textEmptyQuotations);

        RecyclerView recycler = findViewById(R.id.recyclerQuotations);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new QuotationAdapter(quotations, q -> {
            Intent intent = new Intent(this, QuotationDetailsActivity.class);
            intent.putExtra("quotation_id", q.id);
            intent.putExtra("order_id", orderId);
            intent.putExtra("shop_name", q.shopName);
            intent.putExtra("total_amount", q.totalAmount);
            intent.putExtra("notes", q.notes);
            startActivity(intent);
        });
        recycler.setAdapter(adapter);

        findViewById(R.id.btnCompareQuotations).setOnClickListener(v -> {
            Intent intent = new Intent(this, QuotationComparisonActivity.class);
            intent.putExtra("order_id", orderId);
            startActivity(intent);
        });

        if (orderId != null) {
            FirebaseManager.getInstance().getFirestore().collection("orders").document(orderId).get()
                    .addOnSuccessListener(doc -> {
                        Long exp = doc.getLong("biddingExpiresAt");
                        if (exp != null) expiresAtMs = exp;
                    });

            listener = FirebaseManager.getInstance().getFirestore().collection("quotations")
                    .whereEqualTo("orderId", orderId)
                    .addSnapshotListener((snap, e) -> {
                        if (snap == null) return;
                        quotations.clear();
                        for (int i = 0; i < snap.size(); i++) {
                            Quotation q = snap.getDocuments().get(i).toObject(Quotation.class);
                            if (q != null) {
                                q.id = snap.getDocuments().get(i).getId();
                                quotations.add(q);
                            }
                        }
                        adapter.notifyDataSetChanged();
                        setEmptyState(empty, quotations.isEmpty(), null);
                    });
        }
        handler.post(timerTick);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(timerTick);
        if (listener != null) listener.remove();
    }
}
