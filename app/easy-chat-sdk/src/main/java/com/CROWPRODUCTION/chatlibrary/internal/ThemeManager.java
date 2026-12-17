package com.CROWPRODUCTION.chatlibrary.internal;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.ChatThemeConfig;
import com.CROWPRODUCTION.chatlibrary.R;

/**
 * Applies ChatThemeConfig overrides cleanly on top of XML crowproduction_chat_* defaults.
 */
public final class ThemeManager {

    private ThemeManager() {
    }

    @NonNull
    public static ChatThemeConfig getTheme() {
        return ChatSDK.isInitialized()
                ? ChatSDK.getConfig().getThemeConfig()
                : ChatThemeConfig.defaults();
    }

    public static void applyNightMode(@NonNull ChatThemeConfig config) {
        switch (config.getThemeMode()) {
            case LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case FOLLOW_SYSTEM:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }

    @ColorInt
    public static int resolveColor(@NonNull Context context, int configuredColor, @ColorRes int fallbackRes) {
        return configuredColor != 0 ? configuredColor : ContextCompat.getColor(context, fallbackRes);
    }

    public static void applyToolbarTheme(@NonNull Activity activity, @Nullable Toolbar toolbar) {
        if (toolbar == null) return;
        ChatThemeConfig theme = getTheme();
        int toolbarBg = resolveColor(activity, theme.getToolbarColor(), R.color.crowproduction_chat_color_toolbar);
        int toolbarText = resolveColor(activity, theme.getToolbarTextColor(), R.color.crowproduction_chat_color_toolbar_text);
        toolbar.setBackgroundColor(toolbarBg);
        toolbar.setTitleTextColor(toolbarText);
        toolbar.setSubtitleTextColor(toolbarText);
        if (toolbar.getNavigationIcon() != null) {
            toolbar.getNavigationIcon().setTint(toolbarText);
        }
        activity.getWindow().setStatusBarColor(toolbarBg);
    }

    public static void applyBackground(@NonNull Context context, @NonNull View rootView) {
        ChatThemeConfig theme = getTheme();
        int bg = resolveColor(context, theme.getBackgroundColor(), R.color.crowproduction_chat_color_background);
        rootView.setBackgroundColor(bg);
    }

    public static void applyConversationListBackground(@NonNull Context context, @NonNull View rootView) {
        ChatThemeConfig theme = getTheme();
        int bg = resolveColor(context, theme.getConversationListBackgroundColor(),
                R.color.crowproduction_chat_color_background);
        rootView.setBackgroundColor(bg);
    }

    public static void applyOutgoingBubble(@NonNull Context context, @NonNull View bubbleView) {
        ChatThemeConfig theme = getTheme();
        int color = resolveColor(context, theme.getOutgoingBubbleColor(),
                R.color.crowproduction_chat_color_outgoing_bubble);
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        float radius = context.getResources().getDimension(R.dimen.crowproduction_chat_dimen_bubble_radius);
        drawable.setCornerRadii(new float[]{radius, radius, 6f, 6f, radius, radius, radius, radius});
        bubbleView.setBackground(drawable);
    }

    public static void applyIncomingBubble(@NonNull Context context, @NonNull View bubbleView) {
        ChatThemeConfig theme = getTheme();
        int color = resolveColor(context, theme.getIncomingBubbleColor(),
                R.color.crowproduction_chat_color_incoming_bubble);
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        float radius = context.getResources().getDimension(R.dimen.crowproduction_chat_dimen_bubble_radius);
        drawable.setCornerRadii(new float[]{6f, 6f, radius, radius, radius, radius, radius, radius});
        bubbleView.setBackground(drawable);
    }

    public static void applyFont(@NonNull Context context, @NonNull TextView textView) {
        ChatThemeConfig theme = getTheme();
        if (theme.getFontResId() != 0) {
            Typeface tf = ResourcesCompat.getFont(context, theme.getFontResId());
            if (tf != null) {
                textView.setTypeface(tf);
            }
        }
    }

    public static void tintIcon(@NonNull Context context, @NonNull ImageView imageView, @ColorInt int configured) {
        int color = resolveColor(context, configured, R.color.crowproduction_chat_color_icon_tint);
        imageView.setImageTintList(ColorStateList.valueOf(color));
    }
}
