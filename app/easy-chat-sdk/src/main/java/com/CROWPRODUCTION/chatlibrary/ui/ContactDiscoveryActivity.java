package com.CROWPRODUCTION.chatlibrary.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.CROWPRODUCTION.chatlibrary.ChatSDK;
import com.CROWPRODUCTION.chatlibrary.R;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOpenCallback;
import com.CROWPRODUCTION.chatlibrary.callbacks.ChatOperationCallback;
import com.CROWPRODUCTION.chatlibrary.internal.ThemeManager;
import com.CROWPRODUCTION.chatlibrary.models.ChatError;
import com.CROWPRODUCTION.chatlibrary.models.ChatUser;
import com.CROWPRODUCTION.chatlibrary.ui.adapters.UserAdapter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Contact discovery screen supporting Firestore search, custom ContactProvider,
 * opt-in local-only device contact matching, and host Share invite intent.
 */
public class ContactDiscoveryActivity extends AppCompatActivity {

    private static final int REQ_READ_CONTACTS = 9101;

    private EditText editSearch;
    private ProgressBar progressLoading;
    private TextView txtEmpty;
    private UserAdapter adapter;
    private final List<ChatUser> loadedUsers = new ArrayList<>();

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.crowproduction_chat_activity_contact_discovery);

        if (!ChatSDK.isInitialized()) {
            finish();
            return;
        }

        ThemeManager.applyBackground(this, findViewById(R.id.crowproduction_chat_root_contact_discovery));
        Toolbar toolbar = findViewById(R.id.crowproduction_chat_toolbar);
        setSupportActionBar(toolbar);
        ThemeManager.applyToolbarTheme(this, toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        editSearch = findViewById(R.id.crowproduction_chat_edit_search_users);
        progressLoading = findViewById(R.id.crowproduction_chat_progress_loading);
        txtEmpty = findViewById(R.id.crowproduction_chat_text_empty);
        Button btnMatchContacts = findViewById(R.id.crowproduction_chat_btn_match_contacts);
        Button btnInviteFriends = findViewById(R.id.crowproduction_chat_btn_invite_friends);

        RecyclerView recycler = findViewById(R.id.crowproduction_chat_recycler_users);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.addItemDecoration(new DividerItemDecoration(this, DividerItemDecoration.VERTICAL));

        adapter = new UserAdapter(false, null, user -> {
            ChatSDK.getCallbackDispatcher().dispatchUserSelected(user);
            ChatSDK.openChat(this, user.getUserId(), new ChatOpenCallback() {
                @Override public void onSuccess(@NonNull String conversationId) { finish(); }
                @Override public void onError(@NonNull ChatError error) {
                    Toast.makeText(ContactDiscoveryActivity.this, error.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
        recycler.setAdapter(adapter);

        editSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                runDiscovery(s != null ? s.toString() : null);
            }
        });

        btnMatchContacts.setOnClickListener(v -> requestAndMatchDeviceContacts());
        btnInviteFriends.setOnClickListener(v -> {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, "Join me on our app chat!");
            startActivity(Intent.createChooser(share, getString(R.string.crowproduction_chat_string_invite_friends)));
        });

        runDiscovery(null);
    }

    private void runDiscovery(@Nullable String query) {
        progressLoading.setVisibility(View.VISIBLE);
        ChatSDK.getUserRepository().discoverUsers(query, ChatSDK.getCurrentUserId(),
                new ChatOperationCallback<List<ChatUser>>() {
                    @Override
                    public void onSuccess(List<ChatUser> result) {
                        progressLoading.setVisibility(View.GONE);
                        loadedUsers.clear();
                        loadedUsers.addAll(result);
                        adapter.setUsers(result);
                        txtEmpty.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onError(@NonNull ChatError error) {
                        progressLoading.setVisibility(View.GONE);
                        txtEmpty.setVisibility(View.VISIBLE);
                        txtEmpty.setText(error.getMessage());
                    }
                });
    }

    private void requestAndMatchDeviceContacts() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.READ_CONTACTS},
                    REQ_READ_CONTACTS);
            return;
        }
        filterByLocalContactsWithoutUploading();
    }

    private void filterByLocalContactsWithoutUploading() {
        Set<String> deviceNumbers = new HashSet<>();
        try (Cursor cursor = getContentResolver().query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                null, null, null)) {
            if (cursor != null) {
                int idx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
                while (cursor.moveToNext() && idx >= 0) {
                    String raw = cursor.getString(idx);
                    if (raw != null) {
                        deviceNumbers.add(raw.replaceAll("[^0-9+]", ""));
                    }
                }
            }
        } catch (SecurityException ignored) {
        }

        List<ChatUser> matched = new ArrayList<>();
        for (ChatUser user : loadedUsers) {
            if (user.getPhone() != null) {
                String normalized = user.getPhone().replaceAll("[^0-9+]", "");
                if (deviceNumbers.contains(normalized)) {
                    matched.add(user);
                }
            }
        }
        adapter.setUsers(matched);
        txtEmpty.setVisibility(matched.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_READ_CONTACTS && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            filterByLocalContactsWithoutUploading();
        }
    }
}
