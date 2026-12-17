package com.CROWPRODUCTION.chatlibrary;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Configures how the SDK maps Firestore user documents into ChatUser models.
 */
public class FirestoreUserSchema {

    public enum LookupStrategy {
        /**
         * Look up user document directly by document ID: collection.document(userId).
         */
        DOCUMENT_ID,
        /**
         * Look up user document by querying userIdField == userId.
         */
        FIELD_QUERY
    }

    private final String collectionName;
    private final LookupStrategy lookupStrategy;
    private final String userIdField;
    private final String nameField;
    private final String profileImageUrlField;
    private final String phoneField;
    private final String emailField;
    private final List<String> customFields;

    private FirestoreUserSchema(Builder builder) {
        this.collectionName = builder.collectionName;
        this.lookupStrategy = builder.lookupStrategy;
        this.userIdField = builder.userIdField;
        this.nameField = builder.nameField;
        this.profileImageUrlField = builder.profileImageUrlField;
        this.phoneField = builder.phoneField;
        this.emailField = builder.emailField;
        this.customFields = Collections.unmodifiableList(new ArrayList<>(builder.customFields));
    }

    @NonNull
    public static FirestoreUserSchema defaults() {
        return new Builder().build();
    }

    @NonNull
    public String getCollectionName() {
        return collectionName;
    }

    @NonNull
    public LookupStrategy getLookupStrategy() {
        return lookupStrategy;
    }

    @NonNull
    public String getUserIdField() {
        return userIdField;
    }

    @NonNull
    public String getNameField() {
        return nameField;
    }

    @NonNull
    public String getProfileImageUrlField() {
        return profileImageUrlField;
    }

    @NonNull
    public String getPhoneField() {
        return phoneField;
    }

    @NonNull
    public String getEmailField() {
        return emailField;
    }

    @NonNull
    public List<String> getCustomFields() {
        return customFields;
    }

    public static class Builder {
        private String collectionName = "users";
        private LookupStrategy lookupStrategy = LookupStrategy.DOCUMENT_ID;
        private String userIdField = "uid";
        private String nameField = "name";
        private String profileImageUrlField = "photoUrl";
        private String phoneField = "phone";
        private String emailField = "email";
        private final List<String> customFields = new ArrayList<>();

        public Builder setCollectionName(@NonNull String collectionName) {
            this.collectionName = collectionName;
            return this;
        }

        public Builder setLookupStrategy(@NonNull LookupStrategy lookupStrategy) {
            this.lookupStrategy = lookupStrategy;
            return this;
        }

        public Builder setUserIdField(@NonNull String userIdField) {
            this.userIdField = userIdField;
            return this;
        }

        public Builder setNameField(@NonNull String nameField) {
            this.nameField = nameField;
            return this;
        }

        public Builder setProfileImageUrlField(@NonNull String profileImageUrlField) {
            this.profileImageUrlField = profileImageUrlField;
            return this;
        }

        public Builder setPhoneField(@NonNull String phoneField) {
            this.phoneField = phoneField;
            return this;
        }

        public Builder setEmailField(@NonNull String emailField) {
            this.emailField = emailField;
            return this;
        }

        public Builder addCustomField(@NonNull String fieldName) {
            if (!customFields.contains(fieldName)) {
                customFields.add(fieldName);
            }
            return this;
        }

        public FirestoreUserSchema build() {
            return new FirestoreUserSchema(this);
        }
    }
}
