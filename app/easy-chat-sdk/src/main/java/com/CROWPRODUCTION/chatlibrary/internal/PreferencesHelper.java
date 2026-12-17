package com.CROWPRODUCTION.chatlibrary.internal;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.ChatFeatureConfig;

/**
 * Persists local user privacy and notification preferences for CrowProduction Chat SDK.
 */
public class PreferencesHelper {

    private static final String PREFS_NAME = "crowproduction_chat_prefs";
    private static final String KEY_SHOW_ONLINE = "crowproduction_chat_pref_show_online";
    private static final String KEY_SHOW_LAST_SEEN = "crowproduction_chat_pref_show_last_seen";
    private static final String KEY_SEND_READ_RECEIPTS = "crowproduction_chat_pref_send_read_receipts";
    private static final String KEY_NOTIFICATIONS_ENABLED = "crowproduction_chat_pref_notifications";

    private final SharedPreferences prefs;

    public PreferencesHelper(@NonNull Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void applyStoredPrivacy(@NonNull ChatFeatureConfig featureConfig) {
        if (prefs.contains(KEY_SHOW_ONLINE)) {
            featureConfig.setPrivacyShowOnlineStatus(prefs.getBoolean(KEY_SHOW_ONLINE, true));
        }
        if (prefs.contains(KEY_SHOW_LAST_SEEN)) {
            featureConfig.setPrivacyShowLastSeen(prefs.getBoolean(KEY_SHOW_LAST_SEEN, true));
        }
        if (prefs.contains(KEY_SEND_READ_RECEIPTS)) {
            featureConfig.setPrivacySendReadReceipts(prefs.getBoolean(KEY_SEND_READ_RECEIPTS, true));
        }
    }

    public void setShowOnlineStatus(boolean enabled) {
        prefs.edit().putBoolean(KEY_SHOW_ONLINE, enabled).apply();
    }

    public boolean isShowOnlineStatus() {
        return prefs.getBoolean(KEY_SHOW_ONLINE, true);
    }

    public void setShowLastSeen(boolean enabled) {
        prefs.edit().putBoolean(KEY_SHOW_LAST_SEEN, enabled).apply();
    }

    public boolean isShowLastSeen() {
        return prefs.getBoolean(KEY_SHOW_LAST_SEEN, true);
    }

    public void setSendReadReceipts(boolean enabled) {
        prefs.edit().putBoolean(KEY_SEND_READ_RECEIPTS, enabled).apply();
    }

    public boolean isSendReadReceipts() {
        return prefs.getBoolean(KEY_SEND_READ_RECEIPTS, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }

    public boolean isNotificationsEnabled() {
        return prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }
}
