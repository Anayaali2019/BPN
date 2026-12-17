package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.EditText;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.User;
import com.google.firebase.firestore.FieldValue;
import java.util.HashMap;
import java.util.Map;

public class ReportIssueActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report_issue);
        wireBackButton(findViewById(R.id.btnBackReportIssue));

        EditText reason = findViewById(R.id.editIssueReason);
        EditText details = findViewById(R.id.editIssueDetails);

        findViewById(R.id.btnSubmitReportIssue).setOnClickListener(v -> {
            String r = reason.getText().toString().trim();
            String d = details.getText().toString().trim();
            if (r.isEmpty() || d.isEmpty()) {
                showToast("Enter both reason and issue details.");
                return;
            }
            User current = SessionManager.getInstance().getCachedUser(this);
            Map<String, Object> payload = new HashMap<>();
            payload.put("targetType", "order");
            payload.put("targetId", getIntent().getStringExtra("order_id") != null ? getIntent().getStringExtra("order_id") : "general");
            payload.put("targetName", "Support Ticket");
            payload.put("reporterUid", current != null ? current.uid : "");
            payload.put("reporterName", current != null ? current.fullName : "Customer");
            payload.put("reason", r);
            payload.put("details", d);
            payload.put("status", "open");
            payload.put("createdAt", FieldValue.serverTimestamp());

            FirebaseManager.getInstance().getFirestore().collection("reports").add(payload)
                    .addOnSuccessListener(ref -> {
                        showToast("Report submitted to BPN administration.");
                        finish();
                    })
                    .addOnFailureListener(e -> showToast(e.getMessage()));
        });
    }
}
