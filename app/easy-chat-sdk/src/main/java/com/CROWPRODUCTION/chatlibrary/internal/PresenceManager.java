package com.CROWPRODUCTION.chatlibrary.internal;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import com.CROWPRODUCTION.chatlibrary.ChatFeatureConfig;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.HashMap;
import java.util.Map;

/**
 * Monitors Firebase RTDB connection state (.info/connected) and app foreground lifecycle
 * to manage online status, last seen, active conversation, onDisconnect() cleanup,
 * and automatic outbox synchronization on reconnect.
 */
public class PresenceManager implements DefaultLifecycleObserver {

    public interface ReconnectListener {
        void onConnectionRestored();
    }

    private final DatabasePaths paths;
    private final String currentUserId;
    private final ChatFeatureConfig featureConfig;
    private final DatabaseReference connectedRef;

    @Nullable
    private ValueEventListener connectedListener;
    @Nullable
    private ReconnectListener reconnectListener;
    @Nullable
    private String activeConversationId;
    private boolean isForeground = false;
    private boolean isConnected = false;
    private boolean lifecycleRegistered = false;

    public PresenceManager(@NonNull DatabasePaths paths,
                           @NonNull String currentUserId,
                           @NonNull ChatFeatureConfig featureConfig) {
        this.paths = paths;
        this.currentUserId = currentUserId;
        this.featureConfig = featureConfig;
        this.connectedRef = FirebaseDatabase.getInstance().getReference(".info/connected");
    }

    public void setReconnectListener(@Nullable ReconnectListener reconnectListener) {
        this.reconnectListener = reconnectListener;
    }

    public boolean isConnected() {
        return isConnected;
    }

    public void start() {
        if (!lifecycleRegistered) {
            ProcessLifecycleOwner.get().getLifecycle().addObserver(this);
            lifecycleRegistered = true;
        }
        if (connectedListener != null) {
            return;
        }
        connectedListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean connected = snapshot.getValue(Boolean.class);
                isConnected = Boolean.TRUE.equals(connected);
                if (isConnected) {
                    if (isForeground) {
                        applyOnlineState();
                    }
                    if (reconnectListener != null) {
                        reconnectListener.onConnectionRestored();
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
            }
        };
        connectedRef.addValueEventListener(connectedListener);
    }

    public void setActiveConversationId(@Nullable String conversationId) {
        this.activeConversationId = conversationId;
        if (isForeground) {
            DatabaseReference presenceRef = paths.presence(currentUserId);
            presenceRef.child("activeConversationId").setValue(conversationId);
        }
    }

    @Nullable
    public String getActiveConversationId() {
        return activeConversationId;
    }

    public void setOnline(boolean online) {
        if (online) {
            applyOnlineState();
        } else {
            applyOfflineState();
        }
    }

    private void applyOnlineState() {
        DatabaseReference presenceRef = paths.presence(currentUserId);
        Map<String, Object> offlineUpdate = new HashMap<>();
        offlineUpdate.put("online", false);
        if (featureConfig.isPrivacyShowLastSeen()) {
            offlineUpdate.put("lastSeen", ServerValue.TIMESTAMP);
        }
        offlineUpdate.put("activeConversationId", null);
        presenceRef.onDisconnect().updateChildren(offlineUpdate);

        if (!featureConfig.isPrivacyShowOnlineStatus()) {
            Map<String, Object> hidden = new HashMap<>();
            hidden.put("online", false);
            hidden.put("activeConversationId", activeConversationId);
            presenceRef.updateChildren(hidden);
            return;
        }

        Map<String, Object> onlineUpdate = new HashMap<>();
        onlineUpdate.put("online", true);
        onlineUpdate.put("lastSeen", ServerValue.TIMESTAMP);
        onlineUpdate.put("activeConversationId", activeConversationId);
        presenceRef.updateChildren(onlineUpdate);
    }

    private void applyOfflineState() {
        DatabaseReference presenceRef = paths.presence(currentUserId);
        Map<String, Object> offlineUpdate = new HashMap<>();
        offlineUpdate.put("online", false);
        if (featureConfig.isPrivacyShowLastSeen()) {
            offlineUpdate.put("lastSeen", ServerValue.TIMESTAMP);
        }
        offlineUpdate.put("activeConversationId", null);
        presenceRef.updateChildren(offlineUpdate);
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        isForeground = true;
        applyOnlineState();
        if (isConnected && reconnectListener != null) {
            reconnectListener.onConnectionRestored();
        }
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        isForeground = false;
        applyOfflineState();
    }

    public void stop() {
        applyOfflineState();
        if (connectedListener != null) {
            connectedRef.removeEventListener(connectedListener);
            connectedListener = null;
        }
        if (lifecycleRegistered) {
            ProcessLifecycleOwner.get().getLifecycle().removeObserver(this);
            lifecycleRegistered = false;
        }
    }
}
