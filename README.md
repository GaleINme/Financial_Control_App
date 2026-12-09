# Pulse Command — Personal Lifestyle & Financial Control App

[![Latest Release](https://img.shields.io/github/v/release/GaleINme/Financial_Control_App?style=for-the-badge&color=10B981)](https://github.com/GaleINme/Financial_Control_App/releases/latest)
[![GitHub Pages](https://img.shields.io/badge/Website-GitHub%20Pages-38BDF8?style=for-the-badge)](https://galeinme.github.io/Financial_Control_App/)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-A78BFA?style=for-the-badge)](#)

A native, dark-mode-first Android personal command center built with **Kotlin**, **Jetpack Compose**, **Material 3**, and **MVVM** architecture. Unifies **Finance**, **Food & Calories**, **Health Connect**, and **Communications** with strict **local-first privacy** (Room Database + Biometric Lock + Encrypted API Key Storage) and **Google Gemini multimodal AI**.

---

## Download APK (No USB Cable Needed)

Open this page or the live GitHub Page directly on your Android phone:

- **Web Landing Page:** https://galeinme.github.io/Financial_Control_App/
- **Direct Latest APK Download:** https://github.com/GaleINme/Financial_Control_App/releases/latest
- **Direct v1.0.0 APK:** https://github.com/GaleINme/Financial_Control_App/releases/download/v1.0.0/PulseCommand-v1.0.0.apk

> On your phone: download the `.apk`, tap it in your Downloads bar, allow *"Install unknown apps"* for your browser if prompted, and tap **Install**.

---

## Core Modules

### 1. Unified Dashboard
- Monthly Net Cashflow & **Financial Power Score (0–100)**.
- **Net Calorie Balance** comparing today's Food Intake against Health Connect calories burned.
- Latest Health Snapshot (steps, sleep duration, resting heart rate).
- Unread message counts across WhatsApp, Messenger, and Instagram.
- **Daily AI Digest** ("Generate Today's Brief") synthesizing cross-module priorities into 3–4 concrete action items.

### 2. Financial Monitor
- Import **PDF, CSV, or screenshot statements** (local CSV parser + Gemini multimodal extraction for PDFs/images) with SHA-256 deduplication review before saving.
- Optional **Real-Time Payment Capture** via `NotificationListenerService` for Malaysian/global banking & e-wallet apps (Maybank MAE, Touch 'n Go eWallet, CIMB OCTO, GrabPay, DuitNow, etc.) into one-tap Pending Approvals.
- Monthly income vs. expenses chart, spending category donut chart, recurring commitment detector, searchable ledger, **Financial Power Index**, and **Estimated Credit Health Score (300–850 internal estimate)**.

### 3. Food & Calorie Tracker
- **CameraX** instant meal capture and Gallery picker.
- Gemini Vision nutrition analysis supporting **Asian/Malaysian** and **Western** cuisines with per-dish breakdown, portions, calories, and macros (Protein / Carbs / Fat).
- Editable review dialog with meal tags (Breakfast, Lunch, Dinner, Snack) and a daily calorie progress ring synced with Health Connect burn.

### 4. Health Monitor (Samsung Health via Health Connect)
- Native **Health Connect SDK** integration for `StepsRecord`, `SleepSessionRecord`, `HeartRateRecord`, `TotalCaloriesBurnedRecord`, `ActiveCaloriesBurnedRecord`, `ExerciseSessionRecord`, and `WeightRecord`.
- Android 14+ compliant permissions rationale (`ACTION_SHOW_PERMISSIONS_RATIONALE` + `VIEW_PERMISSION_USAGE`).
- 14–30 day local Room cache + periodic **WorkManager** background sync + optional manual/screenshot fallback for Samsung Health Stress & Energy Score.
- AI 7–14 day wellness analysis and 3–5 actionable recommendations (general wellness tracking only).

### 5. Unified Communications Hub
- Filtered `NotificationListenerService` for **WhatsApp**, **WhatsApp Business**, **Messenger**, and **Instagram**.
- Strips ongoing/system noise ("Checking for new messages", "Chat heads active").
- VIP sender pinning, mute/ignore noisy groups, swipe-to-mark-read, tap-to-open exact conversation via cached `PendingIntent`, and **inline replies** via `RemoteInput`.

---

## Privacy, Security & Cloud Sync
- **Google Sign-In Gate & Private Drive Sync:** Sign in with your Google account to unlock the app and automatically back up/restore all transactions, meals, health snapshots, notifications, and settings to Google Drive's hidden `appDataFolder` space (accessible only by Pulse Command).
- **Encrypted Secrets:** Your Gemini API key stays strictly on-device inside hardware-backed `EncryptedSharedPreferences`.
- **Biometric Lock:** Optional AndroidX `BiometricPrompt` lock on app launch.
- **Full Backup, Restore & Reset:** Automatic Google Drive sync, one-tap local JSON backup/restore, CSV export/import, and a one-tap **Clear App Data (Start Fresh)** control in Settings.

---

## First-Run Device Setup
1. **Google Cloud Console (one-time OAuth setup for Google Sign-In & Drive Sync):** Enable the **Google Drive API**, configure the OAuth consent screen (add your email as a test user if in Testing mode), and create an **Android OAuth 2.0 Client ID** matching package `com.example.financialcontrolapp` and your signing SHA-1 fingerprint.
2. Launch the app and tap **Continue with Google** (existing Google Drive backups are restored automatically on a fresh device).
3. Tap the **Settings** gear icon (top-right) and enter your **Google Gemini API Key** (default model: `gemini-4-hydrogen`).
4. Open **Health** → tap **Grant** for Health Connect permissions → in Samsung Health enable **Settings → Health Connect**.
5. Open **Comms** → tap **Open Settings** on the onboarding banner to enable Android Notification Access.
6. *(Optional)* Enable **Biometric Lock** and **Real-Time Payment Capture** in Settings.

---

## Build Locally
```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```
The installable APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
