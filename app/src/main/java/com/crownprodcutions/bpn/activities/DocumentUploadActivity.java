package com.crownprodcutions.bpn.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.crownprodcutions.bpn.R;
import com.crownprodcutions.bpn.managers.FileUploadManager;
import com.crownprodcutions.bpn.models.OrderDraft;

public class DocumentUploadActivity extends BaseBpnActivity {
    private OrderDraft draft;
    private ProgressBar progress;
    private TextView textDocInfo;
    private Button btnContinue;

    private final ActivityResultLauncher<String[]> filePicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null) return;
                setLoadingState(progress, true);
                FileUploadManager.getInstance().uploadDocument(this, uri, "order_document",
                        new FileUploadManager.UploadCallback() {
                            @Override
                            public void onUploaded(String docId, String originalName, Integer pageCount, String pageCountStatus) {
                                runOnUiThread(() -> {
                                    setLoadingState(progress, false);
                                    draft.documentId = docId;
                                    draft.documentName = originalName;
                                    draft.pageCount = pageCount;
                                    draft.pageCountStatus = pageCountStatus;

                                    String pagesLabel = "calculated".equals(pageCountStatus) && pageCount != null
                                            ? pageCount + " pages (verified by server)"
                                            : "Page count unknown — please upload PDF or Word file with page properties.";
                                    textDocInfo.setText("File: " + originalName + "\nPages: " + pagesLabel);
                                    btnContinue.setEnabled("calculated".equals(pageCountStatus) && pageCount != null);
                                });
                            }

                            @Override
                            public void onError(String message) {
                                runOnUiThread(() -> {
                                    setLoadingState(progress, false);
                                    showToast(message);
                                });
                            }
                        });
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_upload);
        wireBackButton(findViewById(R.id.btnBackDocUpload));

        draft = (OrderDraft) getIntent().getSerializableExtra("order_draft");
        if (draft == null) draft = new OrderDraft();

        progress = findViewById(R.id.progressDocUpload);
        textDocInfo = findViewById(R.id.textUploadedDocInfo);
        btnContinue = findViewById(R.id.btnDocContinue);

        findViewById(R.id.btnPickDocument).setOnClickListener(v ->
                filePicker.launch(new String[]{
                        "application/pdf",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/vnd.ms-powerpoint",
                        "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                }));

        btnContinue.setOnClickListener(v -> {
            Intent next = new Intent(this, DocumentPreviewActivity.class);
            next.putExtra("order_draft", draft);
            startActivity(next);
        });
    }
}
