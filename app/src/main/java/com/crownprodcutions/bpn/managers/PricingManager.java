package com.crownprodcutions.bpn.managers;

import com.crownprodcutions.bpn.models.OrderDraft;
import com.crownprodcutions.bpn.utils.ApiClient;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;

public class PricingManager {
    private static volatile PricingManager instance;

    public interface EstimateCallback {
        void onCalculated(double totalAmount, String pricingKey, String currency);
        void onError(String message);
    }

    private PricingManager() {}

    public static PricingManager getInstance() {
        if (instance == null) {
            synchronized (PricingManager.class) {
                if (instance == null) {
                    instance = new PricingManager();
                }
            }
        }
        return instance;
    }

    public String buildPricingKey(String paperSize, String sideMode, String colorMode) {
        return paperSize.toLowerCase() + "-" + sideMode + "-" + colorMode;
    }

    // Always requests server-validated calculation from shop pricing config; never trusts hardcoded client prices
    public void requestServerEstimate(OrderDraft draft, EstimateCallback callback) {
        if (draft.shopId == null || draft.pageCount == null || draft.pageCount <= 0) {
            callback.onError("Shop and verified page count are required for price estimation.");
            return;
        }
        Map<String, Object> body = new HashMap<>();
        body.put("shopId", draft.shopId);
        body.put("paperSize", draft.paperSize);
        body.put("colorMode", draft.colorMode);
        body.put("sideMode", draft.sideMode);
        body.put("pageCount", draft.pageCount);
        body.put("copies", draft.copies);
        body.put("binding", draft.binding);
        body.put("lamination", draft.lamination);
        body.put("fulfillmentType", draft.fulfillmentType);

        ApiClient.post("/api/pricing/estimate", body, false, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String resp) {
                JsonObject obj = JsonParser.parseString(resp).getAsJsonObject();
                JsonObject breakdown = obj.getAsJsonObject("breakdown");
                double total = breakdown.get("totalAmount").getAsDouble();
                String key = breakdown.get("pricingKey").getAsString();
                String currency = obj.has("currency") ? obj.get("currency").getAsString() : "PKR";
                callback.onCalculated(total, key, currency);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }
}
