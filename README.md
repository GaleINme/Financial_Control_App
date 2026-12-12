# LifeOS — Personal Finance, Food, Health & Comms for Android

[![Website](https://img.shields.io/badge/Website-LifeOS%20Pages-059669?style=for-the-badge)](https://galeinme.github.io/Financial_Control_App/)
[![Latest Release](https://img.shields.io/github/v/release/GaleINme/Financial_Control_App?style=for-the-badge&color=10B981)](https://github.com/GaleINme/Financial_Control_App/releases/latest)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-38BDF8?style=for-the-badge)](#)
[![Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-A78BFA?style=for-the-badge)](#)

**LifeOS** (`io.github.galeinme.lifeos`) is a native Android personal operating system built with **Kotlin**, **Jetpack Compose**, **Material 3** (System / Light / Dark themes), and clean **MVVM** architecture. It unifies **Finance**, **Food & Calories**, **Health Connect**, and **Communications** with offline-first Room storage, biometric & `FLAG_SECURE` protection, optional private Google Drive AppData sync, and **Google Gemini** multimodal AI.

---

## Download Signed Release APK (Free Direct Install)

Open the live landing page or latest release directly on your Android phone:

- **Website & Install Guide:** https://galeinme.github.io/Financial_Control_App/
- **Latest Release Page & SHA-256:** https://github.com/GaleINme/Financial_Control_App/releases/latest
- **Direct Latest Signed APK:** https://github.com/GaleINme/Financial_Control_App/releases/latest/download/LifeOS-latest.apk
- **Direct v1.4.0 APK:** https://github.com/GaleINme/Financial_Control_App/releases/download/v1.4.0/LifeOS-v1.4.0.apk
- **Auto-Updates via [Obtainium](https://obtainium.imranr.dev/):** Add `https://github.com/GaleINme/Financial_Control_App` in Obtainium to receive automatic update alerts directly from GitHub Releases.

> **Sideloading Notes (Play Protect & Android 13+):**
> - If **Google Play Protect** flags the APK (new signing certificate or Notification Listener permission), tap **More details → Install anyway**, or install via `adb install -r LifeOS-v1.4.0.apk`.
> - On **Android 13+**, to enable Notification Access for the Comms Hub after sideloading, open **Settings → Apps → LifeOS → ⋮ → Allow restricted settings** once.

---

## Core Modules

### 1. Dashboard
- Monthly Net Cashflow & **Financial Power Score (0–100)**.
- **Net Calorie Balance** comparing today's food intake against Health Connect calories burned.
- Health Pulse snapshot (steps, sleep duration, resting heart rate).
- Unread message counts across WhatsApp, Messenger, and Instagram.
- **Daily AI Brief** synthesizing recent Finance, Food, and Health data into 3–4 concrete action items.

### 2. Finance
- Import **PDF, CSV, or screenshot statements** (local CSV parser + Gemini multimodal extraction) with SHA-256 deduplication review before saving.
- Optional **Real-Time Payment Capture** (disabled by default) via `NotificationListenerService` for Malaysian & global banking/e-wallet apps (Maybank MAE, Touch 'n Go eWallet, CIMB OCTO, GrabPay, GXBank, Google Wallet, etc.) into one-tap Pending Approvals.
- Monthly income vs. expenses chart, category spending breakdown, recurring commitment detector, searchable ledger, **Financial Power Index**, and **Estimated Credit Health Score (300–850 internal estimate)**.

### 3. Food & Calories
- **CameraX** instant meal capture and Gallery picker with automatic temp/deleted image cleanup.
- Gemini Vision nutrition estimation supporting **Asian/Malaysian** and **Western** cuisines with per-dish portions, calories, and macros (Protein / Carbs / Fat).
- Editable review dialog with meal tags (Breakfast, Lunch, Dinner, Snack) and a daily calorie progress ring synced with Health Connect burn.

### 4. Health (Android Health Connect)
- Native **Health Connect SDK** foreground sync for `StepsRecord`, `SleepSessionRecord`, `HeartRateRecord`, `TotalCaloriesBurnedRecord`, `ActiveCaloriesBurnedRecord`, `ExerciseSessionRecord`, and `WeightRecord` (no background health read permission required).
- Prominent in-app Health Connect disclosure plus Android 14+ permissions rationale (`ACTION_SHOW_PERMISSIONS_RATIONALE` + `VIEW_PERMISSION_USAGE`).
- 14–30 day local Room cache with optional manual/screenshot entry for Stress & Energy Score and AI 7–14 day wellness analysis (general wellness tracking only).

### 5. Communications
- Filtered `NotificationListenerService` for **WhatsApp**, **WhatsApp Business**, **Messenger**, and **Instagram**.
- Automatically strips ongoing/system noise ("Checking for new messages", "Chat heads active"), prunes read alerts older than 30 days, and excludes notification previews from Google Drive backups.
- VIP sender pinning, mute/ignore noisy groups, swipe-to-mark-read, tap-to-open conversation via bounded `PendingIntent` cache, and **inline replies** via `RemoteInput`.

---

## Privacy, Security & Compliance
- **Offline-First Mode:** Use all core features 100% locally without signing in via **Continue Offline (Local Only)**, or optionally connect Google Drive sync later in Settings.
- **Transport Security (RFC 8446 / RFC 9110):** Enforces strict HTTPS-only transport (`usesCleartextTraffic="false"`, `@xml/network_security_config`, system CAs only, TLS 1.3/1.2 via `ConnectionSpec.RESTRICTED_TLS` / `MODERN_TLS`, no HTTP downgrade redirects).
- **Google Sign-In & Private Drive AppData Sync:** Uses only free, non-sensitive OAuth 2.0 scopes (`email`, `profile`, `drive.appdata`) inside Google Drive's hidden `appDataFolder` space, compliant with the [Google API Services User Data Policy (Limited Use)](https://developers.google.com/terms/api-services-user-data-policy). Supports **RFC 7009 OAuth 2.0 Token Revocation** on account deletion.
- **Hardware-Backed API Key Encryption & Backup Hardening:** Gemini API keys are stored strictly on-device in AES-256-GCM / Android Keystore `EncryptedSharedPreferences` (with session-only memory fallback if Keystore is unavailable—never plaintext on disk). Android Auto Backup and API 31+ device-to-device data extraction are disabled (`allowBackup="false"`, `backup_rules.xml`, `data_extraction_rules.xml`).
- **Biometric Lock & Screen Privacy:** Optional AndroidX `BiometricPrompt` lock on launch and after 15s backgrounding, paired with `WindowManager.LayoutParams.FLAG_SECURE` to block screenshots and Recents thumbnails.
- **Full Data Control & Deletion:** Local JSON backup/restore, CSV export/import, **Clear App Data** (wipes Room DB, preferences, meal photos, and camera cache), and **Delete Account & All Data** (deletes Drive AppData backup, revokes OAuth token, and wipes all local data).
- **Website & Legal Pages:** [Home](https://galeinme.github.io/Financial_Control_App/) · [Privacy Policy](https://galeinme.github.io/Financial_Control_App/privacy.html) · [Terms of Service](https://galeinme.github.io/Financial_Control_App/terms.html) · [Account & Data Deletion](https://galeinme.github.io/Financial_Control_App/data-deletion.html)

---

## First-Run Setup
1. **Launch LifeOS:** Tap **Continue Offline (Local Only)** to start immediately, or **Continue with Google** for optional private Google Drive AppData sync.
2. *(Optional)* **Google Cloud Console (free OAuth setup for Google Drive Sync):**
   - Enable the **Google Drive API**.
   - Configure the **OAuth Consent Screen** with non-sensitive scopes (`drive.appdata`, `userinfo.email`, `userinfo.profile`).
   - Create **Android OAuth 2.0 Client ID(s)** matching package `io.github.galeinme.lifeos` and your signing certificate's **SHA-1** fingerprint (Debug SHA-1 for local dev, Release SHA-1 for published APKs).
3. Open **Settings** (top-right gear) and optionally enter your **Gemini API Key** (default model: `gemini-4-hydrogen`).
4. Open **Health** → review disclosure & grant Health Connect permissions (in Samsung Health, enable **Settings → Health Connect**).
5. Open **Comms** → review disclosure & enable Android Notification Access.
6. *(Optional)* Enable **Biometric Lock**, **Theme Mode** (System / Light / Dark), and **Real-Time Payment Capture** in Settings.

---

## Build Locally & Automated Signed CI Releases

### Local Debug Build & Unit Tests
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

### Local Signed Release APK / AAB
Add your keystore details to `local.properties` (never committed):
```properties
RELEASE_STORE_FILE=C:\\path\\to\\lifeos-release.jks
RELEASE_STORE_PASSWORD=your_store_password
RELEASE_KEY_ALIAS=lifeos-release
RELEASE_KEY_PASSWORD=your_key_password
```
Then build the R8-optimized signed APK or Play Bundle:
```bash
./gradlew :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
# or ./gradlew :app:bundleRelease
```

### GitHub Actions Release Pipeline
Pushing any tag matching `v*` (e.g., `git tag -a v1.4.0 -m "LifeOS v1.4.0" && git push origin v1.4.0`) triggers [`.github/workflows/android-release.yml`](.github/workflows/android-release.yml), which runs unit tests + `lintRelease`, signs the R8-shrunk Release APK using these 4 GitHub Repository Secrets, verifies it with `apksigner`, and publishes `LifeOS-<tag>.apk`, `LifeOS-latest.apk`, and `LifeOS-<tag>.sha256` to GitHub Releases:
- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`
