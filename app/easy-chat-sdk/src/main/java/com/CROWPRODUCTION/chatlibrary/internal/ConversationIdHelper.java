package com.CROWPRODUCTION.chatlibrary.internal;

import androidx.annotation.NonNull;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Generates deterministic, race-safe, collision-resistant conversation IDs for private and admin chats.
 */
public final class ConversationIdHelper {

    private ConversationIdHelper() {
    }

    @NonNull
    public static String createPrivateConversationId(@NonNull String userA, @NonNull String userB) {
        String a = userA.trim();
        String b = userB.trim();
        String first = a.compareTo(b) <= 0 ? a : b;
        String second = a.compareTo(b) <= 0 ? b : a;
        return "priv_" + sha256Short(first + "::" + second);
    }

    @NonNull
    public static String createAdminConversationId(@NonNull String userId) {
        return "admin_" + sha256Short("support::" + userId.trim());
    }

    @NonNull
    public static String hashToken(@NonNull String token) {
        return sha256Short(token);
    }

    @NonNull
    private static String sha256Short(@NonNull String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int i = 0; i < 16 && i < hash.length; i++) {
                String h = Integer.toHexString(0xff & hash[i]);
                if (h.length() == 1) hex.append('0');
                hex.append(h);
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            return DatabasePaths.sanitizeKey(input);
        }
    }
}
