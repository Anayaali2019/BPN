package com.CROWPRODUCTION.chatlibrary.ui;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.ChatFeatureConfig;
import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.AvatarLoader;
import com.CROWPRODUCTION.chatlibrary.internal.ChatRepository;
import com.CROWPRODUCTION.chatlibrary.internal.DateTimeFormatterUtil;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatConversation;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatMessage;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.CROWPRODUCTION.chatlibrary.notifications.NotificationHelper;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.MessageAdapter;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared base activity powering PrivateChatActivity, GroupChatActivity, and AdminChatActivity.
 */
public abstract class BaseChatActivity extends AppCompatActivity {

    public static final String EXTRA_CONVERSATION_ID = "crowproduction_chat_extra_conversation_id";
    public static final String EXTRA_TARGET_USER_ID = "crowproduction_chat_extra_target_user_id";

    protected String conversationId;
    @Nullable protected String targetUserId;
    @Nullable protected ChatConversation conversation;

    protected Toolbar toolbar;
    protected ImageView imgToolbarAvatar;
    protected TextView txtToolbarTitle;
    protected TextView txtToolbarSubtitle;
    protected ImageView imgVerifiedBadge;

    protected LinearLayout layoutPinnedBanner;
    protected TextView txtPinnedPreview;
    protected ImageView btnUnpin;

    protected RecyclerView recyclerMessages;
    protected ProgressBar progressLoading;
    protected LinearLayout layoutEmpty;
    protected TextView txtEmpty;
    protected Button btnRetry;
    protected TextView txtTyping;

    protected LinearLayout layoutReplyBar;
    protected TextView txtReplyBarTitle;
    protected TextView txtReplyBarBody;
    protected ImageView btnCancelReply;

    protected TextView txtReadOnlyBanner;
    protected LinearLayout layoutComposer;
    protected EditText editMessage;
    protected ImageButton btnSend;

    protected MessageAdapter adapter;
    protected LinearLayoutManager layoutManager;
    protected final Map<String, ChatMessage> messageMap = new LinkedHashMap<>();

    @Nullable private ChildEventListener realtimeListener;
    @Nullable private ValueEventListener typingListener;
    @Nullable private ValueEventListener presenceListener;
    @Nullable private ValueEventListener convListener;

    private final Handler typingHandler = new Handler(Looper.getMainLooper());
    private boolean isTyping = false;
    private boolean hasMoreOlder = false;
    private boolean isLoadingOlder = false;
    private boolean isActivityVisible = false;

    @Nullable private ChatMessage replyingToMessage;
    @Nullable private ChatMessage editingMessage;

    private final com.CROWPRODUCTION.chatlibrary.callbacks.ChatEventCallback syncCallback =
            new com.CROWPRODUCTION.chatlibrary.callbacks.ChatEventCallback() {
                @Override
                public void onMessageSent(@NonNull ChatMessage message) {
                    if (conversationId != null && conversationId.equals(message.getConversationId())) {
                        messageMap.put(message.getMessageId(), message);
                        refreshAdapter(false);
                    }
                }
            };

    protected abstract boolean isGroupConversation();

    protected abstract void onHeaderClicked();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_chat);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        conversationId = getIntent().getStringExtra(EXTRA_CONVERSATION_ID);
        if (conversationId == null) {
            conversationId = getIntent().getStringExtra(NotificationHelper.EXTRA_CONVERSATION_ID);
        }
        targetUserId = getIntent().getStringExtra(EXTRA_TARGET_USER_ID);
        if (conversationId == null || conversationId.trim().isEmpty()) {
            finish();
            return;
        }

        NotificationHelper.dispatchIntentIfFromNotification(getIntent());
        ChatSDK.registerCallback(syncCallback);
        bindViews();
        setupToolbar();
        setupRecycler();
        setupComposer();
        loadConversationAndMessages();
    }

    private void bindViews() {
        View root = findViewById(R.id.crowproduction_chat_root_chat);
        ThemeManager.applyBackground(this, root);

        toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        imgToolbarAvatar = findViewById(R.id.crowproduction_chat_img_toolbar_avatar);
        txtToolbarTitle = findViewById(R.id.crowproduction_chat_text_toolbar_title);
        txtToolbarSubtitle = findViewById(R.id.crowproduction_chat_text_toolbar_subtitle);
        imgVerifiedBadge = findViewById(R.id.crowproduction_chat_img_verified_badge);

        layoutPinnedBanner = findViewById(R.id.crowproduction_chat_layout_pinned_banner);
        txtPinnedPreview = findViewById(R.id.crowproduction_chat_text_pinned_preview);
        btnUnpin = findViewById(R.id.crowproduction_chat_btn_unpin);

        recyclerMessages = findViewById(R.id.crowproduction_chat_recycler_messages);
        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        layoutEmpty = findViewById(R.id.crowproduction_chat_layout_empty);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);
        btnRetry = findViewById(R.id.crowproduction_chat_btn_retry);
        txtTyping = findViewById(R.id.crowproduction_chat_text_typing);

        layoutReplyBar = findViewById(R.id.crowproduction_chat_layout_reply_bar);
        txtReplyBarTitle = findViewById(R.id.crowproduction_chat_text_reply_bar_title);
        txtReplyBarBody = findViewById(R.id.crowproduction_chat_text_reply_bar_body);
        btnCancelReply = findViewById(R.id.crowproduction_chat_btn_cancel_reply);

        txtReadOnlyBanner = findViewById(R.id.crowproduction_chat_text_readonly_banner);
        layoutComposer = findViewById(R.id.crowproduction_chat_layout_composer);
        editMessage = findViewById(R.id.crowproduction_chat_edit_message);
        btnSend = findViewById(R.id.crowproduction_chat_btn_send);

        if (ChatSDK.getConfig().getThemeConfig().getSendIconResId() != 0) {
            btnSend.setImageResource(ChatSDK.getConfig().getThemeConfig().getSendIconResId());
        }
    }

    private void setupToolbar() {
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        findViewById(R.id.crowproduction_chat_toolbar_header_container).setOnClickListener(v -> onHeaderClicked());
    }

    private void setupRecycler() {
        layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        recyclerMessages.setLayoutManager(layoutManager);
        adapter = new MessageAdapter(ChatSDK.getCurrentUserId(), isGroupConversation(),
                new MessageAdapter.OnMessageActionListener() {
                    @Override
                    public void onMessageClick(@NonNull ChatMessage message) {
                        if (ChatSDK.getCurrentUserId().equals(message.getSenderId())) {
                            openMessageActionsSheet(message);
                        }
                    }

                    @Override
                    public void onMessageLongClick(@NonNull ChatMessage message) {
                        openMessageActionsSheet(message);
                    }
                });
        recyclerMessages.setAdapter(adapter);

        recyclerMessages.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy < 0 && hasMoreOlder && !isLoadingOlder
                        && layoutManager.findFirstVisibleItemPosition() <= 2) {
                    loadOlderMessagesPage();
                }
            }
        });
    }

    private void setupComposer() {
        btnCancelReply.setOnClickListener(v -> clearReplyOrEdit());
        btnUnpin.setOnClickListener(v -> ChatSDK.getChatRepository().togglePinMessage(
                conversationId, null, new ChatOperationCallback<Void>() {
                    @Override public void onSuccess(Void result) {}
                    @Override public void onError(@NonNull ChatError error) {}
                }));

        editMessage.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!ChatSDK.getConfig().getFeatureConfig().isTypingIndicatorsEnabled()) return;
                boolean hasText = s != null && s.toString().trim().length() > 0;
                if (hasText && !isTyping) {
                    isTyping = true;
                    ChatSDK.getChatRepository().setTyping(conversationId, true);
                }
                typingHandler.removeCallbacks(stopTypingRunnable);
                if (hasText) {
                    typingHandler.postDelayed(stopTypingRunnable, 2500L);
                } else if (isTyping) {
                    isTyping = false;
                    ChatSDK.getChatRepository().setTyping(conversationId, false);
                }
            }
        });

        btnSend.setOnClickListener(v -> submitComposerText());
        btnRetry.setOnClickListener(v -> loadConversationAndMessages());
    }

    private final Runnable stopTypingRunnable = () -> {
        if (isTyping) {
            isTyping = false;
            ChatSDK.getChatRepository().setTyping(conversationId, false);
        }
    };

    private void loadConversationAndMessages() {
        progressLoading.setVisibility(View.VISIBLE);
        layoutEmpty.setVisibility(View.GONE);
        btnRetry.setVisibility(View.GONE);

        ChatSDK.getChatRepository().fetchConversation(conversationId, new ChatOperationCallback<ChatConversation>() {
            @Override
            public void onSuccess(ChatConversation conv) {
                conversation = conv;
                ChatSDK.getCallbackDispatcher().dispatchConversationOpened(conv);
                onConversationLoaded(conv);
                observeConversationMetadata();
                observeTypingIndicator();
                loadInitialMessagesPage(conv.getClearedAtForUser(ChatSDK.getCurrentUserId()));
            }

            @Override
            public void onError(@NonNull ChatError error) {
                progressLoading.setVisibility(View.GONE);
                layoutEmpty.setVisibility(View.VISIBLE);
                txtEmpty.setText(error.getMessage());
                btnRetry.setVisibility(View.VISIBLE);
            }
        });
    }

    protected void onConversationLoaded(@NonNull ChatConversation conv) {
        if (ChatConversation.TYPE_ADMIN.equals(conv.getType())) {
            txtToolbarTitle.setText(ChatSDK.getConfig().getAdminConfig().getAdminDisplayName());
            imgVerifiedBadge.setVisibility(ChatSDK.getConfig().getAdminConfig().isShowVerifiedBadge() ? View.VISIBLE : View.GONE);
            AvatarLoader.loadUserAvatar(this, ChatSDK.getConfig().getAdminConfig().getAdminAvatarUrl(), imgToolbarAvatar);
        } else if (ChatConversation.TYPE_GROUP.equals(conv.getType())) {
            txtToolbarTitle.setText(conv.getTitle());
            imgVerifiedBadge.setVisibility(View.GONE);
            AvatarLoader.loadGroupAvatar(this, conv.getAvatarUrl(), imgToolbarAvatar);
        } else {
            String otherId = resolveOtherParticipantId(conv);
            if (otherId != null) {
                targetUserId = otherId;
                ChatSDK.getUserRepository().fetchUser(otherId, new ChatOperationCallback<ChatUser>() {
                    @Override
                    public void onSuccess(ChatUser user) {
                        txtToolbarTitle.setText(user.getDisplayName());
                        AvatarLoader.loadUserAvatar(BaseChatActivity.this, user.getProfileImageUrl(), imgToolbarAvatar);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        txtToolbarTitle.setText(otherId);
                    }
                });
                observeOtherUserPresence(otherId);
                checkBlockedBanner(otherId);
            }
        }
    }

    @Nullable
    protected String resolveOtherParticipantId(@NonNull ChatConversation conv) {
        if (targetUserId != null && !targetUserId.isEmpty()) return targetUserId;
        String current = ChatSDK.getCurrentUserId();
        for (String key : conv.getParticipantIds().keySet()) {
            if (!key.equals(current)) {
                return key;
            }
        }
        return null;
    }

    private void checkBlockedBanner(@NonNull String otherUserId) {
        ChatSDK.getChatRepository().checkBlockedEitherWay(ChatSDK.getCurrentUserId(), otherUserId,
                new ChatOperationCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean blocked) {
                        if (Boolean.TRUE.equals(blocked)) {
                            setReadOnlyComposer(getString(R.string.crowproduction_chat_string_blocked_banner));
                        }
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {}
                });
    }

    protected void setReadOnlyComposer(@Nullable String bannerText) {
        if (bannerText != null) {
            txtReadOnlyBanner.setVisibility(View.VISIBLE);
            txtReadOnlyBanner.setText(bannerText);
            layoutComposer.setVisibility(View.GONE);
        } else {
            txtReadOnlyBanner.setVisibility(View.GONE);
            layoutComposer.setVisibility(View.VISIBLE);
        }
    }

    private void observeConversationMetadata() {
        convListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                ChatConversation updated = snapshot.getValue(ChatConversation.class);
                if (updated == null) return;
                updated.setConversationId(conversationId);
                conversation = updated;
                updatePinnedBanner(updated.getPinnedMessageId());
                invalidateOptionsMenu();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        ChatSDK.getDatabasePaths().conversation(conversationId).addValueEventListener(convListener);
    }

    private void updatePinnedBanner(@Nullable String pinnedMessageId) {
        if (pinnedMessageId == null || pinnedMessageId.isEmpty()
                || !ChatSDK.getConfig().getFeatureConfig().isPinningMessagesEnabled()) {
            layoutPinnedBanner.setVisibility(View.GONE);
            return;
        }
        ChatMessage pinned = messageMap.get(pinnedMessageId);
        layoutPinnedBanner.setVisibility(View.VISIBLE);
        txtPinnedPreview.setText(pinned != null ? pinned.getText() : getString(R.string.crowproduction_chat_string_pinned_message));
    }

    private void observeOtherUserPresence(@NonNull String otherId) {
        ChatFeatureConfig features = ChatSDK.getConfig().getFeatureConfig();
        if (!features.isOnlineStatusEnabled() && !features.isLastSeenEnabled()) {
            txtToolbarSubtitle.setVisibility(View.GONE);
            return;
        }
        presenceListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean online = snapshot.child("online").getValue(Boolean.class);
                Long lastSeen = snapshot.child("lastSeen").getValue(Long.class);
                if (Boolean.TRUE.equals(online) && features.isOnlineStatusEnabled()) {
                    txtToolbarSubtitle.setVisibility(View.VISIBLE);
                    txtToolbarSubtitle.setText(R.string.crowproduction_chat_string_online);
                } else if (lastSeen != null && lastSeen > 0 && features.isLastSeenEnabled()) {
                    txtToolbarSubtitle.setVisibility(View.VISIBLE);
                    txtToolbarSubtitle.setText(DateTimeFormatterUtil.formatLastSeen(lastSeen));
                } else {
                    txtToolbarSubtitle.setVisibility(View.GONE);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        ChatSDK.getDatabasePaths().presence(otherId).addValueEventListener(presenceListener);
    }

    private void observeTypingIndicator() {
        if (!ChatSDK.getConfig().getFeatureConfig().isTypingIndicatorsEnabled()) return;
        typingListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String current = ChatSDK.getCurrentUserId();
                boolean someoneTyping = false;
                for (DataSnapshot child : snapshot.getChildren()) {
                    if (child.getKey() != null && !child.getKey().equals(current)) {
                        someoneTyping = true;
                        break;
                    }
                }
                txtTyping.setVisibility(someoneTyping ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        };
        ChatSDK.getDatabasePaths().typing(conversationId).addValueEventListener(typingListener);
    }

    private void loadInitialMessagesPage(long clearedAtMillis) {
        ChatSDK.getChatRepository().loadInitialMessages(conversationId, clearedAtMillis,
                new ChatRepository.MessagesListener() {
                    @Override
                    public void onMessagesSnapshot(@NonNull List<ChatMessage> messages, boolean more) {
                        progressLoading.setVisibility(View.GONE);
                        hasMoreOlder = more;
                        messageMap.clear();
                        for (ChatMessage msg : messages) {
                            messageMap.put(msg.getMessageId(), msg);
                            if (!ChatSDK.getCurrentUserId().equals(msg.getSenderId())) {
                                ChatSDK.getChatRepository().markMessageDelivered(conversationId, msg);
                                if (isActivityVisible) {
                                    ChatSDK.getChatRepository().markMessageRead(conversationId, msg);
                                }
                            }
                        }
                        refreshAdapter(true);
                        if (isActivityVisible) {
                            ChatSDK.getChatRepository().resetUnreadCount(conversationId);
                        }
                        long syncedTs = ChatSDK.getLocalDatabase().getLatestSyncedTimestamp(conversationId);
                        long streamFrom = syncedTs > 0 ? Math.max(clearedAtMillis, syncedTs + 1L) : clearedAtMillis;
                        if (realtimeListener == null) {
                            startRealtimeMessageStream(streamFrom);
                        }
                    }

                    @Override
                    public void onMessageChanged(@NonNull ChatMessage message) {
                        if (message.getTimestamp() > clearedAtMillis
                                && !message.isDeletedForUser(ChatSDK.getCurrentUserId())) {
                            messageMap.put(message.getMessageId(), message);
                            refreshAdapter(true);
                        }
                    }

                    @Override public void onMessageRemoved(@NonNull String messageId) {}

                    @Override
                    public void onError(@NonNull ChatError error) {
                        progressLoading.setVisibility(View.GONE);
                        if (messageMap.isEmpty()) {
                            layoutEmpty.setVisibility(View.VISIBLE);
                            txtEmpty.setText(error.getMessage());
                            btnRetry.setVisibility(View.VISIBLE);
                        }
                    }
                });
    }

    private void loadOlderMessagesPage() {
        if (messageMap.isEmpty() || conversation == null) return;
        ChatMessage oldest = messageMap.values().iterator().next();
        isLoadingOlder = true;
        ChatSDK.getChatRepository().loadOlderMessages(
                conversationId,
                oldest.getTimestamp(),
                oldest.getMessageId(),
                conversation.getClearedAtForUser(ChatSDK.getCurrentUserId()),
                new ChatRepository.MessagesListener() {
                    @Override
                    public void onMessagesSnapshot(@NonNull List<ChatMessage> older, boolean more) {
                        isLoadingOlder = false;
                        hasMoreOlder = more;
                        if (!older.isEmpty()) {
                            Map<String, ChatMessage> merged = new LinkedHashMap<>();
                            for (ChatMessage m : older) merged.put(m.getMessageId(), m);
                            merged.putAll(messageMap);
                            messageMap.clear();
                            messageMap.putAll(merged);
                            refreshAdapter(false);
                        }
                    }

                    @Override public void onMessageChanged(@NonNull ChatMessage message) {}
                    @Override public void onMessageRemoved(@NonNull String messageId) {}

                    @Override
                    public void onError(@NonNull ChatError error) {
                        isLoadingOlder = false;
                    }
                }
        );
    }

    private void startRealtimeMessageStream(long fromTimestamp) {
        if (realtimeListener != null) {
            ChatSDK.getChatRepository().removeMessagesListener(conversationId, realtimeListener);
        }
        realtimeListener = ChatSDK.getChatRepository().observeRealtimeMessages(
                conversationId,
                fromTimestamp,
                new ChatRepository.MessagesListener() {
                    @Override public void onMessagesSnapshot(@NonNull List<ChatMessage> messages, boolean more) {}

                    @Override
                    public void onMessageChanged(@NonNull ChatMessage message) {
                        long clearedAt = conversation != null
                                ? conversation.getClearedAtForUser(ChatSDK.getCurrentUserId()) : 0L;
                        if (message.getTimestamp() <= clearedAt || message.isDeletedForUser(ChatSDK.getCurrentUserId())) {
                            messageMap.remove(message.getMessageId());
                        } else {
                            messageMap.put(message.getMessageId(), message);
                            if (isActivityVisible && !ChatSDK.getCurrentUserId().equals(message.getSenderId())) {
                                ChatSDK.getChatRepository().markMessageRead(conversationId, message);
                                ChatSDK.getChatRepository().resetUnreadCount(conversationId);
                            }
                        }
                        refreshAdapter(true);
                    }

                    @Override
                    public void onMessageRemoved(@NonNull String messageId) {
                        messageMap.remove(messageId);
                        refreshAdapter(false);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {}
                }
        );
    }

    private void refreshAdapter(boolean scrollToBottom) {
        List<ChatMessage> sorted = new ArrayList<>(messageMap.values());
        Collections.sort(sorted, (a, b) -> Long.compare(a.getTimestamp(), b.getTimestamp()));
        adapter.setMessages(sorted);
        layoutEmpty.setVisibility(sorted.isEmpty() ? View.VISIBLE : View.GONE);
        if (sorted.isEmpty()) {
            txtEmpty.setText(R.string.crowproduction_chat_string_empty_messages);
            btnRetry.setVisibility(View.GONE);
        }
        if (scrollToBottom && adapter.getItemCount() > 0) {
            recyclerMessages.scrollToPosition(adapter.getItemCount() - 1);
        }
        if (conversation != null) {
            updatePinnedBanner(conversation.getPinnedMessageId());
        }
    }

    private void submitComposerText() {
        if (conversation == null) return;
        String text = editMessage.getText() != null ? editMessage.getText().toString().trim() : "";
        if (text.isEmpty()) return;

        if (editingMessage != null) {
            ChatMessage target = editingMessage;
            clearReplyOrEdit();
            editMessage.setText("");
            ChatSDK.getChatRepository().editMessage(conversationId, target.getMessageId(), text,
                    new ChatOperationCallback<Void>() {
                        @Override public void onSuccess(Void result) {}
                        @Override public void onError(@NonNull ChatError error) {
                            Toast.makeText(BaseChatActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    });
            return;
        }

        ChatMessage replyTarget = replyingToMessage;
        clearReplyOrEdit();
        editMessage.setText("");
        if (isTyping) {
            isTyping = false;
            ChatSDK.getChatRepository().setTyping(conversationId, false);
        }

        ChatMessage pending = ChatSDK.getChatRepository().sendTextMessage(
                conversation, text, replyTarget, false, null,
                new ChatOperationCallback<ChatMessage>() {
                    @Override
                    public void onSuccess(ChatMessage sent) {
                        messageMap.put(sent.getMessageId(), sent);
                        refreshAdapter(true);
                        ChatSDK.getTokenRegistrationClient().notifyMessageDispatch(
                                conversationId,
                                conversation.getType(),
                                sent.getMessageId(),
                                sent.getSenderName(),
                                sent.getText()
                        );
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        Toast.makeText(BaseChatActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
        messageMap.put(pending.getMessageId(), pending);
        refreshAdapter(true);
    }

    private void openMessageActionsSheet(@NonNull ChatMessage msg) {
        if (msg.isDeletedForEveryone()) return;
        ChatFeatureConfig features = ChatSDK.getConfig().getFeatureConfig();
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.crowproduction_chat_bottom_sheet_message_actions, null);
        sheet.setContentView(view);

        View emojiBar = view.findViewById(R.id.crowproduction_chat_layout_emoji_bar);
        emojiBar.setVisibility(features.isReactionsEnabled() ? View.VISIBLE : View.GONE);
        int[] emojiIds = {
                R.id.crowproduction_chat_emoji_1, R.id.crowproduction_chat_emoji_2,
                R.id.crowproduction_chat_emoji_3, R.id.crowproduction_chat_emoji_4,
                R.id.crowproduction_chat_emoji_5
        };
        for (int id : emojiIds) {
            TextView tv = view.findViewById(id);
            tv.setOnClickListener(v -> {
                sheet.dismiss();
                ChatSDK.getChatRepository().toggleReaction(conversationId, msg, tv.getText().toString(),
                        new ChatOperationCallback<Void>() {
                            @Override public void onSuccess(Void r) {}
                            @Override public void onError(@NonNull ChatError e) {}
                        });
            });
        }

        TextView reply = view.findViewById(R.id.crowproduction_chat_sheet_reply);
        reply.setVisibility(features.isReplyingMessagesEnabled() ? View.VISIBLE : View.GONE);
        reply.setOnClickListener(v -> {
            sheet.dismiss();
            startReply(msg);
        });

        TextView forward = view.findViewById(R.id.crowproduction_chat_sheet_forward);
        forward.setVisibility(features.isForwardingMessagesEnabled() ? View.VISIBLE : View.GONE);
        forward.setOnClickListener(v -> {
            sheet.dismiss();
            Intent i = new Intent(this, ForwardMessageActivity.class);
            i.putExtra(ForwardMessageActivity.EXTRA_MESSAGE_TEXT, msg.getText());
            i.putExtra(ForwardMessageActivity.EXTRA_SOURCE_CONVERSATION_ID, conversationId);
            startActivity(i);
        });

        view.findViewById(R.id.crowproduction_chat_sheet_copy).setOnClickListener(v -> {
            sheet.dismiss();
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Chat message", msg.getText()));
                Toast.makeText(this, R.string.crowproduction_chat_string_copied_toast, Toast.LENGTH_SHORT).show();
            }
        });

        TextView star = view.findViewById(R.id.crowproduction_chat_sheet_star);
        star.setVisibility(features.isStarredMessagesEnabled() ? View.VISIBLE : View.GONE);
        boolean currentlyStarred = msg.isStarredByUser(ChatSDK.getCurrentUserId());
        star.setText(currentlyStarred ? R.string.crowproduction_chat_string_unstar : R.string.crowproduction_chat_string_star);
        star.setOnClickListener(v -> {
            sheet.dismiss();
            ChatSDK.getChatRepository().toggleStarMessage(conversationId, msg, !currentlyStarred,
                    new ChatOperationCallback<Void>() {
                        @Override public void onSuccess(Void r) {}
                        @Override public void onError(@NonNull ChatError e) {}
                    });
        });

        TextView pin = view.findViewById(R.id.crowproduction_chat_sheet_pin);
        pin.setVisibility(features.isPinningMessagesEnabled() ? View.VISIBLE : View.GONE);
        boolean isPinned = conversation != null && msg.getMessageId().equals(conversation.getPinnedMessageId());
        pin.setText(isPinned ? R.string.crowproduction_chat_string_unpin : R.string.crowproduction_chat_string_pin);
        pin.setOnClickListener(v -> {
            sheet.dismiss();
            ChatSDK.getChatRepository().togglePinMessage(conversationId, isPinned ? null : msg.getMessageId(),
                    new ChatOperationCallback<Void>() {
                        @Override public void onSuccess(Void r) {}
                        @Override public void onError(@NonNull ChatError e) {}
                    });
        });

        boolean isOwn = ChatSDK.getCurrentUserId().equals(msg.getSenderId());
        TextView edit = view.findViewById(R.id.crowproduction_chat_sheet_edit);
        edit.setVisibility(isOwn && features.isEditingMessagesEnabled() ? View.VISIBLE : View.GONE);
        edit.setOnClickListener(v -> {
            sheet.dismiss();
            startEdit(msg);
        });

        TextView info = view.findViewById(R.id.crowproduction_chat_sheet_info);
        info.setVisibility(isOwn ? View.VISIBLE : View.GONE);
        info.setOnClickListener(v -> {
            sheet.dismiss();
            Intent i = new Intent(this, MessageInfoActivity.class);
            i.putExtra(MessageInfoActivity.EXTRA_MESSAGE, msg);
            startActivity(i);
        });

        TextView delete = view.findViewById(R.id.crowproduction_chat_sheet_delete);
        delete.setVisibility(features.isDeletingMessagesEnabled() ? View.VISIBLE : View.GONE);
        delete.setOnClickListener(v -> {
            sheet.dismiss();
            confirmDeleteMessage(msg, isOwn);
        });

        sheet.show();
    }

    private void startReply(@NonNull ChatMessage msg) {
        editingMessage = null;
        replyingToMessage = msg;
        layoutReplyBar.setVisibility(View.VISIBLE);
        txtReplyBarTitle.setText("Replying to " + (msg.getSenderName() != null ? msg.getSenderName() : msg.getSenderId()));
        txtReplyBarBody.setText(msg.getText());
        editMessage.requestFocus();
    }

    private void startEdit(@NonNull ChatMessage msg) {
        replyingToMessage = null;
        editingMessage = msg;
        layoutReplyBar.setVisibility(View.VISIBLE);
        txtReplyBarTitle.setText("Editing message");
        txtReplyBarBody.setText(msg.getText());
        editMessage.setText(msg.getText());
        editMessage.setSelection(msg.getText().length());
        editMessage.requestFocus();
    }

    private void clearReplyOrEdit() {
        replyingToMessage = null;
        editingMessage = null;
        layoutReplyBar.setVisibility(View.GONE);
    }

    private void confirmDeleteMessage(@NonNull ChatMessage msg, boolean isOwn) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Delete Message")
                .setPositiveButton("Delete for me", (d, w) ->
                        ChatSDK.getChatRepository().deleteMessageForMe(conversationId, msg.getMessageId(),
                                new ChatOperationCallback<Void>() {
                                    @Override public void onSuccess(Void r) {
                                        messageMap.remove(msg.getMessageId());
                                        refreshAdapter(false);
                                    }
                                    @Override public void onError(@NonNull ChatError e) {}
                                }))
                .setNegativeButton("Cancel", null);
        if (isOwn) {
            builder.setNeutralButton("Delete for everyone", (d, w) ->
                    ChatSDK.getChatRepository().deleteMessageForEveryone(conversationId, msg.getMessageId(),
                            new ChatOperationCallback<Void>() {
                                @Override public void onSuccess(Void r) {}
                                @Override public void onError(@NonNull ChatError e) {}
                            }));
        }
        builder.show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.crowproduction_chat_menu_chat, menu);
        if (conversation != null) {
            boolean muted = conversation.isMutedBy(ChatSDK.getCurrentUserId());
            boolean archived = conversation.isArchivedBy(ChatSDK.getCurrentUserId());
            MenuItem muteItem = menu.findItem(R.id.crowproduction_chat_menu_chat_mute);
            MenuItem archiveItem = menu.findItem(R.id.crowproduction_chat_menu_chat_archive);
            if (muteItem != null) {
                muteItem.setTitle(muted ? R.string.crowproduction_chat_string_unmute : R.string.crowproduction_chat_string_mute);
            }
            if (archiveItem != null) {
                archiveItem.setTitle(archived ? R.string.crowproduction_chat_string_unarchive : R.string.crowproduction_chat_string_archive);
            }
        }
        MenuItem blockItem = menu.findItem(R.id.crowproduction_chat_menu_chat_block);
        MenuItem reportItem = menu.findItem(R.id.crowproduction_chat_menu_chat_report);
        if (isGroupConversation() || (conversation != null && ChatConversation.TYPE_ADMIN.equals(conversation.getType()))) {
            if (blockItem != null) blockItem.setVisible(false);
            if (reportItem != null) reportItem.setVisible(false);
        } else {
            if (blockItem != null) blockItem.setVisible(ChatSDK.getConfig().getFeatureConfig().isBlockingEnabled());
            if (reportItem != null) reportItem.setVisible(ChatSDK.getConfig().getFeatureConfig().isReportingEnabled());
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.crowproduction_chat_menu_chat_search) {
            Intent i = new Intent(this, MessageSearchActivity.class);
            i.putExtra(MessageSearchActivity.EXTRA_CONVERSATION_ID, conversationId);
            startActivity(i);
            return true;
        } else if (id == R.id.crowproduction_chat_menu_chat_info) {
            onHeaderClicked();
            return true;
        } else if (id == R.id.crowproduction_chat_menu_chat_mute && conversation != null) {
            boolean next = !conversation.isMutedBy(ChatSDK.getCurrentUserId());
            ChatSDK.getChatRepository().setMuted(conversationId, next, new ChatOperationCallback<Void>() {
                @Override public void onSuccess(Void r) {
                    Toast.makeText(BaseChatActivity.this, next ? "Conversation muted" : "Conversation unmuted", Toast.LENGTH_SHORT).show();
                }
                @Override public void onError(@NonNull ChatError e) {}
            });
            return true;
        } else if (id == R.id.crowproduction_chat_menu_chat_archive && conversation != null) {
            boolean next = !conversation.isArchivedBy(ChatSDK.getCurrentUserId());
            ChatSDK.getChatRepository().setArchived(conversationId, next, new ChatOperationCallback<Void>() {
                @Override public void onSuccess(Void r) {
                    Toast.makeText(BaseChatActivity.this, next ? "Archived" : "Unarchived", Toast.LENGTH_SHORT).show();
                    if (next) finish();
                }
                @Override public void onError(@NonNull ChatError e) {}
            });
            return true;
        } else if (id == R.id.crowproduction_chat_menu_chat_clear) {
            new AlertDialog.Builder(this)
                    .setTitle("Clear Chat History")
                    .setMessage("Clear all messages in this conversation for your account?")
                    .setPositiveButton("Clear", (d, w) ->
                            ChatSDK.getChatRepository().clearConversationHistory(conversationId,
                                    new ChatOperationCallback<Void>() {
                                        @Override public void onSuccess(Void r) {
                                            messageMap.clear();
                                            refreshAdapter(false);
                                        }
                                        @Override public void onError(@NonNull ChatError e) {}
                                    }))
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        } else if (id == R.id.crowproduction_chat_menu_chat_block && targetUserId != null) {
            new AlertDialog.Builder(this)
                    .setTitle("Block User")
                    .setMessage("Block this user? They will no longer be able to message you.")
                    .setPositiveButton("Block", (d, w) ->
                            ChatSDK.getChatRepository().blockUser(targetUserId, new ChatOperationCallback<Void>() {
                                @Override public void onSuccess(Void r) {
                                    setReadOnlyComposer(getString(R.string.crowproduction_chat_string_blocked_banner));
                                }
                                @Override public void onError(@NonNull ChatError e) {}
                            }))
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        } else if (id == R.id.crowproduction_chat_menu_chat_report && targetUserId != null) {
            EditText input = new EditText(this);
            input.setHint("Reason for reporting");
            new AlertDialog.Builder(this)
                    .setTitle("Report User")
                    .setView(input)
                    .setPositiveButton("Submit", (d, w) ->
                            ChatSDK.getChatRepository().reportUser(targetUserId, conversationId,
                                    input.getText().toString(), new ChatOperationCallback<Void>() {
                                        @Override public void onSuccess(Void r) {
                                            Toast.makeText(BaseChatActivity.this, "Report submitted", Toast.LENGTH_SHORT).show();
                                        }
                                        @Override public void onError(@NonNull ChatError e) {
                                            Toast.makeText(BaseChatActivity.this, e.getMessage(), Toast.LENGTH_SHORT).show();
                                        }
                                    }))
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        isActivityVisible = true;
        if (ChatSDK.isInitialized()) {
            ChatSDK.getPresenceManager().setActiveConversationId(conversationId);
            ChatSDK.getChatRepository().resetUnreadCount(conversationId);
            for (ChatMessage msg : messageMap.values()) {
                if (!ChatSDK.getCurrentUserId().equals(msg.getSenderId())) {
                    ChatSDK.getChatRepository().markMessageRead(conversationId, msg);
                }
            }
        }
    }

    @Override
    protected void onPause() {
        isActivityVisible = false;
        if (ChatSDK.isInitialized()) {
            ChatSDK.getPresenceManager().setActiveConversationId(null);
            if (isTyping) {
                isTyping = false;
                ChatSDK.getChatRepository().setTyping(conversationId, false);
            }
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        typingHandler.removeCallbacks(stopTypingRunnable);
        if (ChatSDK.isInitialized()) {
            ChatSDK.unregisterCallback(syncCallback);
            if (realtimeListener != null) {
                ChatSDK.getChatRepository().removeMessagesListener(conversationId, realtimeListener);
            }
            if (typingListener != null) {
                ChatSDK.getDatabasePaths().typing(conversationId).removeEventListener(typingListener);
            }
            if (presenceListener != null && targetUserId != null) {
                ChatSDK.getDatabasePaths().presence(targetUserId).removeEventListener(presenceListener);
            }
            if (convListener != null) {
                ChatSDK.getDatabasePaths().conversation(conversationId).removeEventListener(convListener);
            }
            ChatSDK.getCallbackDispatcher().dispatchConversationClosed(conversationId);
        }
        super.onDestroy();
    }
}
