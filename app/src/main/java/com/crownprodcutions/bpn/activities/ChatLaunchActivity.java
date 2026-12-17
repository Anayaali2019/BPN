package com.crownprodcutions.bpn.activities;

import android.os.Bundle;
import android.widget.TextView;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.ChatManager;

public class ChatLaunchActivity extends BaseBpnActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat_launch);

        String targetUid = getIntent().getStringExtra("target_uid");
        String targetName = getIntent().getStringExtra("target_name");

        TextView title = findViewById(R.id.textChatLaunchTitle);
        TextView status = findViewById(R.id.textChatLaunchStatus);
        title.setText("eASYchat · " + (targetName != null ? targetName : "Conversation"));

        findViewById(R.id.btnCloseChatBridge).setOnClickListener(v -> finish());

        ChatManager.getInstance().openChatWithUser(this, targetUid, new ChatManager.ChatLaunchCallback() {
            @Override
            public void onLaunched() {
                finish();
            }

            @Override
            public void onSdkMissingOrError(String reason) {
                status.setText(reason);
            }
        });
    }
}
