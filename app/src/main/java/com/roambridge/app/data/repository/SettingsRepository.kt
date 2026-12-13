package com.roambridge.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.roambridge.app.data.model.AppSettings
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "roambridge_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        // Fallback for emulator or devices with KeyStore issues
        context.getSharedPreferences("roambridge_fallback_prefs", Context.MODE_PRIVATE)
    }

    private val _settingsFlow = MutableStateFlow(loadSettings())
    val settingsFlow: StateFlow<AppSettings> = _settingsFlow.asStateFlow()

    fun getSettings(): AppSettings {
        return loadSettings()
    }

    private fun loadSettings(): AppSettings {
        var pairingCode = prefs.getString(KEY_PAIRING_CODE, "") ?: ""
        if (pairingCode.isBlank()) {
            pairingCode = generatePairingCode()
            prefs.edit().putString(KEY_PAIRING_CODE, pairingCode).apply()
        }

        return AppSettings(
            isDeveloperMode = prefs.getBoolean(KEY_IS_DEV_MODE, false),

            managedTelegramPaired = prefs.getBoolean(KEY_MANAGED_TG_PAIRED, false),
            managedTelegramChatId = prefs.getString(KEY_MANAGED_TG_CHAT_ID, "") ?: "",
            managedTelegramUsername = prefs.getString(KEY_MANAGED_TG_USERNAME, "") ?: "",
            pairingCode = pairingCode,
            officialBotUsername = prefs.getString(KEY_OFFICIAL_BOT_USERNAME, "RoamBridgeRelayBot") ?: "RoamBridgeRelayBot",
            officialBotToken = prefs.getString(KEY_OFFICIAL_BOT_TOKEN, AppSettings.DEFAULT_OFFICIAL_BOT_TOKEN) ?: AppSettings.DEFAULT_OFFICIAL_BOT_TOKEN,

            managedEmailMode = prefs.getString(KEY_MANAGED_EMAIL_MODE, AppSettings.EMAIL_MODE_RELAY) ?: AppSettings.EMAIL_MODE_RELAY,
            managedRecipientEmail = prefs.getString(KEY_MANAGED_RECIPIENT_EMAIL, "") ?: "",
            quickGmailAddress = prefs.getString(KEY_QUICK_GMAIL_ADDR, "") ?: "",
            quickGmailAppPassword = prefs.getString(KEY_QUICK_GMAIL_PASS, "") ?: "",
            managedRelayEndpoint = prefs.getString(KEY_MANAGED_RELAY_ENDPOINT, "https://relay.roambridge.app/api/send") ?: "https://relay.roambridge.app/api/send",

            telegramEnabled = prefs.getBoolean(KEY_TG_ENABLED, false),
            telegramBotToken = prefs.getString(KEY_TG_BOT_TOKEN, "") ?: "",
            telegramChatId = prefs.getString(KEY_TG_CHAT_ID, "") ?: "",

            smtpEnabled = prefs.getBoolean(KEY_SMTP_ENABLED, false),
            smtpHost = prefs.getString(KEY_SMTP_HOST, "smtp.gmail.com") ?: "smtp.gmail.com",
            smtpPort = prefs.getInt(KEY_SMTP_PORT, 465),
            smtpUseSsl = prefs.getBoolean(KEY_SMTP_SSL, true),
            smtpUsername = prefs.getString(KEY_SMTP_USER, "") ?: "",
            smtpPassword = prefs.getString(KEY_SMTP_PASS, "") ?: "",
            destinationEmail = prefs.getString(KEY_DEST_EMAIL, "") ?: "",

            reverseSmsEnabled = prefs.getBoolean(KEY_REVERSE_SMS_ENABLED, false),
            reverseSmsPin = prefs.getString(KEY_REVERSE_SMS_PIN, "") ?: "",
            authorizedEmailSenders = prefs.getString(KEY_AUTHORIZED_EMAIL_SENDERS, "") ?: "",
            maxOutboundSmsPerHour = prefs.getInt(KEY_MAX_OUTBOUND_PER_HOUR, 10),
            imapHost = prefs.getString(KEY_IMAP_HOST, "imap.gmail.com") ?: "imap.gmail.com",
            imapPort = prefs.getInt(KEY_IMAP_PORT, 993),
            imapUseSsl = prefs.getBoolean(KEY_IMAP_SSL, true),
            imapUsername = prefs.getString(KEY_IMAP_USER, "") ?: "",
            imapPassword = prefs.getString(KEY_IMAP_PASS, "") ?: "",

            otpForwardTelegram = prefs.getBoolean(KEY_RULE_OTP_TG, true),
            otpForwardEmail = prefs.getBoolean(KEY_RULE_OTP_EMAIL, true),
            bankingForwardTelegram = prefs.getBoolean(KEY_RULE_BANK_TG, true),
            bankingForwardEmail = prefs.getBoolean(KEY_RULE_BANK_EMAIL, true),
            utilityForwardTelegram = prefs.getBoolean(KEY_RULE_UTIL_TG, false),
            utilityForwardEmail = prefs.getBoolean(KEY_RULE_UTIL_EMAIL, true),
            personalForwardTelegram = prefs.getBoolean(KEY_RULE_PERS_TG, true),
            personalForwardEmail = prefs.getBoolean(KEY_RULE_PERS_EMAIL, false),
            spamFilterDrop = prefs.getBoolean(KEY_RULE_SPAM_DROP, true),

            trackedPhoneNumbers = prefs.getStringSet(KEY_TRACKED_NUMBERS, emptySet())?.toSet() ?: emptySet(),

            appLockEnabled = prefs.getBoolean(KEY_APP_LOCK_ENABLED, false),
            appLockPin = prefs.getString(KEY_APP_LOCK_PIN, "") ?: "",
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, true),

            bridgeServiceEnabled = prefs.getBoolean(KEY_SERVICE_ENABLED, true),
            heartbeatDailyEnabled = prefs.getBoolean(KEY_HEARTBEAT_ENABLED, true)
        )
    }

    fun updateSettings(newSettings: AppSettings) {
        prefs.edit().apply {
            putBoolean(KEY_IS_DEV_MODE, newSettings.isDeveloperMode)

            putBoolean(KEY_MANAGED_TG_PAIRED, newSettings.managedTelegramPaired)
            putString(KEY_MANAGED_TG_CHAT_ID, newSettings.managedTelegramChatId)
            putString(KEY_MANAGED_TG_USERNAME, newSettings.managedTelegramUsername)
            putString(KEY_PAIRING_CODE, newSettings.pairingCode)
            putString(KEY_OFFICIAL_BOT_USERNAME, newSettings.officialBotUsername)
            putString(KEY_OFFICIAL_BOT_TOKEN, newSettings.officialBotToken)

            putString(KEY_MANAGED_EMAIL_MODE, newSettings.managedEmailMode)
            putString(KEY_MANAGED_RECIPIENT_EMAIL, newSettings.managedRecipientEmail)
            putString(KEY_QUICK_GMAIL_ADDR, newSettings.quickGmailAddress)
            putString(KEY_QUICK_GMAIL_PASS, newSettings.quickGmailAppPassword)
            putString(KEY_MANAGED_RELAY_ENDPOINT, newSettings.managedRelayEndpoint)

            putBoolean(KEY_TG_ENABLED, newSettings.telegramEnabled)
            putString(KEY_TG_BOT_TOKEN, newSettings.telegramBotToken)
            putString(KEY_TG_CHAT_ID, newSettings.telegramChatId)

            putBoolean(KEY_SMTP_ENABLED, newSettings.smtpEnabled)
            putString(KEY_SMTP_HOST, newSettings.smtpHost)
            putInt(KEY_SMTP_PORT, newSettings.smtpPort)
            putBoolean(KEY_SMTP_SSL, newSettings.smtpUseSsl)
            putString(KEY_SMTP_USER, newSettings.smtpUsername)
            putString(KEY_SMTP_PASS, newSettings.smtpPassword)
            putString(KEY_DEST_EMAIL, newSettings.destinationEmail)

            putBoolean(KEY_REVERSE_SMS_ENABLED, newSettings.reverseSmsEnabled)
            putString(KEY_REVERSE_SMS_PIN, newSettings.reverseSmsPin)
            putString(KEY_AUTHORIZED_EMAIL_SENDERS, newSettings.authorizedEmailSenders)
            putInt(KEY_MAX_OUTBOUND_PER_HOUR, newSettings.maxOutboundSmsPerHour)
            putString(KEY_IMAP_HOST, newSettings.imapHost)
            putInt(KEY_IMAP_PORT, newSettings.imapPort)
            putBoolean(KEY_IMAP_SSL, newSettings.imapUseSsl)
            putString(KEY_IMAP_USER, newSettings.imapUsername)
            putString(KEY_IMAP_PASS, newSettings.imapPassword)

            putBoolean(KEY_RULE_OTP_TG, newSettings.otpForwardTelegram)
            putBoolean(KEY_RULE_OTP_EMAIL, newSettings.otpForwardEmail)
            putBoolean(KEY_RULE_BANK_TG, newSettings.bankingForwardTelegram)
            putBoolean(KEY_RULE_BANK_EMAIL, newSettings.bankingForwardEmail)
            putBoolean(KEY_RULE_UTIL_TG, newSettings.utilityForwardTelegram)
            putBoolean(KEY_RULE_UTIL_EMAIL, newSettings.utilityForwardEmail)
            putBoolean(KEY_RULE_PERS_TG, newSettings.personalForwardTelegram)
            putBoolean(KEY_RULE_PERS_EMAIL, newSettings.personalForwardEmail)
            putBoolean(KEY_RULE_SPAM_DROP, newSettings.spamFilterDrop)

            putStringSet(KEY_TRACKED_NUMBERS, newSettings.trackedPhoneNumbers)

            putBoolean(KEY_APP_LOCK_ENABLED, newSettings.appLockEnabled)
            putString(KEY_APP_LOCK_PIN, newSettings.appLockPin)
            putBoolean(KEY_BIOMETRIC_ENABLED, newSettings.biometricEnabled)

            putBoolean(KEY_SERVICE_ENABLED, newSettings.bridgeServiceEnabled)
            putBoolean(KEY_HEARTBEAT_ENABLED, newSettings.heartbeatDailyEnabled)
            apply()
        }
        _settingsFlow.value = newSettings
    }

    fun setTelegramPaired(chatId: String, username: String?) {
        val current = getSettings()
        val updated = current.copy(
            managedTelegramPaired = true,
            managedTelegramChatId = chatId,
            managedTelegramUsername = username ?: "",
            telegramEnabled = true
        )
        updateSettings(updated)
    }

    fun disconnectTelegram() {
        val current = getSettings()
        val updated = current.copy(
            managedTelegramPaired = false,
            managedTelegramChatId = "",
            managedTelegramUsername = ""
        )
        updateSettings(updated)
    }

    fun regeneratePairingCode(): String {
        val newCode = generatePairingCode()
        val current = getSettings()
        val updated = current.copy(pairingCode = newCode)
        updateSettings(updated)
        return newCode
    }

    private fun generatePairingCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        val token = buildString(8) {
            repeat(8) { append(chars[random.nextInt(chars.length)]) }
        }
        return "RB-$token"
    }

    companion object {
        private const val KEY_IS_DEV_MODE = "is_dev_mode"

        private const val KEY_MANAGED_TG_PAIRED = "managed_tg_paired"
        private const val KEY_MANAGED_TG_CHAT_ID = "managed_tg_chat_id"
        private const val KEY_MANAGED_TG_USERNAME = "managed_tg_username"
        private const val KEY_PAIRING_CODE = "pairing_code"
        private const val KEY_OFFICIAL_BOT_USERNAME = "official_bot_username"
        private const val KEY_OFFICIAL_BOT_TOKEN = "official_bot_token"

        private const val KEY_MANAGED_EMAIL_MODE = "managed_email_mode"
        private const val KEY_MANAGED_RECIPIENT_EMAIL = "managed_recipient_email"
        private const val KEY_QUICK_GMAIL_ADDR = "quick_gmail_addr"
        private const val KEY_QUICK_GMAIL_PASS = "quick_gmail_pass"
        private const val KEY_MANAGED_RELAY_ENDPOINT = "managed_relay_endpoint"

        private const val KEY_TG_ENABLED = "tg_enabled"
        private const val KEY_TG_BOT_TOKEN = "tg_bot_token"
        private const val KEY_TG_CHAT_ID = "tg_chat_id"

        private const val KEY_SMTP_ENABLED = "smtp_enabled"
        private const val KEY_SMTP_HOST = "smtp_host"
        private const val KEY_SMTP_PORT = "smtp_port"
        private const val KEY_SMTP_SSL = "smtp_ssl"
        private const val KEY_SMTP_USER = "smtp_user"
        private const val KEY_SMTP_PASS = "smtp_pass"
        private const val KEY_DEST_EMAIL = "dest_email"

        private const val KEY_REVERSE_SMS_ENABLED = "reverse_sms_enabled"
        private const val KEY_REVERSE_SMS_PIN = "reverse_sms_pin"
        private const val KEY_AUTHORIZED_EMAIL_SENDERS = "authorized_email_senders"
        private const val KEY_MAX_OUTBOUND_PER_HOUR = "max_outbound_per_hour"
        private const val KEY_IMAP_HOST = "imap_host"
        private const val KEY_IMAP_PORT = "imap_port"
        private const val KEY_IMAP_SSL = "imap_ssl"
        private const val KEY_IMAP_USER = "imap_user"
        private const val KEY_IMAP_PASS = "imap_pass"

        private const val KEY_RULE_OTP_TG = "rule_otp_tg"
        private const val KEY_RULE_OTP_EMAIL = "rule_otp_email"
        private const val KEY_RULE_BANK_TG = "rule_bank_tg"
        private const val KEY_RULE_BANK_EMAIL = "rule_bank_email"
        private const val KEY_RULE_UTIL_TG = "rule_util_tg"
        private const val KEY_RULE_UTIL_EMAIL = "rule_util_email"
        private const val KEY_RULE_PERS_TG = "rule_pers_tg"
        private const val KEY_RULE_PERS_EMAIL = "rule_pers_email"
        private const val KEY_RULE_SPAM_DROP = "rule_spam_drop"

        private const val KEY_SERVICE_ENABLED = "service_enabled"
        private const val KEY_HEARTBEAT_ENABLED = "heartbeat_enabled"
        private const val KEY_TRACKED_NUMBERS = "tracked_phone_numbers"

        private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        private const val KEY_APP_LOCK_PIN = "app_lock_pin"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
    }
}
