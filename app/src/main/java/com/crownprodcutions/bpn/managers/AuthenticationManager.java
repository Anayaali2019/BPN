package com.crownprodcutions.bpn.managers;

import android.app.Activity;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import com.crownprodcutions.bpn.R;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import java.util.concurrent.Executors;

public class AuthenticationManager {
    private static volatile AuthenticationManager instance;

    public interface AuthCallback {
        void onSuccess(FirebaseUser firebaseUser);
        void onError(String message);
    }

    private AuthenticationManager() {}

    public static AuthenticationManager getInstance() {
        if (instance == null) {
            synchronized (AuthenticationManager.class) {
                if (instance == null) {
                    instance = new AuthenticationManager();
                }
            }
        }
        return instance;
    }

    public void signInWithGoogleCredentialManager(Activity activity, AuthCallback callback) {
        CredentialManager credentialManager = CredentialManager.create(activity);
        String webClientId = activity.getString(R.string.google_web_client_id);

        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(false)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build();

        credentialManager.getCredentialAsync(
                activity,
                request,
                new CancellationSignal(),
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse result) {
                        Credential credential = result.getCredential();
                        if (credential instanceof CustomCredential &&
                                GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
                            GoogleIdTokenCredential googleCred =
                                    GoogleIdTokenCredential.createFrom(credential.getData());
                            exchangeGoogleTokenWithFirebase(googleCred.getIdToken(), activity, callback);
                        } else {
                            activity.runOnUiThread(() ->
                                    callback.onError("Unsupported credential type returned."));
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        activity.runOnUiThread(() ->
                                callback.onError("Google Sign-In failed: " + e.getMessage()));
                    }
                }
        );
    }

    private void exchangeGoogleTokenWithFirebase(String idToken, Activity activity, AuthCallback callback) {
        AuthCredential firebaseCredential = GoogleAuthProvider.getCredential(idToken, null);
        FirebaseManager.getInstance().getAuth()
                .signInWithCredential(firebaseCredential)
                .addOnSuccessListener(authResult -> {
                    FirebaseUser user = authResult.getUser();
                    if (user != null) {
                        callback.onSuccess(user);
                    } else {
                        callback.onError("Authentication completed without user record.");
                    }
                })
                .addOnFailureListener(e ->
                        callback.onError("Firebase sign-in failed: " + e.getMessage()));
    }

    public void signOut(Activity activity, Runnable onComplete) {
        FirebaseManager.getInstance().getAuth().signOut();
        SessionManager.getInstance().clearSession(activity);
        CredentialManager credentialManager = CredentialManager.create(activity);
        credentialManager.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                new CancellationSignal(),
                Executors.newSingleThreadExecutor(),
                new CredentialManagerCallback<Void, androidx.credentials.exceptions.ClearCredentialException>() {
                    @Override
                    public void onResult(Void result) {
                        activity.runOnUiThread(onComplete);
                    }

                    @Override
                    public void onError(@NonNull androidx.credentials.exceptions.ClearCredentialException e) {
                        activity.runOnUiThread(onComplete);
                    }
                }
        );
    }
}
