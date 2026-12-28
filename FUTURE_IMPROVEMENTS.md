# Watchman — Future Improvements & Features

This document tracks planned features and proposed enhancements for future versions of Watchman.

---

## 1. Domain Whitelisting (`allowed_instant_domains`) — [IMPLEMENTED v1.1]
* **Status:** Implemented in `MainActivity.kt` & `app_restrictions.xml`.
* **Goal:** Allow specific website domains (e.g., `bible.com`, `dailybibleverse.org`, `youversion.com`) to open instantly in Watchman without triggering the 60-second friction timer or being blocked, regardless of which app or NFC tag opened the link.
* **MDM Configuration:** Add domain names to the `allowed_instant_domains` field in ManageEngine MDM (comma-separated list).

---

## 2. NFC Package Whitelisting Support — [AVAILABLE]
* **Goal:** Allow NFC tags and bracelets (such as Bible verse tags) to launch Watchman instantly by package name.
* **Usage:** Add Android's NFC system packages (`com.android.nfc`, `com.google.android.nfc`) to `allowed_instant_packages` in MDM configuration.

---

## 3. Passkey & WebAuthn (`CredentialManager`) Integration — [PLANNED]
* **Goal:** Support native Android Passkey creation and login (FIDO2 / WebAuthn / Bitwarden / Fingerprint / Face Unlock) within embedded WebView authentication flows.
* **Technical Roadmap:** Implement a Javascript Interface bridge connecting `navigator.credentials.get()` / `.create()` calls inside WebView directly to Android 14+ `androidx.credentials:credentials` CredentialManager API.

---

## 4. Custom App Icons & Dedicated Gemini Launcher Icon — [PLANNED]
* **Goal:** Add custom app icons for Watchman and set a distinct Gemini AI logo icon for the `GeminiActivity` launcher shortcut in `AndroidManifest.xml`.
* **Technical Roadmap:** Add launcher mipmap/drawable assets and update `android:icon` on `<activity android:name=".GeminiActivity">`.
