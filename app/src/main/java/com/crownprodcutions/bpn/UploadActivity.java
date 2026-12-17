package com.crownprodcutions.bpn;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import java.util.UUID;

public class UploadActivity extends AppCompatActivity {


    private Button btnSelectFile;
    private ProgressBar progressBar;
    private TextView tvFileName;
    private TextView tvUploadStatus;
    private String currentFilePath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload);



        btnSelectFile = findViewById(R.id.btn_select_file);
        progressBar = findViewById(R.id.progress_bar);
        tvFileName = findViewById(R.id.tv_file_name);
        tvUploadStatus = findViewById(R.id.tv_upload_status);

        if (btnSelectFile != null) {
            btnSelectFile.setOnClickListener(v -> {
                // TODO: Open file picker
                // For now, simulate file upload
                simulateFileUpload();
            });
        }
    }

    private void simulateFileUpload() {
        // Generate a unique file name
        String uniqueId = UUID.randomUUID().toString();
        currentFilePath = "documents/" + uniqueId + ".pdf";

        // Reference to the upload location

        // Simulate file upload with progress
        // TODO: Replace with actual file from picker
        progressBar.setVisibility(android.view.View.VISIBLE);
        tvUploadStatus.setText("Preparing upload...");

        // TODO: Actual upload code would be:
        // UploadTask uploadTask = fileReference.putFile(fileUri);
        // uploadTask.addOnProgressListener(...)
        // uploadTask.addOnSuccessListener(...)
        // uploadTask.addOnFailureListener(...)

        // For now, simulate completion
        new android.os.Handler().postDelayed(() -> {
            progressBar.setVisibility(android.view.View.GONE);
            tvUploadStatus.setText("Upload complete");
            Toast.makeText(this, "File uploaded successfully", Toast.LENGTH_SHORT).show();
            // Navigate back or to next screen
            finish();
        }, 2000);
    }
}