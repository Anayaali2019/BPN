package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

import com.CROWPRODUCTION.chatlibrary.ChatFeatureConfig;
import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.internal.PreferencesHelper;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;

/**
 * Chat settings screen controlling privacy toggles, notifications, and navigation to
 * Blocked Users, Starred Messages, and Archived Conversations.
 */
public class ChatSettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_chat_settings);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_chat_settings));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        PreferencesHelper prefs = ChatSDK.getPreferencesHelper();
        ChatFeatureConfig features = ChatSDK.getConfig().getFeatureConfig();

        SwitchCompat switchOnline = findViewById(R.id.crowproduction_chat_switch_show_online);
        SwitchCompat switchLastSeen = findViewById(R.id.crowproduction_chat_switch_show_last_seen);
        SwitchCompat switchReadReceipts = findViewById(R.id.crowproduction_chat_switch_read_receipts);
        SwitchCompat switchNotifications = findViewById(R.id.crowproduction_chat_switch_notifications);

        switchOnline.setChecked(prefs.isShowOnlineStatus());
        switchOnline.setEnabled(features.isOnlineStatusEnabled());
        switchOnline.setOnCheckedChangeListener((b, checked) -> {
            prefs.setShowOnlineStatus(checked);
            features.setPrivacyShowOnlineStatus(checked);
            ChatSDK.setOnlineStatus(checked);
        });

        switchLastSeen.setChecked(prefs.isShowLastSeen());
        switchLastSeen.setEnabled(features.isLastSeenEnabled());
        switchLastSeen.setOnCheckedChangeListener((b, checked) -> {
            prefs.setShowLastSeen(checked);
            features.setPrivacyShowLastSeen(checked);
        });

        switchReadReceipts.setChecked(prefs.isSendReadReceipts());
        switchReadReceipts.setEnabled(features.isReadReceiptsEnabled());
        switchReadReceipts.setOnCheckedChangeListener((b, checked) -> {
            prefs.setSendReadReceipts(checked);
            features.setPrivacySendReadReceipts(checked);
        });

        switchNotifications.setChecked(prefs.isNotificationsEnabled());
        switchNotifications.setOnCheckedChangeListener((b, checked) -> prefs.setNotificationsEnabled(checked));

        Button btnBlocked = findViewById(R.id.crowproduction_chat_btn_open_blocked);
        Button btnStarred = findViewById(R.id.crowproduction_chat_btn_open_starred);
        Button btnArchived = findViewById(R.id.crowproduction_chat_btn_open_archived);

        btnBlocked.setOnClickListener(v -> ChatSDK.openBlockedUsers(this));
        btnStarred.setOnClickListener(v -> ChatSDK.openStarredMessages(this));
        btnArchived.setOnClickListener(v -> ChatSDK.openArchivedConversations(this));
    }
}
