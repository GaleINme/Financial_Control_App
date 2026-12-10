# LifeOS — Personal Finance, Food, Health & Comms for Android

[![Latest Release](https://img.shields.io/github/v/release/GaleINme/Financial_Control_App?style=for-the-badge&color=10B981)](https://github.com/GaleINme/Financial_Control_App/releases/latest)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-38BDF8?style=for-the-badge)](#)
[![Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-A78BFA?style=for-the-badge)](#)

**LifeOS** is a native Android personal operating system built with **Kotlin**, **Jetpack Compose**, **Material 3** (System / Light / Dark themes), and clean **MVVM** architecture. It unifies **Finance**, **Food & Calories**, **Health Connect**, and **Communications** with local-first Room storage, biometric protection, private Google Drive AppData sync, and **Google Gemini** multimodal AI.

---

## Download APK (Wireless Install)

Open the latest release directly on your Android phone:

- **Latest Release:** https://github.com/GaleINme/Financial_Control_App/releases/latest
- **Direct v1.3.0 APK:** https://github.com/GaleINme/Financial_Control_App/releases/download/v1.3.0/LifeOS-v1.3.0.apk

> Download `LifeOS-v1.3.0.apk` on your phone, tap it from Downloads, allow *"Install unknown apps"* for your browser if prompted, and tap **Install**.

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
- Optional **Real-Time Payment Capture** via `NotificationListenerService` for Malaysian & global banking/e-wallet apps (Maybank MAE, Touch 'n Go eWallet, CIMB OCTO, GrabPay, GXBank, Google Wallet, etc.) into one-tap Pending Approvals.
- Monthly income vs. expenses chart, category spending breakdown, recurring commitment detector, searchable ledger, **Financial Power Index**, and **Estimated Credit Health Score (300–850 internal estimate)**.

### 3. Food & Calories
- **CameraX** instant meal capture and Gallery picker.
- Gemini Vision nutrition estimation supporting **Asian/Malaysian** and **Western** cuisines with per-dish portions, calories, and macros (Protein / Carbs / Fat).
- Editable review dialog with meal tags (Breakfast, Lunch, Dinner, Snack) and a daily calorie progress ring synced with Health Connect burn.

### 4. Health (Samsung Health via Health Connect)
- Native **Health Connect SDK** integration for `StepsRecord`, `SleepSessionRecord`, `HeartRateRecord`, `TotalCaloriesBurnedRecord`, `ActiveCaloriesBurnedRecord`, `ExerciseSessionRecord`, and `WeightRecord`.
- Android 14+ compliant permissions rationale (`ACTION_SHOW_PERMISSIONS_RATIONALE` + `VIEW_PERMISSION_USAGE`).
- 14–30 day local Room cache + periodic **WorkManager** background sync + optional manual/screenshot entry for Samsung Health Stress & Energy Score.
- AI 7–14 day wellness analysis and 3–5 actionable recommendations (general wellness tracking only).

### 5. Communications
- Filtered `NotificationListenerService` for **WhatsApp**, **WhatsApp Business**, **Messenger**, and **Instagram**.
- Automatically strips ongoing/system noise ("Checking for new messages", "Chat heads active").
- VIP sender pinning, mute/ignore noisy groups, swipe-to-mark-read, tap-to-open conversation via cached `PendingIntent`, and **inline replies** via `RemoteInput`.

---

## Privacy, Security & Compliance
- **Transport Security (RFC 8446 / RFC 9110):** Enforces strict HTTPS-only transport (`usesCleartextTraffic="false"`, `@xml/network_security_config`, system CAs only, TLS 1.3/1.2 via `ConnectionSpec.RESTRICTED_TLS` / `MODERN_TLS`, no HTTP downgrade redirects).
- **Google Sign-In & Private Drive AppData Sync:** Uses only minimal scopes (`email`, `profile`, `drive.appdata`) inside Google Drive's hidden `appDataFolder` space, compliant with the [Google API Services User Data Policy (Limited Use)](https://developers.google.com/terms/api-services-user-data-policy). Supports **RFC 7009 OAuth 2.0 Token Revocation** on account deletion.
- **Hardware-Backed Encryption & Backup Hardening (ISO/IEC 27001 / OWASP MASVS):** API keys (`AIza…` / `AQ.…`) are stored strictly on-device in AES-256-GCM / Android Keystore `EncryptedSharedPreferences`. Android Auto Backup and API 31+ device-to-device data extraction are explicitly disabled (`backup_rules.xml`, `data_extraction_rules.xml`).
- **Biometric Lock & Screen Privacy:** Optional AndroidX `BiometricPrompt` lock on launch paired with `WindowManager.LayoutParams.FLAG_SECURE` to block screenshots and Recents thumbnail leaks.
- **Full Data Control & Deletion (GDPR / CCPA / PDPA / Google Play):** Local JSON backup/restore, CSV export/import, **Clear App Data**, and **Delete Account & All Data** (deletes Drive AppData backup, revokes OAuth token, and wipes all local databases, preferences, and encrypted secrets).
- **Legal & Policy Pages:** [Privacy Policy](docs/privacy.html) · [Terms of Service](docs/terms.html) · [Account & Data Deletion](docs/data-deletion.html)

---

## First-Run Setup
1. **Google Cloud Console (one-time OAuth setup for Google Sign-In & Drive Sync):**
   - Enable the **Google Drive API**.
   - Configure the **OAuth Consent Screen** (add your Google email under **Test users** while in Testing mode).
   - Create an **Android OAuth 2.0 Client ID** matching package `com.example.financialcontrolapp` and your signing certificate's **SHA-1** fingerprint. *(If sign-in isn't registered yet, LifeOS displays the exact installed APK SHA-1 right on the sign-in screen.)*
2. Launch **LifeOS** and tap **Continue with Google**.
3. Open **Settings** (top-right gear) and enter your **Gemini API Key** (default model: `gemini-4-hydrogen`).
4. Open **Health** → grant Health Connect permissions → in Samsung Health enable **Settings → Health Connect**.
5. Open **Comms** → tap **Open Settings** to enable Android Notification Access.
6. *(Optional)* Enable **Biometric Lock**, **Theme Mode** (System / Light / Dark), and **Real-Time Payment Capture** in Settings.

---

## Build Locally & CI Signing

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

To ensure GitHub Release APKs keep the **same SHA-1** as your local Android Studio builds (so Google Sign-In works and updates install cleanly over previous builds), add your base64-encoded `~/.android/debug.keystore` as a repository secret named `ANDROID_DEBUG_KEYSTORE_BASE64`.
