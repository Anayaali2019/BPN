package com.crownprodcutions.bpn.utils;

import com.crownprodcutions.bpn.BuildConfig;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.Gson;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public final class ApiClient {
    public static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final OkHttpClient CLIENT = new OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(45, TimeUnit.SECONDS)
            .build();
    private static final Gson GSON = new Gson();

    private ApiClient() {}

    public static OkHttpClient getHttpClient() {
        return CLIENT;
    }

    public static Gson getGson() {
        return GSON;
    }

    public static String baseUrl() {
        return BuildConfig.BPN_API_BASE_URL;
    }

    public interface ApiCallback {
        void onSuccess(String body);
        void onError(String message);
    }

    public static void get(String path, boolean requiresAuth, ApiCallback callback) {
        execute("GET", path, null, requiresAuth, callback);
    }

    public static void post(String path, Object payload, boolean requiresAuth, ApiCallback callback) {
        String json = payload == null ? "{}" : GSON.toJson(payload);
        execute("POST", path, RequestBody.create(json, JSON), requiresAuth, callback);
    }

    private static void execute(
            String method,
            String path,
            RequestBody body,
            boolean requiresAuth,
            ApiCallback callback
    ) {
        FirebaseUser currentUser = FirebaseManager.getInstance().getAuth().getCurrentUser();
        if (requiresAuth && currentUser == null) {
            callback.onError("User session expired. Please sign in again.");
            return;
        }
        if (currentUser != null) {
            currentUser.getIdToken(false).addOnSuccessListener(result -> {
                sendRequest(method, path, body, result.getToken(), callback);
            }).addOnFailureListener(e -> {
                if (requiresAuth) {
                    callback.onError("Unable to verify Firebase authentication token.");
                } else {
                    sendRequest(method, path, body, null, callback);
                }
            });
        } else {
            sendRequest(method, path, body, null, callback);
        }
    }

    private static void sendRequest(
            String method,
            String path,
            RequestBody body,
            String bearerToken,
            ApiCallback callback
    ) {
        new Thread(() -> {
            Request.Builder builder = new Request.Builder()
                    .url(baseUrl() + path)
                    .method(method, body);
            if (bearerToken != null) {
                builder.addHeader("Authorization", "Bearer " + bearerToken);
            }
            try (Response response = CLIENT.newCall(builder.build()).execute()) {
                String respBody = response.body() != null ? response.body().string() : "";
                if (response.isSuccessful()) {
                    callback.onSuccess(respBody);
                } else {
                    callback.onError("Server error (" + response.code() + "): " + respBody);
                }
            } catch (IOException ex) {
                callback.onError("Network error: " + ex.getMessage());
            }
        }).start();
    }
}
