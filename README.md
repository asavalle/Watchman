# Watchman

**Watchman** is a lightweight, MDM-managed personal accountability browser and link controller for Android, built around the principles of **Digital Minimalism** and intentional device usage.

> [!IMPORTANT]
> **Managed Device Required:** Watchman relies on Android Enterprise App Restrictions (`RestrictionsManager`) for security and policy enforcement. The app **requires an Android device managed by an MDM / EMM platform** (e.g., ManageEngine MDM Plus, Microsoft Intune, VMware Workspace ONE, Knox Manage) or configured with a Device Owner / Profile Owner test tool (like TestDPC). Watchman cannot be configured via an in-app settings UI on unmanaged personal devices.

---

## 📖 Philosophy & Overview

In an era of hyper-stimulating mobile web browsing, social media redirects, and impulsive link-clicking, Watchman introduces intentional **digital friction** to your Android device.

Instead of operating as an open-ended web browser, Watchman intercepts all incoming web links (`http://` / `https://`) across your system and enforces:
* **Cooling-Off Periods:** A mandatory 60-second pause when opening web links from communication apps (e.g., Google Messages, Signal, Gmail, Outlook).
* **Accidental Click Protection:** Canceling during the 60-second friction timer closes the browser without loading the page or logging the URL.
* **Controlled 3-Minute Web Sessions:** Browsing sessions automatically terminate after 3 minutes and are strictly locked to the initial host domain.
* **Daily Accountability SMS Digest:** All visited web domains are compiled and automatically texted once every 24 hours to a designated accountability partner.
* **Dedicated Gemini AI Launcher:** Provides isolated access to Google Gemini (`gemini.google.com`) with voice input support while strictly blocking external link navigation.

Watchman is managed centrally via **Android App Restrictions (Managed Configurations)**, ensuring configuration settings (phone numbers, schedules, whitelisted apps) cannot be altered directly on the device.

---

## ✨ Features

- **Link Friction & Cooling-Off Timer:** Intercepts incoming web links and forces a 60-second countdown before activating the "Open Form" button.
- **Controlled WebView Sessions:** Limits web sessions to 3 minutes, with an on-screen timer and an accessible "Done / Close" button padded below the status bar.
- **Domain Navigation Lock:** Restricts in-app browsing to the initial root domain (allows OAuth/login redirects, blocks external link hopping).
- **Automated Daily SMS Log (`DailySmsWorker`):** Background worker runs once every 24 hours (e.g., 9:00 PM or 8:00 AM) to send an SMS digest of logged domains via Android `SmsManager`.
- **Dedicated Gemini AI Client (`GeminiActivity`):** Separate home screen launcher icon for Google Gemini (`gemini.google.com`) with voice input (`RECORD_AUDIO`) and domain lockdown.
- **Multitasking & System Insets:** Supports Android Recent Apps / Multitasking so users can copy 2FA codes from SMS/Email without losing active web sessions.
- **MDM Managed Configurations:** All rules, contact info, and whitelists are enforced through Enterprise Mobility Management (EMM/MDM) policies.

---

## ⚙️ Managed Configuration Keys (MDM Schema)

Watchman exposes the following parameters via `res/xml/app_restrictions.xml`:

| Key | Type | Description | Default Value |
| :--- | :--- | :--- | :--- |
| `accountability_phone_number` | String | Accountability partner's phone number in E.164 format (e.g., `+13215550199`). | `""` |
| `daily_sms_time` | String | 24-Hour format (`HH:mm`) for the daily SMS digest schedule (e.g., `21:00` or `08:00`). | `"21:00"` |
| `allowed_instant_packages` | String | Comma-separated package names allowed to open web URLs immediately without friction. | `com.fpl.android,com.parkmobile.parkmobile,com.paybyphone,com.duosecurity.duomobile` |
| `allowed_instant_domains` | String | Comma-separated domain names allowed to open immediately without friction (e.g., `bible.com,dailybibleverse.org`). | `""` |

---

## 🚀 Installation & MDM Deployment Guide

### Prerequisites
1. Build the APK using Android Studio (**Build > Generate App Bundles or APKs > Generate APKs**) or command line:
   ```bash
   ./gradlew assembleDebug
   ```
2. Locate your compiled APK file at `app/build/outputs/apk/debug/app-debug.apk`.

---

### 🟢 ManageEngine Mobile Device Manager Plus (Tested Setup)

1. **Upload APK to App Repository:**
   * Log into ManageEngine MDM Plus.
   * Go to **App Management** (or **Device Mgmt > App Repository**).
   * Click **Add App > Enterprise App > Android**.
   * Upload `app-debug.apk`. ManageEngine will automatically detect the app package `com.personal.watchman` and its App Restrictions schema.

2. **Configure App Permissions:**
   * Under the **Permissions** tab:
     * **SMS**: Set to **`Allow`** *(Mandatory for silent background SMS digests)*.
     * **Microphone**: Set to **`Allow`** *(Recommended for Gemini voice input)*.
     * **Block app uninstallation**: Set to **`Allow`** *(Recommended for accountability enforcement)*.
     * **All other Advanced Permissions**: Set to **`Deny`**.

3. **Configure Managed App Configurations:**
   * Under the **App Configurations** tab, populate the fields:
     * **Accountability Partner Phone Number:** Enter in E.164 format (e.g., `+13215550199`).
     * **Daily SMS Digest Time (24-Hour HH:mm):** Enter preferred 24-hour time (e.g., `09:00` or `21:00`).
     * **Instant-Allow App Package Names:** Enter comma-separated packages (e.g., `com.fpl.android, com.parkmobile.parkmobile, com.paybyphone, com.duosecurity.duomobile`).
     * **Instant-Allow Domains:** Enter comma-separated domain names (e.g., `bible.com, dailybibleverse.org`).
   * Click **Save**.

4. **Distribute to Device:**
   * Select Watchman in your App Repository and click **Distribute Apps**.
   * Select your target device or group and choose **Silent Install / Automated Installation**.

---

### 🟡 Other MDM / EMM Systems (Untested Reference Instructions)

Watchman adheres to standard Android Enterprise App Restrictions (`android.content.APP_RESTRICTIONS`). You can deploy Watchman to any Android Enterprise compatible MDM (e.g., Microsoft Intune, VMware Workspace ONE, VMware AirWatch, Hexnode, Knox Manage, Kandji):

1. **Upload App:**
   * Upload `app-debug.apk` as a Private / Enterprise Line-of-Business (LOB) Android App in your EMM Console.

2. **Configure App Restrictions / App Configuration Policy:**
   * Create an **App Configuration Policy** targeting `com.personal.watchman`.
   * Your MDM system will read the embedded XML schema and generate configuration fields for:
     * `accountability_phone_number` (String, E.164 format)
     * `daily_sms_time` (String, `HH:mm`)
     * `allowed_instant_packages` (String, comma-separated)
     * `allowed_instant_domains` (String, comma-separated)

3. **Grant App Permissions:**
   * Set Runtime Permission Policy for `android.permission.SEND_SMS` to **Auto-Grant / Always Allow**.
   * Set Runtime Permission Policy for `android.permission.RECORD_AUDIO` to **Auto-Grant / Always Allow**.

4. **Default Browser Configuration:**
   * Set Watchman (`com.personal.watchman`) as the **Default Web Browser Handler** in your MDM Device Profile / Restrictions payload.

---

## 🛠️ Building & Developing

### Project Structure
```text
Watchman/
├── app/
│   ├── src/main/java/com/personal/watchman/
│   │   ├── MainActivity.kt        # URL Intent receiver, friction screen, and locked WebView
│   │   ├── GeminiActivity.kt      # Dedicated Google Gemini AI activity with domain lockdown
│   │   ├── DailySmsWorker.kt      # WorkManager worker for 24-hour scheduled SMS digests
│   │   ├── LogStore.kt            # SharedPreferences log manager for visited domains
│   │   ├── RestrictionsReceiver.kt# BroadcastReceiver for MDM policy changes & device reboot
│   │   └── WatchmanApp.kt         # Application class scheduling WorkManager jobs
│   └── src/main/res/xml/
│       └── app_restrictions.xml   # Android App Restrictions schema for MDM management
├── FUTURE_IMPROVEMENTS.md         # Development roadmap & planned features
└── README.md                      # Project documentation
```

### Build Commands
```bash
# Build Debug APK
./gradlew assembleDebug

# Run Kotlin Compiler check
./gradlew app:compileDebugKotlin
```

---

## 📄 License
Personal & Open Source Accountability Project.
