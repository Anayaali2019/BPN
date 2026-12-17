package com.CROWPRODUCTION.chatlibrary.ui;

import android.content.Intent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatGroup;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

/**
 * Group chat screen supporting announcement-only permissions and group info navigation.
 */
public class GroupChatActivity extends BaseChatActivity {

    @Nullable
    private ValueEventListener groupListener;

    @Override
    protected boolean isGroupConversation() {
        return true;
    }

    @Override
    protected void onConversationLoaded(@NonNull ChatConversation conv) {
        super.onConversationLoaded(conv);
        observeGroupPermissions();
    }

    private void observeGroupPermissions() {
        groupListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ChatGroup group = snapshot.getValue(ChatGroup.class);
                if (group == null) return;
                group.setGroupId(conversationId);
                txtToolbarTitle.setText(group.getName());
                txtToolbarSubtitle.setVisibility(View.VISIBLE);
                txtToolbarSubtitle.setText(group.getMemberIds().size() + " members");

                String currentUserId = ChatSDK.getCurrentUserId();
                if (!group.canSendMessage(currentUserId)) {
                    setReadOnlyComposer(getString(R.string.crowproduction_chat_string_announcement_only_banner));
                } else {
                    setReadOnlyComposer(null);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        ChatSDK.getDatabasePaths().group(conversationId).addValueEventListener(groupListener);
    }

    @Override
    protected void onHeaderClicked() {
        Intent intent = new Intent(this, GroupInfoActivity.class);
        intent.putExtra(GroupInfoActivity.EXTRA_GROUP_ID, conversationId);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        if (groupListener != null && ChatSDK.isInitialized() && conversationId != null) {
            ChatSDK.getDatabasePaths().group(conversationId).removeEventListener(groupListener);
        }
        super.onDestroy();
    }
}
