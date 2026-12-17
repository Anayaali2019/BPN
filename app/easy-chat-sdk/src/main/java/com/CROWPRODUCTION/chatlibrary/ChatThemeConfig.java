package com.CROWPRODUCTION.chatlibrary;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.annotation.FontRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;

/**
 * Comprehensive programmatic theme customization for CrowProduction Chat SDK.
 * Any unset color (0) falls back to the XML resources prefixed with crowproduction_chat_*.
 */
public class ChatThemeConfig {

    public enum ThemeMode {
        FOLLOW_SYSTEM,
        LIGHT,
        DARK
    }

    private final ThemeMode themeMode;
    @ColorInt private final int primaryColor;
    @ColorInt private final int secondaryColor;
    @ColorInt private final int backgroundColor;
    @ColorInt private final int surfaceColor;
    @ColorInt private final int toolbarColor;
    @ColorInt private final int toolbarTextColor;

    @ColorInt private final int incomingBubbleColor;
    @ColorInt private final int incomingTextColor;
    @ColorInt private final int incomingTimestampColor;

    @ColorInt private final int outgoingBubbleColor;
    @ColorInt private final int outgoingTextColor;
    @ColorInt private final int outgoingTimestampColor;

    @ColorInt private final int iconTintColor;
    @ColorInt private final int buttonBackgroundColor;
    @ColorInt private final int buttonTextColor;

    @ColorInt private final int inputBackgroundColor;
    @ColorInt private final int inputTextColor;
    @ColorInt private final int inputHintColor;

    @ColorInt private final int conversationListBackgroundColor;
    @ColorInt private final int conversationTitleColor;
    @ColorInt private final int conversationSubtitleColor;

    @ColorInt private final int dialogBackgroundColor;
    @ColorInt private final int bottomSheetBackgroundColor;
    @ColorInt private final int typingIndicatorColor;

    @ColorInt private final int receiptSentColor;
    @ColorInt private final int receiptDeliveredColor;
    @ColorInt private final int receiptReadColor;

    @ColorInt private final int emptyStateTextColor;
    @ColorInt private final int errorStateTextColor;

    @FontRes private final int fontResId;
    @LayoutRes private final int customToolbarLayoutResId;
    @LayoutRes private final int customIncomingMessageLayoutResId;
    @LayoutRes private final int customOutgoingMessageLayoutResId;

    @DrawableRes private final int defaultAvatarResId;
    @DrawableRes private final int sendIconResId;
    @DrawableRes private final int verifiedBadgeResId;

    private ChatThemeConfig(Builder builder) {
        this.themeMode = builder.themeMode;
        this.primaryColor = builder.primaryColor;
        this.secondaryColor = builder.secondaryColor;
        this.backgroundColor = builder.backgroundColor;
        this.surfaceColor = builder.surfaceColor;
        this.toolbarColor = builder.toolbarColor;
        this.toolbarTextColor = builder.toolbarTextColor;
        this.incomingBubbleColor = builder.incomingBubbleColor;
        this.incomingTextColor = builder.incomingTextColor;
        this.incomingTimestampColor = builder.incomingTimestampColor;
        this.outgoingBubbleColor = builder.outgoingBubbleColor;
        this.outgoingTextColor = builder.outgoingTextColor;
        this.outgoingTimestampColor = builder.outgoingTimestampColor;
        this.iconTintColor = builder.iconTintColor;
        this.buttonBackgroundColor = builder.buttonBackgroundColor;
        this.buttonTextColor = builder.buttonTextColor;
        this.inputBackgroundColor = builder.inputBackgroundColor;
        this.inputTextColor = builder.inputTextColor;
        this.inputHintColor = builder.inputHintColor;
        this.conversationListBackgroundColor = builder.conversationListBackgroundColor;
        this.conversationTitleColor = builder.conversationTitleColor;
        this.conversationSubtitleColor = builder.conversationSubtitleColor;
        this.dialogBackgroundColor = builder.dialogBackgroundColor;
        this.bottomSheetBackgroundColor = builder.bottomSheetBackgroundColor;
        this.typingIndicatorColor = builder.typingIndicatorColor;
        this.receiptSentColor = builder.receiptSentColor;
        this.receiptDeliveredColor = builder.receiptDeliveredColor;
        this.receiptReadColor = builder.receiptReadColor;
        this.emptyStateTextColor = builder.emptyStateTextColor;
        this.errorStateTextColor = builder.errorStateTextColor;
        this.fontResId = builder.fontResId;
        this.customToolbarLayoutResId = builder.customToolbarLayoutResId;
        this.customIncomingMessageLayoutResId = builder.customIncomingMessageLayoutResId;
        this.customOutgoingMessageLayoutResId = builder.customOutgoingMessageLayoutResId;
        this.defaultAvatarResId = builder.defaultAvatarResId;
        this.sendIconResId = builder.sendIconResId;
        this.verifiedBadgeResId = builder.verifiedBadgeResId;
    }

    @NonNull
    public static ChatThemeConfig defaults() {
        return new Builder().build();
    }

    @NonNull public ThemeMode getThemeMode() { return themeMode; }
    public int getPrimaryColor() { return primaryColor; }
    public int getSecondaryColor() { return secondaryColor; }
    public int getBackgroundColor() { return backgroundColor; }
    public int getSurfaceColor() { return surfaceColor; }
    public int getToolbarColor() { return toolbarColor; }
    public int getToolbarTextColor() { return toolbarTextColor; }
    public int getIncomingBubbleColor() { return incomingBubbleColor; }
    public int getIncomingTextColor() { return incomingTextColor; }
    public int getIncomingTimestampColor() { return incomingTimestampColor; }
    public int getOutgoingBubbleColor() { return outgoingBubbleColor; }
    public int getOutgoingTextColor() { return outgoingTextColor; }
    public int getOutgoingTimestampColor() { return outgoingTimestampColor; }
    public int getIconTintColor() { return iconTintColor; }
    public int getButtonBackgroundColor() { return buttonBackgroundColor; }
    public int getButtonTextColor() { return buttonTextColor; }
    public int getInputBackgroundColor() { return inputBackgroundColor; }
    public int getInputTextColor() { return inputTextColor; }
    public int getInputHintColor() { return inputHintColor; }
    public int getConversationListBackgroundColor() { return conversationListBackgroundColor; }
    public int getConversationTitleColor() { return conversationTitleColor; }
    public int getConversationSubtitleColor() { return conversationSubtitleColor; }
    public int getDialogBackgroundColor() { return dialogBackgroundColor; }
    public int getBottomSheetBackgroundColor() { return bottomSheetBackgroundColor; }
    public int getTypingIndicatorColor() { return typingIndicatorColor; }
    public int getReceiptSentColor() { return receiptSentColor; }
    public int getReceiptDeliveredColor() { return receiptDeliveredColor; }
    public int getReceiptReadColor() { return receiptReadColor; }
    public int getEmptyStateTextColor() { return emptyStateTextColor; }
    public int getErrorStateTextColor() { return errorStateTextColor; }
    public int getFontResId() { return fontResId; }
    public int getCustomToolbarLayoutResId() { return customToolbarLayoutResId; }
    public int getCustomIncomingMessageLayoutResId() { return customIncomingMessageLayoutResId; }
    public int getCustomOutgoingMessageLayoutResId() { return customOutgoingMessageLayoutResId; }
    public int getDefaultAvatarResId() { return defaultAvatarResId; }
    public int getSendIconResId() { return sendIconResId; }
    public int getVerifiedBadgeResId() { return verifiedBadgeResId; }

    public static class Builder {
        private ThemeMode themeMode = ThemeMode.FOLLOW_SYSTEM;
        private int primaryColor;
        private int secondaryColor;
        private int backgroundColor;
        private int surfaceColor;
        private int toolbarColor;
        private int toolbarTextColor;
        private int incomingBubbleColor;
        private int incomingTextColor;
        private int incomingTimestampColor;
        private int outgoingBubbleColor;
        private int outgoingTextColor;
        private int outgoingTimestampColor;
        private int iconTintColor;
        private int buttonBackgroundColor;
        private int buttonTextColor;
        private int inputBackgroundColor;
        private int inputTextColor;
        private int inputHintColor;
        private int conversationListBackgroundColor;
        private int conversationTitleColor;
        private int conversationSubtitleColor;
        private int dialogBackgroundColor;
        private int bottomSheetBackgroundColor;
        private int typingIndicatorColor;
        private int receiptSentColor;
        private int receiptDeliveredColor;
        private int receiptReadColor;
        private int emptyStateTextColor;
        private int errorStateTextColor;
        private int fontResId;
        private int customToolbarLayoutResId;
        private int customIncomingMessageLayoutResId;
        private int customOutgoingMessageLayoutResId;
        private int defaultAvatarResId;
        private int sendIconResId;
        private int verifiedBadgeResId;

        public Builder setThemeMode(@NonNull ThemeMode themeMode) { this.themeMode = themeMode; return this; }
        public Builder setPrimaryColor(@ColorInt int color) { this.primaryColor = color; return this; }
        public Builder setSecondaryColor(@ColorInt int color) { this.secondaryColor = color; return this; }
        public Builder setBackgroundColor(@ColorInt int color) { this.backgroundColor = color; return this; }
        public Builder setSurfaceColor(@ColorInt int color) { this.surfaceColor = color; return this; }
        public Builder setToolbarColor(@ColorInt int color) { this.toolbarColor = color; return this; }
        public Builder setToolbarTextColor(@ColorInt int color) { this.toolbarTextColor = color; return this; }
        public Builder setIncomingBubbleColor(@ColorInt int color) { this.incomingBubbleColor = color; return this; }
        public Builder setIncomingTextColor(@ColorInt int color) { this.incomingTextColor = color; return this; }
        public Builder setIncomingTimestampColor(@ColorInt int color) { this.incomingTimestampColor = color; return this; }
        public Builder setOutgoingBubbleColor(@ColorInt int color) { this.outgoingBubbleColor = color; return this; }
        public Builder setOutgoingTextColor(@ColorInt int color) { this.outgoingTextColor = color; return this; }
        public Builder setOutgoingTimestampColor(@ColorInt int color) { this.outgoingTimestampColor = color; return this; }
        public Builder setIconTintColor(@ColorInt int color) { this.iconTintColor = color; return this; }
        public Builder setButtonBackgroundColor(@ColorInt int color) { this.buttonBackgroundColor = color; return this; }
        public Builder setButtonTextColor(@ColorInt int color) { this.buttonTextColor = color; return this; }
        public Builder setInputBackgroundColor(@ColorInt int color) { this.inputBackgroundColor = color; return this; }
        public Builder setInputTextColor(@ColorInt int color) { this.inputTextColor = color; return this; }
        public Builder setInputHintColor(@ColorInt int color) { this.inputHintColor = color; return this; }
        public Builder setConversationListBackgroundColor(@ColorInt int color) { this.conversationListBackgroundColor = color; return this; }
        public Builder setConversationTitleColor(@ColorInt int color) { this.conversationTitleColor = color; return this; }
        public Builder setConversationSubtitleColor(@ColorInt int color) { this.conversationSubtitleColor = color; return this; }
        public Builder setDialogBackgroundColor(@ColorInt int color) { this.dialogBackgroundColor = color; return this; }
        public Builder setBottomSheetBackgroundColor(@ColorInt int color) { this.bottomSheetBackgroundColor = color; return this; }
        public Builder setTypingIndicatorColor(@ColorInt int color) { this.typingIndicatorColor = color; return this; }
        public Builder setReceiptSentColor(@ColorInt int color) { this.receiptSentColor = color; return this; }
        public Builder setReceiptDeliveredColor(@ColorInt int color) { this.receiptDeliveredColor = color; return this; }
        public Builder setReceiptReadColor(@ColorInt int color) { this.receiptReadColor = color; return this; }
        public Builder setEmptyStateTextColor(@ColorInt int color) { this.emptyStateTextColor = color; return this; }
        public Builder setErrorStateTextColor(@ColorInt int color) { this.errorStateTextColor = color; return this; }
        public Builder setFontResId(@FontRes int fontResId) { this.fontResId = fontResId; return this; }
        public Builder setCustomToolbarLayoutResId(@LayoutRes int layoutResId) { this.customToolbarLayoutResId = layoutResId; return this; }
        public Builder setCustomIncomingMessageLayoutResId(@LayoutRes int layoutResId) { this.customIncomingMessageLayoutResId = layoutResId; return this; }
        public Builder setCustomOutgoingMessageLayoutResId(@LayoutRes int layoutResId) { this.customOutgoingMessageLayoutResId = layoutResId; return this; }
        public Builder setDefaultAvatarResId(@DrawableRes int drawableResId) { this.defaultAvatarResId = drawableResId; return this; }
        public Builder setSendIconResId(@DrawableRes int drawableResId) { this.sendIconResId = drawableResId; return this; }
        public Builder setVerifiedBadgeResId(@DrawableRes int drawableResId) { this.verifiedBadgeResId = drawableResId; return this; }

        public ChatThemeConfig build() {
            return new ChatThemeConfig(this);
        }
    }
}
