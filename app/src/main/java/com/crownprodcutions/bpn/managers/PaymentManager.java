package com.crownprodcutions.bpn.managers;

import com.crownprodcutions.bpn.models.Payment;
import com.crownprodcutions.bpn.utils.ApiClient;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;

public class PaymentManager {
    private static volatile PaymentManager instance;

    public interface PaymentCallback {
        void onSubmitted(Payment payment);
        void onError(String message);
    }

    private PaymentManager() {}

    public static PaymentManager getInstance() {
        if (instance == null) {
            synchronized (PaymentManager.class) {
                if (instance == null) {
                    instance = new PaymentManager();
                }
            }
        }
        return instance;
    }

    // Submits manual bank transfer receipt for Admin verification (never auto-approves)
    public void submitBankTransferReceipt(
            String orderId,
            String bankName,
            String bankReference,
            String receiptFileId,
            PaymentCallback callback
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("orderId", orderId);
        body.put("bankName", bankName);
        body.put("bankReference", bankReference);
        body.put("receiptFileId", receiptFileId);

        ApiClient.post("/api/payments/submit", body, true, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String resp) {
                JsonObject obj = JsonParser.parseString(resp).getAsJsonObject();
                Payment payment = ApiClient.getGson().fromJson(obj.get("payment"), Payment.class);
                callback.onSubmitted(payment);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }
}
