# RoamBridge 📱✈️

> **Secure Home SIM Gateway & Intelligent SMS Daemon for Travelers and Remote Operators**

RoamBridge is a native Android background daemon designed to turn a home smartphone (equipped with your primary home SIM card) into an automated, secure relay hub. It seamlessly forwards inbound SMS messages, OTP codes, banking notifications, and personal texts to your primary device via **Telegram** or **Email** while you are traveling abroad.

---

## 🌟 Key Features & Implemented Capabilities

### 1. 📩 Intelligent Inbound SMS & OTP Relaying
* **Instant Forwarding**: Automatically captures incoming carrier SMS messages and dispatches them in real-time via Telegram or Email.
* **Smart SMS Classifier**: Categorizes incoming messages into 5 distinct topics:
  * 🔐 **OTP & Verification Codes**: High-priority formatting with large, copyable OTP code blocks.
  * 🏦 **Banking & Financial**: Alerts for transaction notifications and card updates.
  * 💡 **Utilities & Bills**: Recurring services, bills, and subscription alerts.
  * 💬 **Personal Messaging**: Standard incoming carrier texts.
  * 🚫 **Spam & Telemarketing**: Automatic detection and configurable drop rules.
* **Per-Topic Rules**: Enable or disable Telegram/Email forwarding independently for each SMS category.

### 2. 🔀 Flexible Operational Modes
* **Quick Setup Mode (Managed Mode)**:
  * Zero-friction setup designed for non-technical users.
  * **Automated Telegram Bot Pairing**: Connect your home device to Telegram by simply sending your unique 8-character pairing code (e.g. `RB-A1B2C3D4`) to the official RoamBridge bot.
  * **Managed Relay / Quick Gmail**: Easy email forwarding using managed relay or single-step Gmail App Password configuration.
* **Developer Mode (Advanced Customization)**:
  * Connect your own custom Telegram Bot Token & Chat ID.
  * Configure custom direct **SMTP** servers (port 465/587, SSL/TLS) and custom **IMAP** servers.

### 3. 📤 Remote Reverse SMS (Send SMS From Home SIM)
* **Telegram Command Dispatch**: Reply to your Telegram bot with `/sms <phone_number> <message>` (or `/status`, `/help`) to dispatch SMS messages remotely from your home carrier SIM.
* **IMAP Email Command Dispatch**: Send an email to your home inbox with subject `[SEND-SMS: <YOUR_PIN>]` to trigger carrier SMS dispatch remotely.
* **Outbound SMS Rate Limiting**: Protection against abuse with configurable hourly rate limits (e.g., max 10 SMS/hour).
* **Authorized Sender Allowlist**: Enforces strict sender email allowlists and minimum 6-character secret PIN verification for remote commands.

### 4. 🔒 Hardware-Backed Hybrid App Lock & Security Hardening
* **Hybrid App Lock**:
  * Protects app access using a **4–6 digit Security PIN** combined with **Biometric Authentication** (Fingerprint & Face Unlock via `androidx.biometric`).
  * **Automatic Re-Locking**: Detects when the app is backgrounded (`ON_STOP`) and re-locks immediately to prevent unauthorized viewing of sensitive OTPs and SMS logs.
* **Encrypted Storage**: Sensitive credentials (Telegram Bot Tokens, Passwords, PINs, Logins) are encrypted using Android `EncryptedSharedPreferences` backed by the hardware **Android Keystore** (`AES256_GCM`).
* **Relay Security**: Enforces HTTPS endpoints and strict validation for outbound API requests.

### 5. ⚡ Persistent Daemon Reliability
* **Persistent Foreground Service**: Runs `BridgeForegroundService` with low-priority ongoing notification to prevent Android OS from killing the process when idle.
* **WorkManager Recovery & Heartbeat**: Periodic `HeartbeatWorker` sends daily status reports (Battery %, SMS count, Service state) and ensures daemon self-healing.
* **Boot Auto-Start**: Automatically resumes background service monitoring after device reboot via `BootCompletedReceiver`.
* **Multi-SIM Filtering**: Filter by specific SIM phone numbers or track all active SIM subscriptions.

---

## 🛠️ Architecture & Tech Stack

* **Language & Runtime**: 100% Kotlin, targeting Android 14+ (API 35/37) with minSdk 26 (Android 8.0+).
* **UI & Architecture**: Jetpack Compose, Material 3, Single-Activity pattern, Navigation 3 Compose.
* **Database & Persistence**: Room Database (`SmsLogDao`) for offline SMS audit history & outbox logs.
* **Security**: `androidx.security:security-crypto` & `androidx.biometric:biometric`.
* **Networking & Mail**: OkHttp 4, Moshi (JSON), Jakarta Mail 2.0 (Direct SMTP & IMAP command processing).
* **Background Tasks**: WorkManager 2.10, Coroutines, StateFlow, Android Service framework.

---

## 🚀 Quick Setup Guide

### 1. Installation & Permissions
1. Install RoamBridge on your dedicated home Android phone (containing your home SIM card).
2. Launch the app and grant the required permissions:
   * **SMS Permissions** (`RECEIVE_SMS`, `READ_SMS`, `SEND_SMS`)
   * **Phone State** (`READ_PHONE_STATE` for multi-SIM identification)
   * **Notification Permission** (for foreground daemon status)
3. Disable **Battery Optimization** for RoamBridge from the prompt in Settings to ensure 24/7 background operation.

### 2. Pair With Telegram (30 Seconds)
1. In RoamBridge **Quick Setup**, view your generated **Pairing Code** (e.g. `RB-9X2K7L4P`).
2. Open Telegram on your primary phone/laptop and search for `@RoamBridgeRelayBot`.
3. Send a message containing your pairing code to the bot.
4. RoamBridge automatically pairs your chat and confirms connection!

### 3. Enable App Lock (Optional Security)
1. Go to **Settings** → **App Lock & Security**.
2. Toggle **Enable App Lock** and set your 4–6 digit PIN.
3. Enable **Biometric Unlock** for fast Fingerprint / Face ID entry.

---

## 🧪 Testing & Verification

RoamBridge includes unit test coverage for command parsing, subject PIN verification, and classification logic.

Run tests via Gradle:
```bash
./gradlew test
```

Build debug APK:
```bash
./gradlew assembleDebug
```

---

## 📄 License
Privately developed for secure remote SIM communications. All rights reserved.
