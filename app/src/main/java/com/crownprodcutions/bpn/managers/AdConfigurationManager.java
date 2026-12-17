package com.crownprodcutions.bpn.managers;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.ViewGroup;
import com.crownprodcutions.bpn.models.AdConfig;
import com.crownprodcutions.bpn.utils.ApiClient;
import com.google.android.gms.ads.AdListener;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdSize;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.MobileAds;

public class AdConfigurationManager {
    private static final String PREFS = "bpn_ad_config_cache";
    private static final String KEY_JSON = "ad_config_json";
    private static volatile AdConfigurationManager instance;
    private AdConfig cachedConfig = new AdConfig();
    private boolean adsInitialized = false;

    private AdConfigurationManager() {}

    public static AdConfigurationManager getInstance() {
        if (instance == null) {
            synchronized (AdConfigurationManager.class) {
                if (instance == null) {
                    instance = new AdConfigurationManager();
                }
            }
        }
        return instance;
    }

    public AdConfig getCachedConfig(Context context) {
        if (cachedConfig.mode == null) {
            SharedPreferences prefs = context.getApplicationContext()
                    .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String json = prefs.getString(KEY_JSON, null);
            if (json != null) {
                AdConfig loaded = ApiClient.getGson().fromJson(json, AdConfig.class);
                if (loaded != null) {
                    cachedConfig = loaded;
                }
            }
        }
        return cachedConfig;
    }

    public void refreshAsync(Context context) {
        ApiClient.get("/api/config/ads", false, new ApiClient.ApiCallback() {
            @Override
            public void onSuccess(String body) {
                AdConfig parsed = ApiClient.getGson().fromJson(body, AdConfig.class);
                if (parsed != null) {
                    cachedConfig = parsed;
                    context.getApplicationContext()
                            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                            .edit()
                            .putString(KEY_JSON, body)
                            .apply();
                    if (parsed.shouldLoadAds() && !adsInitialized) {
                        adsInitialized = true;
                        MobileAds.initialize(context.getApplicationContext(), status -> {});
                    }
                }
            }

            @Override
            public void onError(String message) {
                // Fail safely without blocking essential app functionality
            }
        });
    }

    public void loadBannerInto(Context context, ViewGroup container, boolean isShopkeeperSlot) {
        AdConfig cfg = getCachedConfig(context);
        if (!cfg.shouldLoadAds()) {
            return;
        }
        boolean allowedPlacement = isShopkeeperSlot
                ? cfg.placements.shopkeeperDashboardBanner
                : cfg.placements.customerDashboardBanner;
        if (!allowedPlacement || cfg.bannerUnitId == null || cfg.bannerUnitId.isEmpty()) {
            return;
        }
        try {
            AdView adView = new AdView(context);
            adView.setAdSize(AdSize.BANNER);
            adView.setAdUnitId(cfg.bannerUnitId);
            adView.setAdListener(new AdListener() {
                @Override
                public void onAdFailedToLoad(LoadAdError adError) {
                    container.removeAllViews();
                }
            });
            container.removeAllViews();
            container.addView(adView);
            adView.loadAd(new AdRequest.Builder().build());
        } catch (Exception ignored) {
            // Never crash the app if an ad fails to initialize
        }
    }
}
