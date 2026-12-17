package com.crownprodcutions.bpn.models;

public class AdConfig {
    public boolean enabled;
    public String mode; // "disabled", "test", "live"
    public String admobAppId;
    public String bannerUnitId;
    public String nativeUnitId;
    public String interstitialUnitId;
    public String rewardedUnitId;
    public Placements placements = new Placements();
    public int interstitialFrequencyMinutes = 15;
    public long serverTimestamp;

    public static class Placements {
        public boolean customerDashboardBanner;
        public boolean shopDiscoveryNative;
        public boolean postOrderInterstitial;
        public boolean shopkeeperDashboardBanner;
    }

    public boolean shouldLoadAds() {
        return enabled && !"disabled".equalsIgnoreCase(mode);
    }
}
