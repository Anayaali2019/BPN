package com.crownprodcutions.bpn.repositories;

import android.content.Context;
import com.crownprodcutions.bpn.managers.FirebaseManager;
import com.crownprodcutions.bpn.managers.SessionManager;
import com.crownprodcutions.bpn.models.User;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import java.util.HashMap;
import java.util.Map;

public class UserRepository {
    private static volatile UserRepository instance;

    public interface UserCallback {
        void onLoaded(User user);
        void onNotFound();
        void onError(String message);
    }

    private UserRepository() {}

    public static UserRepository getInstance() {
        if (instance == null) {
            synchronized (UserRepository.class) {
                if (instance == null) {
                    instance = new UserRepository();
                }
            }
        }
        return instance;
    }

    public void fetchUserProfile(Context context, String uid, boolean forceRefresh, UserCallback callback) {
        if (!forceRefresh) {
            User cached = SessionManager.getInstance().getCachedUser(context);
            if (cached != null && uid.equals(cached.uid)) {
                callback.onLoaded(cached);
                return;
            }
        }
        FirebaseFirestore db = FirebaseManager.getInstance().getFirestore();
        db.collection("users").document(uid).get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onNotFound();
                        return;
                    }
                    User user = mapSnapshotToUser(snapshot);
                    SessionManager.getInstance().cacheUser(context, user);
                    callback.onLoaded(user);
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void registerUserProfile(
            Context context,
            FirebaseUser firebaseUser,
            String role,
            String phone,
            UserCallback callback
    ) {
        String safeRole = "shopkeeper".equalsIgnoreCase(role) ? "shopkeeper" : "customer";
        String initialStatus = "shopkeeper".equals(safeRole) ? "pending_review" : "active";

        Map<String, Object> data = new HashMap<>();
        data.put("uid", firebaseUser.getUid());
        data.put("fullName", firebaseUser.getDisplayName() != null ? firebaseUser.getDisplayName() : "BPN User");
        data.put("email", firebaseUser.getEmail() != null ? firebaseUser.getEmail() : "");
        data.put("profileImageUrl", firebaseUser.getPhotoUrl() != null ? firebaseUser.getPhotoUrl().toString() : "");
        data.put("role", safeRole);
        data.put("status", initialStatus);
        data.put("phone", phone != null ? phone.trim() : "");
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("lastLoginAt", FieldValue.serverTimestamp());

        FirebaseManager.getInstance().getFirestore()
                .collection("users")
                .document(firebaseUser.getUid())
                .set(data, SetOptions.merge())
                .addOnSuccessListener(unused -> fetchUserProfile(context, firebaseUser.getUid(), true, callback))
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }

    public void updateLastLoginAndFcm(String uid, String fcmToken) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("lastLoginAt", FieldValue.serverTimestamp());
        if (fcmToken != null && !fcmToken.isEmpty()) {
            updates.put("fcmToken", fcmToken);
        }
        FirebaseManager.getInstance().getFirestore()
                .collection("users")
                .document(uid)
                .set(updates, SetOptions.merge());
    }

    private User mapSnapshotToUser(DocumentSnapshot doc) {
        User user = new User();
        user.uid = doc.getId();
        user.fullName = doc.getString("fullName");
        user.email = doc.getString("email");
        user.profileImageUrl = doc.getString("profileImageUrl");
        user.role = doc.getString("role");
        user.status = doc.getString("status");
        user.phone = doc.getString("phone");
        return user;
    }
}
