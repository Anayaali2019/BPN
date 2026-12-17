package com.crownprodcutions.bpn.managers;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import com.crownprodcutions.bpn.utils.ApiClient;
import com.google.firebase.auth.FirebaseUser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class FileUploadManager {
    private static volatile FileUploadManager instance;

    public interface UploadCallback {
        void onUploaded(String documentId, String originalName, Integer pageCount, String pageCountStatus);
        void onError(String message);
    }

    private FileUploadManager() {}

    public static FileUploadManager getInstance() {
        if (instance == null) {
            synchronized (FileUploadManager.class) {
                if (instance == null) {
                    instance = new FileUploadManager();
                }
            }
        }
        return instance;
    }

    public void uploadDocument(Context context, Uri fileUri, String purpose, UploadCallback callback) {
        FirebaseUser user = FirebaseManager.getInstance().getAuth().getCurrentUser();
        if (user == null) {
            callback.onError("Please sign in before uploading files.");
            return;
        }
        user.getIdToken(false).addOnSuccessListener(tokenResult -> {
            new Thread(() -> {
                try {
                    ContentResolver resolver = context.getContentResolver();
                    String mimeType = resolver.getType(fileUri);
                    if (mimeType == null) {
                        mimeType = "application/octet-stream";
                    }
                    String fileName = queryFileName(resolver, fileUri);
                    byte[] bytes = readAllBytes(resolver, fileUri);

                    RequestBody fileBody = RequestBody.create(bytes, MediaType.parse(mimeType));
                    MultipartBody requestBody = new MultipartBody.Builder()
                            .setType(MultipartBody.FORM)
                            .addFormDataPart("purpose", purpose)
                            .addFormDataPart("file", fileName, fileBody)
                            .build();

                    Request request = new Request.Builder()
                            .url(ApiClient.baseUrl() + "/api/files/upload")
                            .addHeader("Authorization", "Bearer " + tokenResult.getToken())
                            .post(requestBody)
                            .build();

                    try (Response response = ApiClient.getHttpClient().newCall(request).execute()) {
                        String respStr = response.body() != null ? response.body().string() : "";
                        if (!response.isSuccessful()) {
                            callback.onError("Upload failed (" + response.code() + "): " + respStr);
                            return;
                        }
                        JsonObject obj = JsonParser.parseString(respStr).getAsJsonObject();
                        JsonObject doc = obj.getAsJsonObject("document");
                        String docId = doc.get("id").getAsString();
                        String origName = doc.get("originalName").getAsString();
                        Integer pageCount = doc.has("pageCount") && !doc.get("pageCount").isJsonNull()
                                ? doc.get("pageCount").getAsInt()
                                : null;
                        String pageStatus = doc.get("pageCountStatus").getAsString();
                        callback.onUploaded(docId, origName, pageCount, pageStatus);
                    }
                } catch (Exception ex) {
                    callback.onError("File upload error: " + ex.getMessage());
                }
            }).start();
        }).addOnFailureListener(e -> callback.onError("Auth token error: " + e.getMessage()));
    }

    private String queryFileName(ContentResolver resolver, Uri uri) {
        String name = "document.pdf";
        try (Cursor cursor = resolver.query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    name = cursor.getString(idx);
                }
            }
        }
        return name;
    }

    private byte[] readAllBytes(ContentResolver resolver, Uri uri) throws IOException {
        try (InputStream is = resolver.openInputStream(uri);
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            if (is == null) {
                throw new IOException("Cannot open selected file.");
            }
            byte[] chunk = new byte[8192];
            int nRead;
            while ((nRead = is.read(chunk)) != -1) {
                buffer.write(chunk, 0, nRead);
            }
            return buffer.toByteArray();
        }
    }
}
