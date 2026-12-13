package com.roambridge.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import com.roambridge.app.security.SecurityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roambridge.app.data.model.AppSettings
import com.roambridge.app.data.network.SmtpSender
import com.roambridge.app.data.network.TelegramService
import com.roambridge.app.data.repository.SettingsRepository
import com.roambridge.app.util.PermissionHelper
import com.roambridge.app.util.SimHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsRepo: SettingsRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsRepo.settingsFlow.collectAsState()

    var currentSettings by remember(settings) { mutableStateOf(settings) }
    var isTestingTelegram by remember { mutableStateOf(false) }
    var isTestingSmtp by remember { mutableStateOf(false) }
    var isCheckingPairing by remember { mutableStateOf(false) }

    fun save(updated: AppSettings) {
        currentSettings = updated
        settingsRepo.updateSettings(updated)
    }

    // Auto-poll for Telegram pairing code if user is waiting for pairing in Non-Developer mode
    LaunchedEffect(isCheckingPairing, currentSettings.managedTelegramPaired) {
        if (isCheckingPairing && !currentSettings.managedTelegramPaired) {
            val telegramService = TelegramService()
            val token = currentSettings.effectiveTelegramBotToken
            val code = currentSettings.pairingCode

            while (isActive && isCheckingPairing && !currentSettings.managedTelegramPaired) {
                val pairResult = telegramService.checkForPairingCode(token, code)
                if (pairResult != null) {
                    val (chatId, username) = pairResult
                    settingsRepo.setTelegramPaired(chatId, username)
                    isCheckingPairing = false
                    Toast.makeText(context, "🎉 Successfully paired with Telegram!", Toast.LENGTH_LONG).show()
                    break
                }
                delay(3000L.milliseconds)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Relay Setup", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Mode Switch (General Quick Setup vs Developer Mode) ────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (currentSettings.isDeveloperMode) Icons.Default.Build else Icons.Default.Star,
                            contentDescription = null,
                            tint = if (currentSettings.isDeveloperMode) Color(0xFF5E35B1) else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Developer Mode",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (currentSettings.isDeveloperMode)
                                    "Custom Bot Token, SMTP & IMAP servers"
                                else
                                    "Off · Using Quick Setup (General)",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = currentSettings.isDeveloperMode,
                        onCheckedChange = { save(currentSettings.copy(isDeveloperMode = it)) }
                    )
                }
            }

            // ═══════════════════════════════════════════════════════════════════
            // MODE A: NON-DEVELOPER (QUICK / MANAGED SETUP)
            // ═══════════════════════════════════════════════════════════════════
            if (!currentSettings.isDeveloperMode) {
                // Info banner for Quick Setup
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "⚡ Zero-Friction Setup",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20),
                            fontSize = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Everything is pre-configured. Pair with the official Telegram bot in 1 click or enter your email for automatic relay.",
                            fontSize = 12.sp,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                // ── 1. Telegram Card (Automated Pairing) ────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color(0xFF29B6F6))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Telegram Relay", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        "Instant OTPs & alerts in < 2s",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = currentSettings.telegramEnabled,
                                onCheckedChange = { save(currentSettings.copy(telegramEnabled = it)) }
                            )
                        }

                        if (currentSettings.telegramEnabled) {
                            Spacer(modifier = Modifier.height(14.dp))

                            if (currentSettings.managedTelegramPaired && currentSettings.managedTelegramChatId.isNotBlank()) {
                                // Already paired state
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFE8F5E9), shape = RoundedCornerShape(8.dp))
                                        .padding(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF2E7D32))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                "Linked to Telegram",
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1B5E20),
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                "Chat ID: ${currentSettings.managedTelegramChatId}" +
                                                        if (currentSettings.managedTelegramUsername.isNotBlank()) " (@${currentSettings.managedTelegramUsername})" else "",
                                                fontSize = 12.sp,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                isTestingTelegram = true
                                                val result = TelegramService().testConnection(
                                                    currentSettings.effectiveTelegramBotToken,
                                                    currentSettings.effectiveTelegramChatId
                                                )
                                                isTestingTelegram = false
                                                if (result.isSuccess) {
                                                    Toast.makeText(context, "Test alert sent to Telegram!", Toast.LENGTH_SHORT).show()
                                                } else {
                                                    Toast.makeText(context, "Failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        },
                                        enabled = !isTestingTelegram,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isTestingTelegram) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                        } else {
                                            Text("Send Test Alert", fontSize = 13.sp)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            settingsRepo.disconnectTelegram()
                                            Toast.makeText(context, "Disconnected from Telegram", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Disconnect", color = Color(0xFFD32F2F), fontSize = 13.sp)
                                    }
                                }
                            } else {
                                // Not paired state: 1-Click Connect
                                Text(
                                    "Link your Telegram account in one tap. No bot creation needed!",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFE1F5FE), shape = RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Pairing Code", fontSize = 11.sp, color = Color(0xFF0277BD))
                                        Text(
                                            currentSettings.pairingCode,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 18.sp,
                                            color = Color(0xFF01579B)
                                        )
                                    }
                                    IconButton(onClick = { settingsRepo.regeneratePairingCode() }) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Regenerate code", tint = Color(0xFF0277BD))
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        val cleanCode = currentSettings.pairingCode.replace("-", "")
                                        val botUrl = "https://t.me/${currentSettings.officialBotUsername}?start=$cleanCode"
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(botUrl)).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        try {
                                            context.startActivity(intent)
                                            isCheckingPairing = true
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Please install Telegram or open $botUrl", Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0088CC)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Connect with Telegram (1-Tap)", color = Color.White, fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            isCheckingPairing = true
                                            val pairResult = TelegramService().checkForPairingCode(
                                                currentSettings.effectiveTelegramBotToken,
                                                currentSettings.pairingCode
                                            )
                                            isCheckingPairing = false
                                            if (pairResult != null) {
                                                settingsRepo.setTelegramPaired(pairResult.first, pairResult.second)
                                                Toast.makeText(context, "🎉 Paired successfully!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "No START signal received yet. Tap Connect and press START in Telegram.", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    if (isCheckingPairing) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Listening for Telegram START...", fontSize = 12.sp)
                                    } else {
                                        Text("Check Pairing Status", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // ── 2. Email Forwarding Card ────────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFFEA4335))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Email Forwarding", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        "Forward SMS to your personal inbox",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = currentSettings.smtpEnabled,
                                onCheckedChange = { save(currentSettings.copy(smtpEnabled = it)) }
                            )
                        }

                        if (currentSettings.smtpEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))

                            // Provider selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = currentSettings.managedEmailMode == AppSettings.EMAIL_MODE_RELAY,
                                    onClick = { save(currentSettings.copy(managedEmailMode = AppSettings.EMAIL_MODE_RELAY)) },
                                    label = { Text("Zero-Config Relay", fontSize = 12.sp) },
                                    leadingIcon = if (currentSettings.managedEmailMode == AppSettings.EMAIL_MODE_RELAY) {{
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }} else null,
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = currentSettings.managedEmailMode == AppSettings.EMAIL_MODE_GMAIL,
                                    onClick = { save(currentSettings.copy(managedEmailMode = AppSettings.EMAIL_MODE_GMAIL)) },
                                    label = { Text("Quick Gmail", fontSize = 12.sp) },
                                    leadingIcon = if (currentSettings.managedEmailMode == AppSettings.EMAIL_MODE_GMAIL) {{
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    }} else null,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (currentSettings.managedEmailMode == AppSettings.EMAIL_MODE_RELAY) {
                                Text(
                                    "Enter your destination email address. No password or mail server setup required.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = currentSettings.managedRecipientEmail,
                                    onValueChange = { save(currentSettings.copy(managedRecipientEmail = it)) },
                                    label = { Text("Your Email Address") },
                                    placeholder = { Text("e.g. user@gmail.com") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                                )
                            } else {
                                Text(
                                    "Send directly using your own Gmail account with auto-configured ports & SSL.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = currentSettings.quickGmailAddress,
                                    onValueChange = { save(currentSettings.copy(quickGmailAddress = it)) },
                                    label = { Text("Your Gmail Address") },
                                    placeholder = { Text("e.g. myaccount@gmail.com") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = currentSettings.quickGmailAppPassword,
                                    onValueChange = { save(currentSettings.copy(quickGmailAppPassword = it)) },
                                    label = { Text("Google App Password (16 chars)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation()
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                AssistChip(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/apppasswords")).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    },
                                    label = { Text("Generate Google App Password ↗", fontSize = 11.sp) },
                                    trailingIcon = { Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isTestingSmtp = true
                                        val result = SmtpSender().testConnection(currentSettings)
                                        isTestingSmtp = false
                                        if (result.isSuccess) {
                                            Toast.makeText(context, "Test email delivered successfully!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Test failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                enabled = !isTestingSmtp && currentSettings.isEmailConfigured,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isTestingSmtp) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                } else {
                                    Text("Send Test Email")
                                }
                            }
                        }
                    }
                }

                // ── 3. Reverse SMS Card ─────────────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF00897B))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text("Reverse SMS", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(
                                        "Send carrier SMS from this phone remotely",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = currentSettings.reverseSmsEnabled,
                                onCheckedChange = { save(currentSettings.copy(reverseSmsEnabled = it)) }
                            )
                        }

                        if (currentSettings.reverseSmsEnabled) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "To send an SMS from this phone anywhere in the world, message your linked Telegram bot:",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF5F5F5), shape = RoundedCornerShape(6.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    "/sms +1234567890 Hello World",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = Color(0xFF00796B),
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = currentSettings.reverseSmsPin,
                                onValueChange = { save(currentSettings.copy(reverseSmsPin = it)) },
                                label = { Text("Security PIN (min 6 chars)") },
                                placeholder = { Text("Set a strong PIN") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                        }
                    }
                }
            }

            // ═══════════════════════════════════════════════════════════════════
            // MODE B: DEVELOPER MODE (CUSTOM / SELF-HOSTED SETUP)
            // ═══════════════════════════════════════════════════════════════════
            if (currentSettings.isDeveloperMode) {
                // Developer Mode Banner
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEDE7F6))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Build, contentDescription = null, tint = Color(0xFF5E35B1))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Developer & Self-Hosted Mode",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF311B92),
                                fontSize = 15.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Full manual control over custom Telegram Bot tokens, self-hosted SMTP servers, and IMAP remote triggers.",
                            fontSize = 12.sp,
                            color = Color(0xFF512DA8)
                        )
                    }
                }

                // ── Developer Telegram Section ──────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Send, contentDescription = null, tint = Color(0xFF29B6F6))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Custom Telegram Bot", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Switch(
                                checked = currentSettings.telegramEnabled,
                                onCheckedChange = { save(currentSettings.copy(telegramEnabled = it)) }
                            )
                        }

                        if (currentSettings.telegramEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = currentSettings.telegramBotToken,
                                onValueChange = { save(currentSettings.copy(telegramBotToken = it)) },
                                label = { Text("Custom Bot Token") },
                                placeholder = { Text("123456789:ABCdefGhIJKlmNoPQRsTUVwxyZ") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.telegramChatId,
                                onValueChange = { save(currentSettings.copy(telegramChatId = it)) },
                                label = { Text("Authorized Chat ID") },
                                placeholder = { Text("e.g. 987654321") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isTestingTelegram = true
                                        val result = TelegramService().testConnection(
                                            currentSettings.telegramBotToken,
                                            currentSettings.telegramChatId
                                        )
                                        isTestingTelegram = false
                                        if (result.isSuccess) {
                                            Toast.makeText(context, "Telegram test succeeded!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                enabled = !isTestingTelegram && currentSettings.telegramBotToken.isNotBlank() && currentSettings.telegramChatId.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isTestingTelegram) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                } else {
                                    Text("Send Test Message via Custom Bot")
                                }
                            }
                        }
                    }
                }

                // ── Developer Direct SMTP Section ───────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFFEA4335))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Custom SMTP Server", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Switch(
                                checked = currentSettings.smtpEnabled,
                                onCheckedChange = { save(currentSettings.copy(smtpEnabled = it)) }
                            )
                        }

                        if (currentSettings.smtpEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = currentSettings.smtpHost,
                                    onValueChange = { save(currentSettings.copy(smtpHost = it)) },
                                    label = { Text("SMTP Host") },
                                    modifier = Modifier.weight(2f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = currentSettings.smtpPort.toString(),
                                    onValueChange = {
                                        val port = it.toIntOrNull() ?: 465
                                        save(currentSettings.copy(smtpPort = port))
                                    },
                                    label = { Text("Port") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.smtpUsername,
                                onValueChange = { save(currentSettings.copy(smtpUsername = it)) },
                                label = { Text("SMTP Username / Email") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.smtpPassword,
                                onValueChange = { save(currentSettings.copy(smtpPassword = it)) },
                                label = { Text("Password / App Token") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation()
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.destinationEmail,
                                onValueChange = { save(currentSettings.copy(destinationEmail = it)) },
                                label = { Text("Destination Email") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isTestingSmtp = true
                                        val result = SmtpSender().testConnection(currentSettings)
                                        isTestingSmtp = false
                                        if (result.isSuccess) {
                                            Toast.makeText(context, "Custom SMTP test succeeded!", Toast.LENGTH_SHORT).show()
                                        } else {
                                            Toast.makeText(context, "Failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                        }
                                    }
                                },
                                enabled = !isTestingSmtp && currentSettings.destinationEmail.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isTestingSmtp) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                } else {
                                    Text("Send Test Email via Custom SMTP")
                                }
                            }
                        }
                    }
                }

                // ── Developer IMAP & Reverse SMS ────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF00897B))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("IMAP Email-to-SIM", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            Switch(
                                checked = currentSettings.reverseSmsEnabled,
                                onCheckedChange = { save(currentSettings.copy(reverseSmsEnabled = it)) }
                            )
                        }

                        if (currentSettings.reverseSmsEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = currentSettings.reverseSmsPin,
                                onValueChange = { save(currentSettings.copy(reverseSmsPin = it)) },
                                label = { Text("Secret Authorization PIN (min 6 chars)") },
                                placeholder = { Text("Required for IMAP commands") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.authorizedEmailSenders,
                                onValueChange = { save(currentSettings.copy(authorizedEmailSenders = it)) },
                                label = { Text("Authorized Sender Emails (comma-separated)") },
                                placeholder = { Text("you@gmail.com, backup@domain.com") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.imapHost,
                                onValueChange = { save(currentSettings.copy(imapHost = it)) },
                                label = { Text("IMAP Server Host") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.imapUsername,
                                onValueChange = { save(currentSettings.copy(imapUsername = it)) },
                                label = { Text("IMAP Username / Email") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = currentSettings.imapPassword,
                                onValueChange = { save(currentSettings.copy(imapPassword = it)) },
                                label = { Text("IMAP Password") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation()
                            )
                        }
                    }
                }
            }

            // ═══════════════════════════════════════════════════════════════════
            // COMMON SECTIONS (FOR BOTH MODES)
            // ═══════════════════════════════════════════════════════════════════

            // ── SIM / Number Filter ─────────────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.SimCard,
                            contentDescription = null,
                            tint = Color(0xFF7C4DFF)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "SIM / Number Filter",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                "Forward only from selected SIMs. Leave all unchecked to forward from every SIM.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val detectedSims = remember { SimHelper.getActiveSims(context) }
                    if (detectedSims.isNotEmpty()) {
                        Text(
                            "Detected SIMs",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        detectedSims.forEach { sim ->
                            val chipLabel = buildString {
                                append("SIM ${sim.slotIndex + 1}")
                                if (sim.displayName.isNotBlank()) append(" · ${sim.displayName}")
                                sim.phoneNumber?.let { append(" · $it") }
                            }
                            val number = sim.phoneNumber ?: "sim_slot_${sim.slotIndex}"
                            val selected = currentSettings.trackedPhoneNumbers.contains(number)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    val updated = if (selected)
                                        currentSettings.trackedPhoneNumbers - number
                                    else
                                        currentSettings.trackedPhoneNumbers + number
                                    save(currentSettings.copy(trackedPhoneNumbers = updated))
                                },
                                label = { Text(chipLabel, fontSize = 13.sp) },
                                leadingIcon = if (selected) {{
                                    Icon(Icons.Default.Check, contentDescription = null)
                                }} else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF7C4DFF).copy(alpha = 0.15f),
                                    selectedLabelColor = Color(0xFF7C4DFF)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    var manualNumber by remember { mutableStateOf("") }
                    Text(
                        "Add number manually",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualNumber,
                            onValueChange = { manualNumber = it },
                            label = { Text("Phone number") },
                            placeholder = { Text("+1 555 000 1234") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                val trimmed = manualNumber.trim()
                                if (trimmed.isNotBlank()) {
                                    save(currentSettings.copy(
                                        trackedPhoneNumbers = currentSettings.trackedPhoneNumbers + trimmed
                                    ))
                                    manualNumber = ""
                                }
                            },
                            enabled = manualNumber.isNotBlank()
                        ) { Text("Add") }
                    }

                    val manuallyAdded = currentSettings.trackedPhoneNumbers.filter { n ->
                        detectedSims.none { it.phoneNumber == n }
                    }
                    if (manuallyAdded.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Manually added",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        manuallyAdded.forEach { number ->
                            AssistChip(
                                onClick = {
                                    save(currentSettings.copy(
                                        trackedPhoneNumbers = currentSettings.trackedPhoneNumbers - number
                                    ))
                                },
                                label = { Text(number, fontSize = 13.sp) },
                                trailingIcon = {
                                    Icon(Icons.Default.Close, contentDescription = "Remove")
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = Color(0xFF7C4DFF).copy(alpha = 0.10f),
                                    labelColor = Color(0xFF7C4DFF)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }

                    if (currentSettings.trackedPhoneNumbers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "✓ Forwarding only from ${currentSettings.trackedPhoneNumbers.size} number(s)",
                            fontSize = 12.sp,
                            color = Color(0xFF7C4DFF),
                            fontWeight = FontWeight.Medium
                        )
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Forwarding from all SIMs (no filter active)",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }

            // ── Device Reliability & Battery ────────────────────────────────────
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = Color(0xFFF57F17))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Daemon & Battery Optimization", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "To prevent Android from killing the background relay when idle for days, exclude RoamBridge from battery optimizations.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { PermissionHelper.requestIgnoreBatteryOptimizations(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Disable Battery Optimization")
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Heartbeat Report", fontSize = 14.sp)
                        Switch(
                            checked = currentSettings.heartbeatDailyEnabled,
                            onCheckedChange = { save(currentSettings.copy(heartbeatDailyEnabled = it)) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ── App Security & Hybrid Lock ─────────────────────────────────────
            var showSetPinDialog by remember { mutableStateOf(false) }
            var showDisablePinDialog by remember { mutableStateOf(false) }
            var pinInput by remember { mutableStateOf("") }
            var pinConfirmInput by remember { mutableStateOf("") }
            var pinError by remember { mutableStateOf<String?>(null) }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("App Lock & Security", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Require a PIN or Biometrics (Fingerprint/Face ID) whenever RoamBridge is launched or resumed.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable App Lock", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = currentSettings.appLockEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    pinInput = ""
                                    pinConfirmInput = ""
                                    pinError = null
                                    showSetPinDialog = true
                                } else {
                                    pinInput = ""
                                    pinError = null
                                    showDisablePinDialog = true
                                }
                            }
                        )
                    }

                    if (currentSettings.appLockEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (SecurityManager.canAuthenticateBiometric(context)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Biometric Unlock", fontSize = 14.sp)
                                }
                                Switch(
                                    checked = currentSettings.biometricEnabled,
                                    onCheckedChange = { save(currentSettings.copy(biometricEnabled = it)) }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                pinInput = ""
                                pinConfirmInput = ""
                                pinError = null
                                showSetPinDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Change Security PIN")
                        }
                    }
                }
            }

            // Set PIN Dialog
            if (showSetPinDialog) {
                AlertDialog(
                    onDismissRequest = { showSetPinDialog = false },
                    title = { Text(if (currentSettings.appLockEnabled) "Change Security PIN" else "Set Security PIN") },
                    text = {
                        Column {
                            Text("Enter a 4 to 6-digit security PIN:", fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) pinInput = it },
                                label = { Text("Enter PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = pinConfirmInput,
                                onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) pinConfirmInput = it },
                                label = { Text("Confirm PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            if (pinError != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(pinError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (pinInput.length < 4) {
                                    pinError = "PIN must be at least 4 digits"
                                } else if (pinInput != pinConfirmInput) {
                                    pinError = "PINs do not match"
                                } else {
                                    val hashed = SecurityManager.hashPin(pinInput)
                                    save(currentSettings.copy(appLockEnabled = true, appLockPin = hashed))
                                    showSetPinDialog = false
                                }
                            }
                        ) {
                            Text("Save PIN")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showSetPinDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            // Disable PIN Dialog (verify current PIN before disabling)
            if (showDisablePinDialog) {
                AlertDialog(
                    onDismissRequest = { showDisablePinDialog = false },
                    title = { Text("Disable App Lock") },
                    text = {
                        Column {
                            Text("Enter your current PIN to disable App Lock:", fontSize = 13.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) pinInput = it },
                                label = { Text("Current PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                            )
                            if (pinError != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(pinError!!, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (SecurityManager.verifyPin(pinInput, currentSettings.appLockPin)) {
                                    save(currentSettings.copy(appLockEnabled = false, appLockPin = ""))
                                    showDisablePinDialog = false
                                } else {
                                    pinError = "Incorrect PIN"
                                }
                            }
                        ) {
                            Text("Disable")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDisablePinDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
