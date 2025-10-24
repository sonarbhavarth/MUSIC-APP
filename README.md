# Music Player App

Android music player with local storage and Google Drive support.

## CI/CD Setup

### Prerequisites
1. Create a Firebase project at https://console.firebase.google.com
2. Add your Android app to Firebase
3. Download `google-services.json` and place it in `app/` directory

### GitHub Secrets Setup
Add these secrets to your GitHub repository (Settings > Secrets and variables > Actions):

1. **FIREBASE_APP_ID**
   - Get from Firebase Console > Project Settings > General
   - Format: `1:123456789:android:abcdef123456`

2. **FIREBASE_SERVICE_ACCOUNT**
   - Go to Firebase Console > Project Settings > Service Accounts
   - Click "Generate new private key"
   - Copy the entire JSON content

### Firebase App Distribution Setup
1. Go to Firebase Console > App Distribution
2. Create a tester group named "testers"
3. Add tester emails to the group

### Deploy
Push to `main` or `master` branch to trigger automatic build and deployment.

## Manual Build
```bash
./gradlew assembleDebug
```

APK location: `app/build/outputs/apk/debug/app-debug.apk`
