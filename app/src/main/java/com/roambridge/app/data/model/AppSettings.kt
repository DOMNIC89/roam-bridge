package com.roambridge.app.data.model

data class AppSettings(
    // ── Mode Switch: false = Non-Developer / Quick Setup, true = Developer / Custom ──
    val isDeveloperMode: Boolean = false,

    // ── Non-Developer (Managed / Automated) Mode ────────────────────────────
    val managedTelegramPaired: Boolean = false,
    val managedTelegramChatId: String = "",
    val managedTelegramUsername: String = "",
    val pairingCode: String = "",
    val officialBotUsername: String = "RoamBridgeRelayBot",
    val officialBotToken: String = DEFAULT_OFFICIAL_BOT_TOKEN,

    val managedEmailMode: String = EMAIL_MODE_RELAY, // "MANAGED_RELAY" or "QUICK_GMAIL"
    val managedRecipientEmail: String = "",
    val quickGmailAddress: String = "",
    val quickGmailAppPassword: String = "",
    val managedRelayEndpoint: String = "https://relay.roambridge.app/api/send",

    // ── Developer (Advanced / Custom) Mode ──────────────────────────────────
    // Telegram Configuration
    val telegramEnabled: Boolean = false,
    val telegramBotToken: String = "",
    val telegramChatId: String = "",

    // Direct SMTP Configuration
    val smtpEnabled: Boolean = false,
    val smtpHost: String = "smtp.gmail.com",
    val smtpPort: Int = 465,
    val smtpUseSsl: Boolean = true,
    val smtpUsername: String = "",
    val smtpPassword: String = "", // App Password
    val destinationEmail: String = "",

    // Reverse SMS & IMAP Configuration
    val reverseSmsEnabled: Boolean = false,
    val reverseSmsPin: String = "",
    val authorizedEmailSenders: String = "", // Comma-separated allowlist of sender emails
    val maxOutboundSmsPerHour: Int = 10,
    val imapHost: String = "imap.gmail.com",
    val imapPort: Int = 993,
    val imapUseSsl: Boolean = true,
    val imapUsername: String = "",
    val imapPassword: String = "",

    // Forwarding Rules by Topic
    val otpForwardTelegram: Boolean = true,
    val otpForwardEmail: Boolean = true,
    val bankingForwardTelegram: Boolean = true,
    val bankingForwardEmail: Boolean = true,
    val utilityForwardTelegram: Boolean = false,
    val utilityForwardEmail: Boolean = true,
    val personalForwardTelegram: Boolean = true,
    val personalForwardEmail: Boolean = false,
    val spamFilterDrop: Boolean = true,

    // SIM / Number Filter (empty = track all SIMs, non-empty = only listed numbers)
    val trackedPhoneNumbers: Set<String> = emptySet(),

    // App Security & Protection
    val appLockEnabled: Boolean = false,
    val appLockPin: String = "",
    val biometricEnabled: Boolean = true,

    // Keep-Alive & Daemon
    val bridgeServiceEnabled: Boolean = true,
    val heartbeatDailyEnabled: Boolean = true
) {
    companion object {
        const val DEFAULT_OFFICIAL_BOT_TOKEN = "7911223344:AAExampleRoamBridgeOfficialBotToken"
        const val EMAIL_MODE_RELAY = "MANAGED_RELAY"
        const val EMAIL_MODE_GMAIL = "QUICK_GMAIL"
    }

    // Helpers to resolve active configurations depending on selected mode
    val effectiveTelegramBotToken: String
        get() = if (isDeveloperMode) {
            telegramBotToken
        } else {
            if (officialBotToken.isNotBlank()) officialBotToken else DEFAULT_OFFICIAL_BOT_TOKEN
        }

    val effectiveTelegramChatId: String
        get() = if (isDeveloperMode) telegramChatId else managedTelegramChatId

    val isTelegramConfigured: Boolean
        get() = if (isDeveloperMode) {
            telegramEnabled && telegramBotToken.isNotBlank() && telegramChatId.isNotBlank()
        } else {
            telegramEnabled && managedTelegramChatId.isNotBlank()
        }

    val effectiveDestinationEmail: String
        get() = if (isDeveloperMode) {
            destinationEmail
        } else {
            managedRecipientEmail
        }

    val isEmailConfigured: Boolean
        get() = if (isDeveloperMode) {
            smtpEnabled && destinationEmail.isNotBlank() && smtpUsername.isNotBlank()
        } else {
            if (!smtpEnabled) {
                false
            } else if (managedEmailMode == EMAIL_MODE_GMAIL) {
                quickGmailAddress.isNotBlank() && quickGmailAppPassword.isNotBlank()
            } else {
                managedRecipientEmail.isNotBlank()
            }
        }
}
