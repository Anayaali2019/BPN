package com.crownprodcutions.bpn.managers;

import android.content.Context;
import android.content.SharedPreferences;
import com.crownprodcutions.bpn.models.PlatformConfig;
import com.crownprodcutions.bpn.utils.ApiClient;

public class AppConfigurationManager {
    private static final String PREFS = "bpn_platform_config_cache";
    private static final String KEY_JSON = "platform_config_json";
    private static volatile AppConfigurationManager instance;
    private PlatformConfig cachedConfig = new PlatformConfig();

    private AppConfigurationManager() {}

    public static AppConfigurationManager getInstance() {
        if (instance == null) {
            synchronized (AppConfigurationManager.class) {
                if (instance == null) {
                    instance = new AppConfigurationManager();
                }
            }
        }
        return instance;
    }

    public PlatformConfig getConfig(Context context) {
        if (cachedConfig.platformName == null) {
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String json = prefs.getString(KEY_JSON, null);
            if (json != null) {
                PlatformConfig loaded = ApiClient.getGson().fromJson(json, PlatformConfig.class);
                if (loaded != null) {
                    cachedConfig = loaded;
                }
            }
        }
        return cachedConfig;
    }

    public void refreshAsync(Context context) {
        ApiClient.get("/api/config/platform", false, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String body) {
                PlatformConfig loaded = ApiClient.getGson().fromJson(body, PlatformConfig.class);
                if (loaded != null) {
                    cachedConfig = loaded;
                    context.getApplicationContext()
                            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                            .edit()
                            .putString(KEY_JSON, body)
                            .apply();
                }
            }

            @Override
            public void onError(String message) {
                // Keep cached configuration on transient network failure
            }
        });
    }
}
