# ITKODERS APP STORE

**ITKODERS APP STORE** — 100% free, ad-free native Android application marketplace built with Kotlin, Jetpack Compose, Material 3, Room, WorkManager, OkHttp, Firebase Auth (Google Sign-In via Credential Manager), Cloud Firestore, Firebase Storage, Firebase Cloud Messaging, and Firebase AI Logic (Gemini).

## Core Features
- **Default Language**: Uzbek (Latin) (`uz`), with full dynamic switching to Russian (`ru`), English (`en`), and Tajik (`tg`).
- **Two Animated Themes**: Dark Premium, Light Premium, plus System mode.
- **45 Screens**: Splash, Onboarding, Home Dashboard, Categories, Category Apps, Search, Search Results with advanced filters, App Details, Full-screen Screenshot Viewer, App Comparison, Downloads, Download Manager, Download History, Update Center, Favorites, Favorite Folders, Collections, Notifications, Profile, Google Login, Account Settings, Developer Registration/Dashboard/Submit/Edit/History/Portfolio/Analytics/Beta, Super Admin Dashboard/Moderation/Users/Developers/Categories/Banners/Reviews/Reports/Analytics/Logs/Announcements, AI Assistant, Language/Theme/Notification/Privacy/About Settings.
- **Real APK Download & Verification Engine**: OkHttp streaming downloads with HTTP `Range` pause/resume, speed/progress tracking, WorkManager background continuity, SHA-256 checksum verification, `PackageManager` APK inspection, signing certificate compatibility verification, and `FileProvider` Android Package Installer confirmation.
- **Super Admin Moderation**: Only Super Admin-approved (`status == "APPROVED"`) applications appear in the public catalog.

## Firebase Provisioning & Console Notes
- **Firestore Database ID**: `ai-studio-android-itkoders-5602b465-1da1-4fcd-a266-88363b623892`
- **Firebase Storage Bucket**: `talim-markazi-e7ad3.firebasestorage.app`
- **Firestore & Storage Rules**: `firestore.rules` and `storage.rules` at project root.
- **Note on Firebase Storage**: Deploy `storage.rules` via Firebase CLI (`firebase deploy --only storage`) after enabling Firebase Storage in the Firebase Console for APK file uploads, or paste a direct HTTPS `.apk` release URL in the Developer Submit form.

## Build & Run Commands
- Compile debug APK: `gradle assembleDebug`
- Run unit & Robolectric tests: `gradle :app:testDebugUnitTest`
- Run Firestore security rules tests (with emulator on port 8085): `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`

## Testing Checklist
- [x] Splash & Onboarding with custom ITKODERS generated logo and multi-language switcher
- [x] Guest browsing & Google Sign-In via Credential Manager
- [x] Real APK download queue, progress, SHA-256 verification & FileProvider installer handoff
- [x] Automatic installed-app update detection in Update Center
- [x] Multi-language switching (`uz`, `ru`, `en`, `tg`) & Dark/Light Premium animated theme switching
- [x] Developer APK picker, manifest inspection & submission (`PENDING` -> Super Admin approval)
- [x] Super Admin catalog sync, moderation, user/developer management & audit log
- [x] Firebase AI Logic streaming assistant (`AiAssistantScreen`)
- [x] Firestore Zero-Trust Security Rules verified on emulator
