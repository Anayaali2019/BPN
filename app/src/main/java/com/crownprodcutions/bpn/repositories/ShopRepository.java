package com.crownprodcutions.bpn.repositories;

import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Shop;
import com.crownprodcutions.bpn.utils.ApiClient;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.SetOptions;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ShopRepository {
    private static volatile ShopRepository instance;

    public interface ShopsCallback {
        void onLoaded(List<Shop> shops);
        void onError(String message);
    }

    public interface SingleShopCallback {
        void onLoaded(Shop shop);
        void onError(String message);
    }

    private ShopRepository() {}

    public static ShopRepository getInstance() {
        if (instance == null) {
            synchronized (ShopRepository.class) {
                if (instance == null) {
                    instance = new ShopRepository();
                }
            }
        }
        return instance;
    }

    public void fetchActiveShops(String serviceFilter, String query, Double lat, Double lng, ShopsCallback callback) {
        StringBuilder path = new StringBuilder("/api/shops?");
        if (serviceFilter != null && !serviceFilter.isEmpty()) {
            path.append("service=").append(serviceFilter).append("&");
        }
        if (query != null && !query.isEmpty()) {
            path.append("q=").append(query).append("&");
        }
        if (lat != null && lng != null) {
            path.append("lat=").append(lat).append("&lng=").append(lng);
        }
        ApiClient.get(path.toString(), false, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String body) {
                JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
                JsonArray arr = obj.getAsJsonArray("shops");
                List<Shop> list = new ArrayList<>();
                for (JsonElement el : arr) {
                    list.add(ApiClient.getGson().fromJson(el, Shop.class));
                }
                callback.onLoaded(list);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void fetchShopById(String shopId, SingleShopCallback callback) {
        FirebaseManager.getInstance().getFirestore()
                .collection("shops")
                .document(shopId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        callback.onError("Shop not found.");
                        return;
                    }
                    callback.onLoaded(mapSnapshot(doc));
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void saveShopProfile(Shop shop, Runnable onSuccess, ShopsCallback onError) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("ownerUid", shop.ownerUid);
        payload.put("ownerName", shop.ownerName);
        payload.put("name", shop.name);
        payload.put("contactPhone", shop.contactPhone);
        payload.put("address", shop.address);
        payload.put("city", shop.city);
        payload.put("latitude", shop.latitude);
        payload.put("longitude", shop.longitude);
        payload.put("services", shop.services);
        payload.put("isOpen", shop.isOpen);
        payload.put("workingHours", shop.workingHours);
        payload.put("deliveryAvailable", shop.deliveryAvailable);
        payload.put("deliveryCharge", shop.deliveryCharge);
        payload.put("bindingCharge", shop.bindingCharge);
        payload.put("laminationCharge", shop.laminationCharge);
        payload.put("pricing", shop.pricing);
        payload.put("updatedAt", FieldValue.serverTimestamp());

        FirebaseManager.getInstance().getFirestore()
                .collection("shops")
                .document(shop.id)
                .set(payload, SetOptions.merge())
                .addOnSuccessListener(unused -> onSuccess.run())
                .addOnFailureListener(e -> onError.onError(e.getMessage()));
    }

    @SuppressWarnings("unchecked")
    private Shop mapSnapshot(DocumentSnapshot doc) {
        Shop s = new Shop();
        s.id = doc.getId();
        s.ownerUid = doc.getString("ownerUid");
        s.ownerName = doc.getString("ownerName");
        s.name = doc.getString("name");
        s.contactPhone = doc.getString("contactPhone");
        s.address = doc.getString("address");
        s.city = doc.getString("city");
        Double lat = doc.getDouble("latitude");
        Double lng = doc.getDouble("longitude");
        s.latitude = lat != null ? lat : 0.0;
        s.longitude = lng != null ? lng : 0.0;
        s.workingHours = doc.getString("workingHours");
        Boolean open = doc.getBoolean("isOpen");
        s.isOpen = open != null && open;
        Boolean deliv = doc.getBoolean("deliveryAvailable");
        s.deliveryAvailable = deliv != null && deliv;
        Double dc = doc.getDouble("deliveryCharge");
        s.deliveryCharge = dc != null ? dc : 0.0;
        Double bc = doc.getDouble("bindingCharge");
        s.bindingCharge = bc != null ? bc : 0.0;
        Double lc = doc.getDouble("laminationCharge");
        s.laminationCharge = lc != null ? lc : 0.0;
        Double avg = doc.getDouble("ratingAverage");
        s.ratingAverage = avg != null ? avg : 0.0;
        Long rc = doc.getLong("reviewCount");
        s.reviewCount = rc != null ? rc.intValue() : 0;
        Object servicesObj = doc.get("services");
        if (servicesObj instanceof List) {
            s.services = (List<String>) servicesObj;
        }
        Object pricingObj = doc.get("pricing");
        if (pricingObj instanceof Map) {
            Map<String, Object> rawMap = (Map<String, Object>) pricingObj;
            for (Map.Entry<String, Object> entry : rawMap.entrySet()) {
                if (entry.getValue() instanceof Number) {
                    s.pricing.put(entry.getKey(), ((Number) entry.getValue()).doubleValue());
                }
            }
        }
        return s;
    }
}
