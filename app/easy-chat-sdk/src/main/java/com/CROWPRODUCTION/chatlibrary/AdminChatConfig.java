package com.CROWPRODUCTION.chatlibrary;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Configures admin/support chat behavior without hardcoding administrator IDs.
 */
public class AdminChatConfig {

    private final boolean enabled;
    private final List<String> adminUserIds;
    private final String adminDisplayName;
    private final boolean showVerifiedBadge;
    @Nullable
    private final String adminAvatarUrl;

    private AdminChatConfig(Builder builder) {
        this.enabled = builder.enabled;
        this.adminUserIds = Collections.unmodifiableList(new ArrayList<>(builder.adminUserIds));
        this.adminDisplayName = builder.adminDisplayName;
        this.showVerifiedBadge = builder.showVerifiedBadge;
        this.adminAvatarUrl = builder.adminAvatarUrl;
    }

    @NonNull
    public static AdminChatConfig disabled() {
        return new Builder().setEnabled(false).build();
    }

    public boolean isEnabled() {
        return enabled && !adminUserIds.isEmpty();
    }

    @NonNull
    public List<String> getAdminUserIds() {
        return adminUserIds;
    }

    @NonNull
    public String getAdminDisplayName() {
        return adminDisplayName;
    }

    public boolean isShowVerifiedBadge() {
        return showVerifiedBadge;
    }

    @Nullable
    public String getAdminAvatarUrl() {
        return adminAvatarUrl;
    }

    public static class Builder {
        private boolean enabled = false;
        private final List<String> adminUserIds = new ArrayList<>();
        private String adminDisplayName = "Support Team";
        private boolean showVerifiedBadge = true;
        @Nullable
        private String adminAvatarUrl;

        public Builder setEnabled(boolean enabled) {
            this.enabled = enabled;
            return this;
        }

        public Builder addAdminUserId(@NonNull String adminUserId) {
            if (!adminUserId.trim().isEmpty() && !adminUserIds.contains(adminUserId.trim())) {
                adminUserIds.add(adminUserId.trim());
            }
            return this;
        }

        public Builder setAdminUserIds(@NonNull List<String> ids) {
            adminUserIds.clear();
            for (String id : ids) {
                addAdminUserId(id);
            }
            return this;
        }

        public Builder setAdminDisplayName(@NonNull String adminDisplayName) {
            this.adminDisplayName = adminDisplayName;
            return this;
        }

        public Builder setShowVerifiedBadge(boolean showVerifiedBadge) {
            this.showVerifiedBadge = showVerifiedBadge;
            return this;
        }

        public Builder setAdminAvatarUrl(@Nullable String adminAvatarUrl) {
            this.adminAvatarUrl = adminAvatarUrl;
            return this;
        }

        public AdminChatConfig build() {
            return new AdminChatConfig(this);
        }
    }
}
