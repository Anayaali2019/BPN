package com.CROWPRODUCTION.chatlibrary.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.AvatarLoader;
import com.CROWPRODUCTION.chatlibrary.internal.DateTimeFormatterUtil;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.Map;

/**
 * Displays a user's Firestore profile, presence status, mute/clear/block/report actions.
 */
public class UserProfileActivity extends AppCompatActivity {

    public static final String EXTRA_USER_ID = "crowproduction_chat_extra_user_id";
    public static final String EXTRA_CONVERSATION_ID = "crowproduction_chat_extra_conversation_id";

    private String userId;
    @Nullable private String conversationId;
    private boolean currentlyMuted = false;
    private boolean currentlyBlocked = false;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_user_profile);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }
        userId = getIntent().getStringExtra(EXTRA_USER_ID);
        conversationId = getIntent().getStringExtra(EXTRA_CONVERSATION_ID);
        if (userId == null || userId.trim().isEmpty()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_user_profile));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        ImageView avatar = findViewById(R.id.crowproduction_chat_img_profile_avatar);
        TextView name = findViewById(R.id.crowproduction_chat_text_profile_name);
        TextView status = findViewById(R.id.crowproduction_chat_text_profile_status);
        TextView phone = findViewById(R.id.crowproduction_chat_text_profile_phone);
        TextView email = findViewById(R.id.crowproduction_chat_text_profile_email);
        TextView custom = findViewById(R.id.crowproduction_chat_text_profile_custom);

        Button btnOpenChat = findViewById(R.id.crowproduction_chat_btn_profile_open_chat);
        Button btnMute = findViewById(R.id.crowproduction_chat_btn_profile_mute);
        Button btnClear = findViewById(R.id.crowproduction_chat_btn_profile_clear);
        Button btnBlock = findViewById(R.id.crowproduction_chat_btn_profile_block);
        Button btnReport = findViewById(R.id.crowproduction_chat_btn_profile_report);

        ChatSDK.getUserRepository().fetchUser(userId, new ChatOperationCallback<ChatUser>() {
            @Override
            public void onSuccess(ChatUser user) {
                name.setText(user.getDisplayName());
                AvatarLoader.loadUserAvatar(UserProfileActivity.this, user.getProfileImageUrl(), avatar);
                phone.setText(user.getPhone() != null ? user.getPhone() : "");
                phone.setVisibility(user.getPhone() != null ? View.VISIBLE : View.GONE);
                email.setText(user.getEmail() != null ? user.getEmail() : "");
                email.setVisibility(user.getEmail() != null ? View.VISIBLE : View.GONE);

                if (!user.getCustomFields().isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (Map.Entry<String, Object> entry : user.getCustomFields().entrySet()) {
                        if (sb.length() > 0) sb.append(" • ");
                        sb.append(entry.getKey()).append(": ").append(entry.getValue());
                    }
                    custom.setText(sb.toString());
                    custom.setVisibility(View.VISIBLE);
                } else {
                    custom.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(@NonNull ChatError error) {
                name.setText(userId);
            }
        });

        ChatSDK.getDatabasePaths().presence(userId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean online = snapshot.child("online").getValue(Boolean.class);
                Long lastSeen = snapshot.child("lastSeen").getValue(Long.class);
                if (Boolean.TRUE.equals(online) && ChatSDK.getConfig().getFeatureConfig().isOnlineStatusEnabled()) {
                    status.setText(R.string.crowproduction_chat_string_online);
                } else if (lastSeen != null && lastSeen > 0 && ChatSDK.getConfig().getFeatureConfig().isLastSeenEnabled()) {
                    status.setText(DateTimeFormatterUtil.formatLastSeen(lastSeen));
                } else {
                    status.setText(R.string.crowproduction_chat_string_offline);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        if (conversationId != null) {
            ChatSDK.getChatRepository().fetchConversation(conversationId, new ChatOperationCallback<ChatConversation>() {
                @Override
                public void onSuccess(ChatConversation conv) {
                    currentlyMuted = conv.isMutedBy(ChatSDK.getCurrentUserId());
                    btnMute.setText(currentlyMuted ? R.string.crowproduction_chat_string_unmute
                            : R.string.crowproduction_chat_string_mute);
                }
                @Override public void onError(@NonNull ChatError error) {}
            });
        } else {
            btnMute.setVisibility(View.GONE);
            btnClear.setVisibility(View.GONE);
        }

        ChatSDK.getDatabasePaths().blockedUser(ChatSDK.getCurrentUserId(), userId)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        currentlyBlocked = Boolean.TRUE.equals(snapshot.getValue(Boolean.class));
                        btnBlock.setText(currentlyBlocked ? R.string.crowproduction_chat_string_unblock_user
                                : R.string.crowproduction_chat_string_block_user);
                    }
                    @Override public void onCancelled(@NonNull DatabaseError error) {}
                });

        btnOpenChat.setOnClickListener(v -> ChatSDK.openChat(this, userId));

        btnMute.setOnClickListener(v -> {
            if (conversationId == null) return;
            currentlyMuted = !currentlyMuted;
            ChatSDK.getChatRepository().setMuted(conversationId, currentlyMuted, new ChatOperationCallback<Void>() {
                @Override public void onSuccess(Void r) {
                    btnMute.setText(currentlyMuted ? R.string.crowproduction_chat_string_unmute
                            : R.string.crowproduction_chat_string_mute);
                }
                @Override public void onError(@NonNull ChatError e) {}
            });
        });

        btnClear.setOnClickListener(v -> {
            if (conversationId == null) return;
            ChatSDK.getChatRepository().clearConversationHistory(conversationId, new ChatOperationCallback<Void>() {
                @Override public void onSuccess(Void r) {
                    Toast.makeText(UserProfileActivity.this, "History cleared", Toast.LENGTH_SHORT).show();
                }
                @Override public void onError(@NonNull ChatError e) {}
            });
        });

        btnBlock.setVisibility(ChatSDK.getConfig().getFeatureConfig().isBlockingEnabled() ? View.VISIBLE : View.GONE);
        btnBlock.setOnClickListener(v -> {
            if (currentlyBlocked) {
                ChatSDK.getChatRepository().unblockUser(userId, new ChatOperationCallback<Void>() {
                    @Override public void onSuccess(Void r) {
                        currentlyBlocked = false;
                        btnBlock.setText(R.string.crowproduction_chat_string_block_user);
                    }
                    @Override public void onError(@NonNull ChatError e) {}
                });
            } else {
                ChatSDK.getChatRepository().blockUser(userId, new ChatOperationCallback<Void>() {
                    @Override public void onSuccess(Void r) {
                        currentlyBlocked = true;
                        btnBlock.setText(R.string.crowproduction_chat_string_unblock_user);
                    }
                    @Override public void onError(@NonNull ChatError e) {}
                });
            }
        });

        btnReport.setVisibility(ChatSDK.getConfig().getFeatureConfig().isReportingEnabled() ? View.VISIBLE : View.GONE);
        btnReport.setOnClickListener(v -> {
            EditText reasonInput = new EditText(this);
            reasonInput.setHint("Reason");
            new AlertDialog.Builder(this)
                    .setTitle(R.string.crowproduction_chat_string_report_user)
                    .setView(reasonInput)
                    .setPositiveButton("Submit", (d, w) ->
                            ChatSDK.getChatRepository().reportUser(userId, conversationId,
                                    reasonInput.getText().toString(), new ChatOperationCallback<Void>() {
                                        @Override public void onSuccess(Void r) {
                                            Toast.makeText(UserProfileActivity.this, "Report submitted", Toast.LENGTH_SHORT).show();
                                        }
                                        @Override public void onError(@NonNull ChatError e) {
                                            Toast.makeText(UserProfileActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                                        }
                                    }))
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }
}
