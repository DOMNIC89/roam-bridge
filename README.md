# RoamBridge (SIMRelay) 📱🌉

> **High-reliability, open-source Android SMS & OTP Gateway for expatriates, remote workers, and cross-border users.**

RoamBridge turns any secondary or spare Android phone left in your home country into an intelligent, zero-cost, two-way SMS relay bridge.

---

## 🌟 Key Features

### 1. 📥 Inbound Smart Forwarding
* **Intelligent On-Device Topic Classifier:** Classifies SMS in real-time into:
  * 🚨 **Critical OTP / 2FA** (High-priority token extraction)
  * 💳 **Banking & Transactions** (Amount & debit/credit detection)
  * 🏛️ **Govt & Utilities** (Bill due alerts, tax notices)
  * 💬 **Personal & Direct** (Normal text messages)
  * 📢 **Spam Filter** (Suppresses promotional spam)
* **Instant Telegram Alerts:** Delivers formatted alerts to your personal Telegram Bot in `<2 seconds`.
* **Direct SMTP Emailing:** Dispatches structured HTML emails via your Gmail (App Password), Fastmail, or custom SMTP server.

### 2. 📤 Reverse SMS (Remote Outbox)
Send SMS from your home SIM card while sitting anywhere in the world!
* **Telegram Trigger:** Simply send `/sms <phone_number> <message>` to your Telegram Bot. The phone dispatches the SMS and replies with a delivery confirmation.
* **Email (IMAP) Trigger:** Send an email with subject `[SEND-SMS: <PIN>]` containing `TO: <number>` and `MSG: <content>`.

### 3. 🛡️ Unattended 24/7 Resilience
* **Persistent Foreground Daemon:** Resists Android OS background kills.
* **Auto-Start on Boot:** Restarts automatically if the home phone reboots.
* **Daily Heartbeat Monitor:** Sends battery %, charging status, and signal strength updates.
* **Zero-Knowledge Privacy:** All routing is peer-to-peer directly between your phone and your Telegram/SMTP accounts.

---

## 🚀 Setup Modes

RoamBridge features two setup experiences tailored to different users:

### Mode 1: Quick Setup (Recommended for Non-Developers)
* **1-Tap Telegram Pairing:**
  1. Open RoamBridge $\rightarrow$ Settings $\rightarrow$ **Quick Setup**.
  2. Tap **Connect with Telegram (1-Tap)**.
  3. Telegram opens directly to `@RoamBridgeRelayBot`. Tap **START**.
  4. The app detects the pairing code automatically and links your account. No bot creation, no API keys!
* **Zero-Config Email Forwarding:**
  1. Toggle Email Forwarding $\rightarrow$ select **Zero-Config Relay**.
  2. Enter your destination email address (e.g. `user@gmail.com`).
  3. All alerts will be delivered directly without needing SMTP host or password setup.
  *(Alternatively, choose **Quick Gmail** to send from your own Gmail address with 1-click App Password generation and auto-configured ports/SSL).*

---

### Mode 2: Developer & Self-Hosted Mode
For developers who want full control over their own infrastructure:
1. Switch to the **Developer Mode** tab in Settings.
2. **Custom Telegram Bot:** Enter your private Telegram Bot Token from `@BotFather` and your numerical Chat ID.
3. **Custom SMTP / IMAP:** Enter your custom SMTP Host, Port, SSL configuration, Username, and Password.
4. **IMAP Remote Ingestion:** Configure custom IMAP credentials for email-to-SIM reverse SMS.

---

### 💬 Reverse SMS Commands (Send from Home SIM)
To send an SMS from home while abroad:
* **Via Telegram:**
  ```text
  /sms +14155552671 ACTIVATE CARD 1234
  ```
* **Via Email (Developer IMAP):**
  ```text
  Subject: [SEND-SMS: <Your-PIN>]
  Body:
  TO: +14155552671
  MSG: ACTIVATE CARD 1234
  ```

---

## 🏗️ Project Architecture

```text
app/src/main/java/com/roambridge/app/
├── data/
│   ├── classifier/
│   │   ├── SmsClassifier.kt          # Regex & heuristic topic / OTP parser
│   │   └── SmsTopic.kt               # Topic taxonomy
│   ├── db/
│   │   ├── AppDatabase.kt            # Room database
│   │   ├── SmsLogDao.kt              # Log queries & metrics
│   │   └── SmsLogEntity.kt           # Room entity
│   ├── model/
│   │   └── AppSettings.kt            # Configuration data model
│   ├── network/
│   │   ├── TelegramService.kt        # Telegram Bot API client & command poller
│   │   ├── SmtpSender.kt             # Direct SMTP emailer (Jakarta Mail)
│   │   └── ImapReceiver.kt           # IMAP email reader for reverse SMS
│   └── repository/
│       ├── SettingsRepository.kt     # Encrypted shared preferences
│       └── SmsRepository.kt          # Relay coordinator
├── receiver/
│   ├── SmsBroadcastReceiver.kt       # Inbound SMS interceptor
│   └── BootCompletedReceiver.kt      # Boot receiver daemon starter
├── service/
│   ├── BridgeForegroundService.kt    # Foreground service & keep-alive
│   ├── SmsOutboxManager.kt           # SmsManager cellular dispatcher
│   └── HeartbeatWorker.kt            # Daily health & battery reporter
├── ui/
│   ├── components/                   # Bottom nav, Topic & Status badges
│   ├── screens/
│   │   ├── DashboardScreen.kt        # Live relay activity feed & stats
│   │   ├── SettingsScreen.kt         # Telegram, SMTP & PIN credentials
│   │   ├── RulesScreen.kt            # Topic routing preferences
│   │   └── OutboxScreen.kt           # Reverse SMS testing & history
│   └── MainActivity.kt               # Jetpack Compose UI entry point
└── util/
    └── PermissionHelper.kt           # Runtime SMS & battery permissions
```

---

## 🛠️ Building & Installing

### Prerequisites
* Android Studio Ladybug / Meerkat or newer
* JDK 17+
* Android SDK 35 (minSdk 26)

### Run & Build
1. Open the repository root in Android Studio.
2. Let Gradle sync dependencies.
3. Build & run on your Android device:
   ```bash
   ./gradlew assembleDebug
   ```
4. Grant SMS, Notification, and Battery Optimization permissions on first launch.
