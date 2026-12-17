package com.crownprodcutions.bpn.managers;

import android.content.Context;
import android.content.SharedPreferences;
import com.crownprodcutions.bpn.models.User;
import com.google.gson.Gson;

public class SessionManager {
    private static final String PREFS_NAME = "bpn_session_prefs";
    private static final String KEY_CACHED_USER = "cached_user_json";
    private static volatile SessionManager instance;
    private final Gson gson = new Gson();
    private User memoryUser;

    private SessionManager() {}

    public static SessionManager getInstance() {
        if (instance == null) {
            synchronized (SessionManager.class) {
                if (instance == null) {
                    instance = new SessionManager();
                }
            }
        }
        return instance;
    }

    public void cacheUser(Context context, User user) {
        this.memoryUser = user;
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_CACHED_USER, gson.toJson(user)).apply();
    }

    public User getCachedUser(Context context) {
        if (memoryUser != null) {
            return memoryUser;
        }
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String json = prefs.getString(KEY_CACHED_USER, null);
        if (json == null || json.isEmpty()) {
            return null;
        }
        memoryUser = gson.fromJson(json, User.class);
        return memoryUser;
    }

    public String getCurrentUid() {
        if (FirebaseManager.getInstance().getAuth().getCurrentUser() != null) {
            return FirebaseManager.getInstance().getAuth().getCurrentUser().getUid();
        }
        return memoryUser != null ? memoryUser.uid : null;
    }

    public void clearSession(Context context) {
        memoryUser = null;
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }
}
