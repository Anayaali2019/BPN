package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.RatingBar;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.utils.ApiClient;
import java.util.HashMap;
import java.util.Map;

public class SubmitReviewActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_submit_review);
        wireBackButton(findViewById(R.id.btnBackSubmitReview));

        String orderId = getIntent().getStringExtra("order_id");
        RatingBar ratingBar = findViewById(R.id.ratingBarOrder);
        EditText editFeedback = findViewById(R.id.editReviewFeedback);

        findViewById(R.id.btnSubmitReviewFinal).setOnClickListener(v -> {
            Map<String, Object> body = new HashMap<>();
            body.put("orderId", orderId);
            body.put("rating", (int) ratingBar.getRating());
            body.put("comment", editFeedback.getText().toString().trim());
            ApiClient.post("/api/reviews", body, true, new ApiClient.ApiCallback() {
                @Override
                public void onSuccess(String resp) {
                    showToast("Review submitted. Thank you!");
                    runOnUiThread(() -> finish());
                }

                @Override
                public void onError(String message) {
                    showToast(message);
                }
            });
        });
    }
}
