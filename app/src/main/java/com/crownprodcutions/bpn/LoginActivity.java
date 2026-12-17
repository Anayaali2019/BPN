
package com.crownprodcutions.bpn;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;

import com.crownprodcutions.bpn.activities.RoleSelectionActivity;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "BPN_GOOGLE_LOGIN";

    private FirebaseAuth firebaseAuth;
    private CredentialManager credentialManager;

    private Button btnGoogleSignIn;
    private ProgressBar progressLogin;
    private TextView textLoginError;
    private TextView linkTermsPolicy;

    private CancellationSignal cancellationSignal;

    private boolean signInInProgress = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        Log.d(TAG, "LoginActivity started");

        firebaseAuth = FirebaseAuth.getInstance();

        credentialManager = CredentialManager.create(
                getApplicationContext()
        );

        btnGoogleSignIn = findViewById(R.id.btnGoogleSignIn);
        progressLogin = findViewById(R.id.progressLogin);
        textLoginError = findViewById(R.id.textLoginError);
        linkTermsPolicy = findViewById(R.id.linkTermsPolicy);

        if (btnGoogleSignIn == null ||
                progressLogin == null ||
                textLoginError == null ||
                linkTermsPolicy == null) {

            Log.e(TAG, "One or more login layout views are missing.");
            return;
        }

        btnGoogleSignIn.setOnClickListener(v -> {
            Log.d(TAG, "Google button clicked");
            startGoogleSignIn();
        });

        linkTermsPolicy.setOnClickListener(v -> {
            Intent intent = new Intent(
                    LoginActivity.this,
                    com.crownprodcutions.bpn.activities.WebPolicyViewerActivity.class
            );
            startActivity(intent);
        });

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser != null) {
            Log.d(TAG, "Existing Firebase user: " + currentUser.getUid());
            navigateToDashboard();
        }
    }

    // ==========================================
    // GOOGLE CREDENTIAL MANAGER SIGN-IN
    // ==========================================

    private void startGoogleSignIn() {

        if (signInInProgress) {
            Log.d(TAG, "Sign-in already in progress");
            return;
        }

        signInInProgress = true;

        showLoading(true);
        textLoginError.setVisibility(View.GONE);

        Log.d(TAG, "Starting Google Credential Manager");

        try {

            String webClientId =
                    getString(R.string.default_web_client_id);

            if (webClientId == null || webClientId.trim().isEmpty()) {
                throw new IllegalStateException(
                        "Google Web Client ID is missing."
                );
            }

            Log.d(TAG, "Web Client ID found");

            GetSignInWithGoogleOption googleOption =
                    new GetSignInWithGoogleOption.Builder(webClientId)
                            .build();

            GetCredentialRequest request =
                    new GetCredentialRequest.Builder()
                            .addCredentialOption(googleOption)
                            .build();

            cancellationSignal = new CancellationSignal();

            credentialManager.getCredentialAsync(
                    this,
                    request,
                    cancellationSignal,
                    ContextCompat.getMainExecutor(this),

                    new androidx.credentials.CredentialManagerCallback<
                            GetCredentialResponse,
                            GetCredentialException>() {

                        @Override
                        public void onResult(GetCredentialResponse result) {

                            Log.d(TAG, "Credential Manager returned successfully");

                            Credential credential =
                                    result.getCredential();

                            Log.d(TAG, "Credential type: "
                                    + credential.getType());

                            if (credential instanceof CustomCredential
                                    && credential.getType().equals(
                                    GoogleIdTokenCredential
                                            .TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {

                                try {

                                    GoogleIdTokenCredential googleCredential =
                                            GoogleIdTokenCredential.createFrom(
                                                    credential.getData()
                                            );

                                    String idToken =
                                            googleCredential.getIdToken();

                                    if (idToken == null || idToken.isEmpty()) {
                                        finishSignInWithError(
                                                "Google returned an empty ID token."
                                        );
                                        return;
                                    }

                                    Log.d(TAG, "Google ID token received");

                                    firebaseAuthWithGoogle(idToken);

                                } catch (Exception e) {

                                    Log.e(TAG,
                                            "Credential parsing failed", e);

                                    finishSignInWithError(
                                            "Unable to read Google account: "
                                                    + e.getMessage()
                                    );
                                }

                            } else {

                                finishSignInWithError(
                                        "Unexpected credential type: "
                                                + credential.getType()
                                );
                            }
                        }

                        @Override
                        public void onError(GetCredentialException e) {

                            Log.e(TAG,
                                    "Credential Manager exception: "
                                            + e.getClass().getName()
                                            + " | " + e.getMessage(),
                                    e);

                            if (e instanceof GetCredentialCancellationException) {

                                Log.w(TAG,
                                        "Google account selection was cancelled.");

                                finishSignInCancelled();
                                return;
                            }

                            finishSignInWithError(
                                    "Google sign-in failed: "
                                            + e.getClass().getSimpleName()
                                            + ": " + e.getMessage()
                            );
                        }
                    }
            );

        } catch (Exception e) {

            Log.e(TAG, "Could not start Google sign-in", e);

            finishSignInWithError(
                    "Unable to start Google sign-in: " + e.getMessage()
            );
        }
    }

    // ==========================================
    // FIREBASE AUTHENTICATION
    // ==========================================

    private void firebaseAuthWithGoogle(String idToken) {

        Log.d(TAG, "Starting Firebase authentication");

        AuthCredential credential =
                GoogleAuthProvider.getCredential(idToken, null);

        firebaseAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {

                    if (task.isSuccessful()) {

                        FirebaseUser user =
                                firebaseAuth.getCurrentUser();

                        if (user != null) {

                            Log.d(TAG,
                                    "Firebase login successful. UID: "
                                            + user.getUid());

                            signInInProgress = false;
                            showLoading(false);

                            navigateToDashboard();
                        } else {

                            finishSignInWithError(
                                    "Firebase user is unavailable."
                            );
                        }

                    } else {

                        Exception exception = task.getException();

                        Log.e(TAG,
                                "Firebase authentication failed",
                                exception);

                        finishSignInWithError(
                                exception != null
                                        ? exception.getMessage()
                                        : "Firebase authentication failed."
                        );
                    }
                });
    }

    // ==========================================
    // SIGN-IN RESULT HANDLING
    // ==========================================

    private void finishSignInCancelled() {

        signInInProgress = false;
        showLoading(false);

        // Cancellation is not an authentication error.
        Log.d(TAG, "Sign-in cancelled by user.");
    }

    private void finishSignInWithError(String message) {

        signInInProgress = false;
        showLoading(false);

        Log.e(TAG, message);

        showError(message);
    }

    // ==========================================
    // NAVIGATION
    // ==========================================

    private void navigateToDashboard() {

        Intent intent = new Intent(
                LoginActivity.this,
                RoleSelectionActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }

    // ==========================================
    // LOADING INDICATOR
    // ==========================================

    private void showLoading(boolean loading) {

        if (progressLogin != null) {
            progressLogin.setVisibility(
                    loading ? View.VISIBLE : View.GONE
            );
        }

        if (btnGoogleSignIn != null) {
            btnGoogleSignIn.setEnabled(!loading);
        }
    }

    // ==========================================
    // ERROR MESSAGE
    // ==========================================

    private void showError(String message) {

        if (textLoginError != null) {

            textLoginError.setText(
                    message == null
                            ? "An unexpected error occurred."
                            : message
            );

            textLoginError.setVisibility(View.VISIBLE);
        }
    }

    // ==========================================
    // ACTIVITY CLEANUP
    // ==========================================

    @Override
    protected void onDestroy() {

        // Do not cancel the Google request just because
        // the activity is being destroyed during account selection.

        cancellationSignal = null;

        super.onDestroy();
    }
}
