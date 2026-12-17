# BPN Architecture

## Android Application
- **Language:** Java 11
- **Layouts:** XML
- **Architecture Pattern:** Repository Pattern with foundational manager classes.
- **Minimum SDK:** 26
- **Target SDK:** 37

## Backend
- **Platform:** Node.js + Express.js
- **Hosting:** Ubuntu
- **Storage:** Local filesystem (Ubuntu)
- **Database:** Firebase Firestore (Metadata) + Realtime Database (Chat)

## Key Components
- `FirebaseManager`: Handles common Firebase operations.
- `AuthManager`: Manages authentication and user sessions.
- `FirestoreManager`: Database interactions.
- `UploadManager`: Ubuntu file upload/download.
- `AdMobManager`: Advertising integration.
