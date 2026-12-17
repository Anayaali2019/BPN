package com.crownprodcutions.bpn.managers;

import android.content.Context;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.firestore.FirebaseFirestore;
import java.lang.reflect.Method;

/**
 * Integrates the mandatory external eASYchat-sdk (package com.CROWPRODUCTION.chatlibrary).
 * Does not re-implement or duplicate chat screens, message storage, or chat logic.
 */
public class ChatManager {
    private static final String EASYCHAT_CLASS = "com.CROWPRODUCTION.chatlibrary.ChatSDK";
    private static volatile ChatManager instance;

    public interface ChatLaunchCallback {
        void onLaunched();
        void onSdkMissingOrError(String reason);
    }

    private ChatManager() {}

    public static ChatManager getInstance() {
        if (instance == null) {
            synchronized (ChatManager.class) {
                if (instance == null) {
                    instance = new ChatManager();
                }
            }
        }
        return instance;
    }

    public void openChatWithUser(Context context, String otherUserUid, ChatLaunchCallback callback) {
        String currentUid = SessionManager.getInstance().getCurrentUid();
        if (currentUid == null || currentUid.isEmpty()) {
            callback.onSdkMissingOrError("Authenticated user session is required to open chat.");
            return;
        }
        if (otherUserUid == null || otherUserUid.isEmpty()) {
            callback.onSdkMissingOrError("Target user identity is required to open chat.");
            return;
        }
        if (currentUid.equals(otherUserUid)) {
            callback.onSdkMissingOrError("Cannot open chat with yourself.");
            return;
        }

        // Provide Firestore and Realtime Database references as required by host integration rules
        FirebaseFirestore firestoreRef = FirebaseManager.getInstance().getFirestore();
        DatabaseReference rtdbChatRef = FirebaseManager.getInstance()
                .getRealtimeDatabase()
                .getReference("chats");

        try {
            Class<?> sdkClass = Class.forName(EASYCHAT_CLASS);

            // Inspect available ChatSDK signatures without inventing unverified methods:
            // Primary documented signature: ChatSDK.openChat(String uniqueId)
            // Also check overload with Context if library requires Activity/Context
            for (Method m : sdkClass.getMethods()) {
                if ("openChat".equals(m.getName())) {
                    Class<?>[] params = m.getParameterTypes();
                    if (params.length == 1 && params[0] == String.class) {
                        m.invoke(null, otherUserUid);
                        callback.onLaunched();
                        return;
                    }
                    if (params.length == 2 && params[0].isAssignableFrom(Context.class) && params[1] == String.class) {
                        m.invoke(null, context, otherUserUid);
                        callback.onLaunched();
                        return;
                    }
                    if (params.length == 4
                            && params[0] == String.class
                            && params[1] == String.class
                            && params[2].isAssignableFrom(FirebaseFirestore.class)
                            && params[3].isAssignableFrom(DatabaseReference.class)) {
                        m.invoke(null, currentUid, otherUserUid, firestoreRef, rtdbChatRef);
                        callback.onLaunched();
                        return;
                    }
                }
            }

            callback.onSdkMissingOrError(
                    "eASYchat ChatSDK found, but no matching openChat signature was resolved. Inspect eASYchat-sdk API."
            );
        } catch (ClassNotFoundException notFound) {
            callback.onSdkMissingOrError(
                    "Missing external module :eASYchat-sdk (com.CROWPRODUCTION.chatlibrary.ChatSDK). Attach eASYchat-sdk in settings.gradle."
            );
        } catch (Exception ex) {
            callback.onSdkMissingOrError("Failed to launch eASYchat: " + ex.getMessage());
        }
    }
}
