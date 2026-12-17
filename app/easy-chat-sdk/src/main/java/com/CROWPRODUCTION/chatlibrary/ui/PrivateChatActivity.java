package com.CROWPRODUCTION.chatlibrary.ui;

import android.content.Intent;

/**
 * One-to-one private chat screen.
 */
public class PrivateChatActivity extends BaseChatActivity {

    @Override
    protected boolean isGroupConversation() {
        return false;
    }

    @Override
    protected void onHeaderClicked() {
        if (targetUserId != null && !targetUserId.isEmpty()) {
            Intent intent = new Intent(this, UserProfileActivity.class);
            intent.putExtra(UserProfileActivity.EXTRA_USER_ID, targetUserId);
            intent.putExtra(UserProfileActivity.EXTRA_CONVERSATION_ID, conversationId);
            startActivity(intent);
        }
    }
}
