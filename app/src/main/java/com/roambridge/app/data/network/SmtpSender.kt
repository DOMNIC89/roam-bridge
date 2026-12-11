package com.roambridge.app.data.network

import android.util.Log
import com.roambridge.app.data.classifier.ClassificationResult
import com.roambridge.app.data.classifier.SmsTopic
import com.roambridge.app.data.model.AppSettings
import jakarta.mail.Authenticator
import jakarta.mail.Message
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties

class SmtpSender {

    private val httpClient = okhttp3.OkHttpClient.Builder()
        .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(25, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaTypeOrNull()

    suspend fun forwardSms(
        settings: AppSettings,
        sender: String,
        body: String,
        classification: ClassificationResult,
        timestamp: Long
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val destination = settings.effectiveDestinationEmail
            if (destination.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Destination email address is missing"))
            }

            val timeStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
            val subject = formatSubject(sender, classification)
            val htmlContent = formatHtmlBody(sender, body, classification, timeStr)

            // If in non-developer mode and using Zero-Config Cloud Relay
            if (!settings.isDeveloperMode && settings.managedEmailMode == AppSettings.EMAIL_MODE_RELAY) {
                return@withContext sendViaManagedRelay(settings.managedRelayEndpoint, destination, subject, htmlContent, sender, classification.topic.name)
            }

            // Otherwise, dispatch via SMTP (either Quick Gmail or Developer Custom SMTP)
            val host = if (!settings.isDeveloperMode) "smtp.gmail.com" else settings.smtpHost
            val port = if (!settings.isDeveloperMode) 465 else settings.smtpPort
            val useSsl = if (!settings.isDeveloperMode) true else settings.smtpUseSsl
            val username = if (!settings.isDeveloperMode) settings.quickGmailAddress else settings.smtpUsername
            val password = if (!settings.isDeveloperMode) settings.quickGmailAppPassword else settings.smtpPassword

            if (username.isBlank() || password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Email username/password is missing"))
            }

            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.host", host)
                put("mail.smtp.port", port.toString())
                if (useSsl) {
                    put("mail.smtp.socketFactory.port", port.toString())
                    put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory")
                    put("mail.smtp.ssl.enable", "true")
                } else {
                    put("mail.smtp.starttls.enable", "true")
                }
                put("mail.smtp.connectiontimeout", "10000")
                put("mail.smtp.timeout", "10000")
            }

            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(username, password)
                }
            })

            val mimeMessage = MimeMessage(session).apply {
                setFrom(InternetAddress(username, "RoamBridge Home SIM"))
                setRecipient(Message.RecipientType.TO, InternetAddress(destination))
                setSubject(subject, "UTF-8")
                setContent(htmlContent, "text/html; charset=utf-8")
                sentDate = Date(timestamp)
            }

            Transport.send(mimeMessage)
            Log.d(TAG, "Email forwarded successfully to $destination")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send email", e)
            Result.failure(e)
        }
    }

    suspend fun testConnection(settings: AppSettings): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val destination = settings.effectiveDestinationEmail
            if (destination.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Destination email address is missing"))
            }

            if (!settings.isDeveloperMode && settings.managedEmailMode == AppSettings.EMAIL_MODE_RELAY) {
                return@withContext sendViaManagedRelay(
                    endpoint = settings.managedRelayEndpoint,
                    to = destination,
                    subject = "RoamBridge Email Test Successful",
                    htmlContent = "<p>Your RoamBridge Zero-Config email relay is functioning perfectly!</p>",
                    sender = "RoamBridge System",
                    topic = "TEST"
                )
            }

            val host = if (!settings.isDeveloperMode) "smtp.gmail.com" else settings.smtpHost
            val port = if (!settings.isDeveloperMode) 465 else settings.smtpPort
            val useSsl = if (!settings.isDeveloperMode) true else settings.smtpUseSsl
            val username = if (!settings.isDeveloperMode) settings.quickGmailAddress else settings.smtpUsername
            val password = if (!settings.isDeveloperMode) settings.quickGmailAppPassword else settings.smtpPassword

            if (username.isBlank() || password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Email username/password is missing"))
            }

            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.host", host)
                put("mail.smtp.port", port.toString())
                if (useSsl) {
                    put("mail.smtp.socketFactory.port", port.toString())
                    put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory")
                    put("mail.smtp.ssl.enable", "true")
                } else {
                    put("mail.smtp.starttls.enable", "true")
                }
                put("mail.smtp.connectiontimeout", "8000")
                put("mail.smtp.timeout", "8000")
            }

            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(username, password)
                }
            })

            val mimeMessage = MimeMessage(session).apply {
                setFrom(InternetAddress(username, "RoamBridge"))
                setRecipient(Message.RecipientType.TO, InternetAddress(destination))
                setSubject("RoamBridge SMTP Test Successful", "UTF-8")
                setText("Your email configuration is working correctly! SMS alerts will now be forwarded here.", "UTF-8")
                sentDate = Date()
            }

            Transport.send(mimeMessage)
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun sendViaManagedRelay(
        endpoint: String,
        to: String,
        subject: String,
        htmlContent: String,
        sender: String,
        topic: String
    ): Result<Boolean> {
        return try {
            if (!endpoint.startsWith("https://", ignoreCase = true)) {
                return Result.failure(SecurityException("Managed relay endpoint must use HTTPS"))
            }
            val json = org.json.JSONObject().apply {
                put("to", to)
                put("subject", subject)
                put("html", htmlContent)
                put("sender", sender)
                put("topic", topic)
            }

            val request = Request.Builder()
                .url(endpoint)
                .post(json.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(Exception("Relay response ${response.code}: ${response.message}"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Managed relay dispatch error: ${e.message}")
            Result.failure(e)
        }
    }

    private fun formatSubject(sender: String, classification: ClassificationResult): String {
        return when (classification.topic) {
            SmsTopic.CRITICAL_OTP -> {
                val otpPart = if (classification.extractedOtp != null) "[OTP: ${classification.extractedOtp}]" else "[OTP Alert]"
                "$otpPart From $sender"
            }
            SmsTopic.BANKING_FINANCE -> {
                val amtPart = if (classification.extractedAmount != null) " (${classification.extractedAmount})" else ""
                "[Banking Alert$amtPart] From $sender"
            }
            SmsTopic.GOV_UTILITY -> "[Utility/Gov Alert] From $sender"
            SmsTopic.SPAM_PROMO -> "[Promo] From $sender"
            SmsTopic.PERSONAL -> "[SMS] From $sender"
        }
    }

    private fun formatHtmlBody(
        sender: String,
        body: String,
        classification: ClassificationResult,
        timeStr: String
    ): String {
        val topicBadgeColor = when (classification.topic) {
            SmsTopic.CRITICAL_OTP -> "#D32F2F"
            SmsTopic.BANKING_FINANCE -> "#1976D2"
            SmsTopic.GOV_UTILITY -> "#388E3C"
            SmsTopic.SPAM_PROMO -> "#757575"
            SmsTopic.PERSONAL -> "#7B1FA2"
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <style>
                    body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; line-height: 1.6; color: #333; margin: 0; padding: 20px; background-color: #f4f6f8; }
                    .card { max-width: 580px; margin: 0 auto; background: #ffffff; border-radius: 12px; padding: 24px; box-shadow: 0 4px 12px rgba(0,0,0,0.08); }
                    .badge { display: inline-block; padding: 6px 12px; border-radius: 20px; color: #fff; font-size: 13px; font-weight: bold; background-color: $topicBadgeColor; }
                    .otp-box { margin: 16px 0; padding: 16px; background-color: #ffebee; border-left: 4px solid #d32f2f; border-radius: 4px; }
                    .otp-code { font-size: 28px; font-weight: bold; letter-spacing: 4px; color: #d32f2f; font-family: monospace; }
                    .meta-table { width: 100%; border-collapse: collapse; margin: 16px 0; font-size: 14px; }
                    .meta-table td { padding: 6px 0; border-bottom: 1px solid #eee; }
                    .meta-table td.label { color: #666; width: 30%; }
                    .message-box { background: #f8f9fa; border-radius: 8px; padding: 16px; font-family: monospace; white-space: pre-wrap; font-size: 14px; word-break: break-word; }
                    .footer { text-align: center; margin-top: 20px; font-size: 12px; color: #999; }
                </style>
            </head>
            <body>
                <div class="card">
                    <span class="badge">${classification.topic.badgeEmoji} ${classification.topic.displayName}</span>
                    
                    ${
            if (classification.extractedOtp != null) {
                """
                        <div class="otp-box">
                            <div style="font-size: 12px; color: #c62828; font-weight: bold; text-transform: uppercase;">One-Time Password</div>
                            <div class="otp-code">${escapeHtml(classification.extractedOtp)}</div>
                        </div>
                        """
            } else ""
        }
                    
                    <table class="meta-table">
                        <tr>
                            <td class="label">From Sender:</td>
                            <td><b>${escapeHtml(sender)}</b></td>
                        </tr>
                        ${if (classification.extractedAmount != null) "<tr><td class=\"label\">Amount:</td><td><b>${escapeHtml(classification.extractedAmount)}</b></td></tr>" else ""}
                        <tr>
                            <td class="label">Received At:</td>
                            <td>${escapeHtml(timeStr)}</td>
                        </tr>
                    </table>

                    <div style="font-size: 13px; font-weight: bold; color: #555; margin-bottom: 6px;">Original Message:</div>
                    <div class="message-box">${escapeHtml(body)}</div>

                    <div class="footer">
                        Relayed securely by <b>RoamBridge</b> from your Home SIM device.
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(text: String): String {
        return text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
    }

    companion object {
        private const val TAG = "SmtpSender"
    }
}
