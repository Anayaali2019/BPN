package com.crownprodcutions.bpn.repositories;

import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.models.Order;
import com.crownprodcutions.bpn.models.OrderDraft;
import com.crownprodcutions.bpn.models.Quotation;
import com.crownprodcutions.bpn.utils.ApiClient;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OrderRepository {
    private static volatile OrderRepository instance;

    public interface OrderCallback {
        void onSuccess(Order order);
        void onError(String message);
    }

    public interface OrdersListCallback {
        void onLoaded(List<Order> orders);
        void onError(String message);
    }

    public interface QuotationCallback {
        void onSuccess(Quotation quotation);
        void onError(String message);
    }

    private OrderRepository() {}

    public static OrderRepository getInstance() {
        if (instance == null) {
            synchronized (OrderRepository.class) {
                if (instance == null) {
                    instance = new OrderRepository();
                }
            }
        }
        return instance;
    }

    public void createOrder(OrderDraft draft, OrderCallback callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("service", draft.service);
        body.put("shopId", draft.shopId);
        body.put("documentId", draft.documentId);
        body.put("paperSize", draft.paperSize);
        body.put("colorMode", draft.colorMode);
        body.put("sideMode", draft.sideMode);
        body.put("copies", draft.copies);
        body.put("pageSelection", draft.pageSelection);
        body.put("binding", draft.binding);
        body.put("lamination", draft.lamination);
        body.put("instructions", draft.instructions);
        body.put("fulfillmentType", draft.fulfillmentType);
        body.put("deliveryAddress", draft.deliveryAddress);

        ApiClient.post("/api/orders", body, true, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String resp) {
                JsonObject obj = JsonParser.parseString(resp).getAsJsonObject();
                Order order = ApiClient.getGson().fromJson(obj.get("order"), Order.class);
                callback.onSuccess(order);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void submitQuotation(String orderId, String notes, QuotationCallback callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("notes", notes);
        ApiClient.post("/api/orders/" + orderId + "/quotations", body, true, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String resp) {
                JsonObject obj = JsonParser.parseString(resp).getAsJsonObject();
                Quotation q = ApiClient.getGson().fromJson(obj.get("quotation"), Quotation.class);
                callback.onSuccess(q);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void acceptQuotation(String quotationId, OrderCallback callback) {
        ApiClient.post("/api/quotations/" + quotationId + "/accept", new HashMap<>(), true, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String resp) {
                JsonObject obj = JsonParser.parseString(resp).getAsJsonObject();
                Order order = ApiClient.getGson().fromJson(obj.get("order"), Order.class);
                callback.onSuccess(order);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public void transitionOrderStatus(String orderId, String nextStatus, OrderCallback callback) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", nextStatus);
        ApiClient.post("/api/orders/" + orderId + "/status", body, true, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String resp) {
                JsonObject obj = JsonParser.parseString(resp).getAsJsonObject();
                Order order = ApiClient.getGson().fromJson(obj.get("order"), Order.class);
                callback.onSuccess(order);
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    public ListenerRegistration listenCustomerOrders(String customerUid, int limit, OrdersListCallback callback) {
        return FirebaseManager.getInstance().getFirestore()
                .collection("orders")
                .whereEqualTo("customerUid", customerUid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        callback.onError(e.getMessage());
                        return;
                    }
                    List<Order> list = new ArrayList<>();
                    if (snapshots != null) {
                        for (int i = 0; i < snapshots.size(); i++) {
                            Order o = snapshots.getDocuments().get(i).toObject(Order.class);
                            if (o != null) {
                                o.id = snapshots.getDocuments().get(i).getId();
                                list.add(o);
                            }
                        }
                    }
                    callback.onLoaded(list);
                });
    }
}
