package com.CROWPRODUCTION.chatlibrary.internal;

import android.content.Context;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.ChatThemeConfig;
import com.CROWPRODUCTION.chatlibrary.R;
import com.bumptech.glide.Glide;

/**
 * Loads user and group avatar URLs using Glide with default fallback drawables.
 * No image uploading or local media picking is included in this text-only SDK release.
 */
public final class AvatarLoader {

    private AvatarLoader() {
    }

    public static void loadUserAvatar(@NonNull Context context,
                                      @Nullable String imageUrl,
                                      @NonNull ImageView target) {
        int fallbackRes = R.drawable.crowproduction_chat_ic_default_avatar;
        if (ChatSDK.isInitialized()) {
            ChatThemeConfig theme = ChatSDK.getConfig().getThemeConfig();
            if (theme.getDefaultAvatarResId() != 0) {
                fallbackRes = theme.getDefaultAvatarResId();
            }
        }
        load(context, imageUrl, target, fallbackRes);
    }

    public static void loadGroupAvatar(@NonNull Context context,
                                       @Nullable String imageUrl,
                                       @NonNull ImageView target) {
        load(context, imageUrl, target, R.drawable.crowproduction_chat_ic_default_group);
    }

    private static void load(@NonNull Context context,
                             @Nullable String imageUrl,
                             @NonNull ImageView target,
                             @DrawableRes int fallbackRes) {
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            Glide.with(context.getApplicationContext())
                    .load(fallbackRes)
                    .circleCrop()
                    .into(target);
            return;
        }
        Glide.with(context.getApplicationContext())
                .load(imageUrl.trim())
                .placeholder(fallbackRes)
                .error(fallbackRes)
                .circleCrop()
                .into(target);
    }
}
