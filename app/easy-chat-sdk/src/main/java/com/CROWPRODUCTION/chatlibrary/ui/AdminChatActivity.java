package com.CROWPRODUCTION.chatlibrary.ui;

import android.view.View;

import androidx.annotation.NonNull;

import com.CROWPRODUCTION.chatlibrary.AdminChatConfig;
import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;

/**
 * Admin / Support chat screen with verified badge and configurable admin display name.
 */
public class AdminChatActivity extends BaseChatActivity {

    @Override
    protected boolean isGroupConversation() {
        return true;
    }

    @Override
    protected void onConversationLoaded(@NonNull ChatConversation conv) {
        super.onConversationLoaded(conv);
        AdminChatConfig adminConfig = ChatSDK.getConfig().getAdminConfig();
        txtToolbarTitle.setText(adminConfig.getAdminDisplayName());
        imgVerifiedBadge.setVisibility(adminConfig.isShowVerifiedBadge() ? View.VISIBLE : View.GONE);
        txtToolbarSubtitle.setVisibility(View.VISIBLE);
        txtToolbarSubtitle.setText("Official Support");
    }

    @Override
    protected void onHeaderClicked() {
        // Support header displays verified status directly in toolbar
    }
}
