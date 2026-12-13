package com.roambridge.app

import com.roambridge.app.data.model.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsModeTest {

    @Test
    fun testNonDeveloperModeDefaultSettings() {
        val settings = AppSettings(
            isDeveloperMode = false,
            telegramEnabled = true,
            managedTelegramPaired = false,
            managedTelegramChatId = "",
            pairingCode = "RB-9988",
            smtpEnabled = false
        )

        // Telegram should not be configured until paired
        assertFalse(settings.isTelegramConfigured)
        assertEquals(AppSettings.DEFAULT_OFFICIAL_BOT_TOKEN, settings.effectiveTelegramBotToken)
        assertEquals("", settings.effectiveTelegramChatId)
    }

    @Test
    fun testNonDeveloperModePairedTelegram() {
        val settings = AppSettings(
            isDeveloperMode = false,
            telegramEnabled = true,
            managedTelegramPaired = true,
            managedTelegramChatId = "987654321",
            managedTelegramUsername = "johndoe",
            pairingCode = "RB-1234"
        )

        assertTrue(settings.isTelegramConfigured)
        assertEquals(AppSettings.DEFAULT_OFFICIAL_BOT_TOKEN, settings.effectiveTelegramBotToken)
        assertEquals("987654321", settings.effectiveTelegramChatId)
    }

    @Test
    fun testNonDeveloperModeZeroConfigEmail() {
        val settings = AppSettings(
            isDeveloperMode = false,
            smtpEnabled = true,
            managedEmailMode = AppSettings.EMAIL_MODE_RELAY,
            managedRecipientEmail = "user@example.com"
        )

        assertTrue(settings.isEmailConfigured)
        assertEquals("user@example.com", settings.effectiveDestinationEmail)
    }

    @Test
    fun testNonDeveloperModeQuickGmail() {
        val unconfigured = AppSettings(
            isDeveloperMode = false,
            smtpEnabled = true,
            managedEmailMode = AppSettings.EMAIL_MODE_GMAIL,
            quickGmailAddress = "user@gmail.com",
            quickGmailAppPassword = "" // missing password
        )
        assertFalse(unconfigured.isEmailConfigured)

        val configured = unconfigured.copy(quickGmailAppPassword = "abcd efgh ijkl mnop")
        assertTrue(configured.isEmailConfigured)
    }

    @Test
    fun testDeveloperModeCustomSettings() {
        val devSettings = AppSettings(
            isDeveloperMode = true,
            telegramEnabled = true,
            telegramBotToken = "custom_bot_token_123",
            telegramChatId = "custom_chat_id_456",
            smtpEnabled = true,
            smtpHost = "mail.mycustomdomain.com",
            smtpPort = 587,
            smtpUsername = "alerts@mycustomdomain.com",
            destinationEmail = "destination@domain.com"
        )

        assertTrue(devSettings.isTelegramConfigured)
        assertEquals("custom_bot_token_123", devSettings.effectiveTelegramBotToken)
        assertEquals("custom_chat_id_456", devSettings.effectiveTelegramChatId)

        assertTrue(devSettings.isEmailConfigured)
        assertEquals("destination@domain.com", devSettings.effectiveDestinationEmail)
    }

    @Test
    fun testModeSwitchingPreservesBothConfigs() {
        var settings = AppSettings(
            isDeveloperMode = false,
            managedTelegramPaired = true,
            managedTelegramChatId = "111",
            telegramBotToken = "custom_token_222",
            telegramChatId = "222",
            telegramEnabled = true
        )

        // In Quick Setup mode, resolves to managed chat ID
        assertEquals("111", settings.effectiveTelegramChatId)

        // Switch to Developer mode
        settings = settings.copy(isDeveloperMode = true)
        assertEquals("222", settings.effectiveTelegramChatId)
        assertEquals("custom_token_222", settings.effectiveTelegramBotToken)

        // Switch back to Quick Setup mode
        settings = settings.copy(isDeveloperMode = false)
        assertEquals("111", settings.effectiveTelegramChatId)
        assertEquals(AppSettings.DEFAULT_OFFICIAL_BOT_TOKEN, settings.effectiveTelegramBotToken)
    }
}
