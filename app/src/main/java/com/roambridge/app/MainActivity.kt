package com.roambridge.app

import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.roambridge.app.data.repository.SettingsRepository
import com.roambridge.app.data.repository.SmsRepository
import com.roambridge.app.security.SecurityManager
import com.roambridge.app.service.BridgeForegroundService
import com.roambridge.app.ui.components.BottomNavBar
import com.roambridge.app.ui.components.Screen
import com.roambridge.app.ui.screens.DashboardScreen
import com.roambridge.app.ui.screens.LockScreen
import com.roambridge.app.ui.screens.OutboxScreen
import com.roambridge.app.ui.screens.RulesScreen
import com.roambridge.app.ui.screens.SettingsScreen
import com.roambridge.app.ui.theme.RoamBridgeTheme
import com.roambridge.app.util.PermissionHelper

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val settingsRepo = SettingsRepository(applicationContext)
        val smsRepo = SmsRepository(applicationContext)

        setContent {
            RoamBridgeTheme {
                MainAppContainer(
                    activity = this,
                    settingsRepo = settingsRepo,
                    smsRepo = smsRepo
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            val allGranted = grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }
            val settingsRepo = SettingsRepository(applicationContext)
            if (allGranted && settingsRepo.getSettings().bridgeServiceEnabled) {
                BridgeForegroundService.start(this)
            }
        }
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 1001
    }
}

@Composable
fun MainAppContainer(
    activity: FragmentActivity,
    settingsRepo: SettingsRepository,
    smsRepo: SmsRepository
) {
    val context = LocalContext.current
    val settings by settingsRepo.settingsFlow.collectAsState()
    var currentScreen by remember { mutableStateOf(Screen.DASHBOARD) }

    // Lock State Management
    var isLocked by remember { mutableStateOf(settings.appLockEnabled && settings.appLockPin.isNotBlank()) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Auto-lock when backgrounded
    DisposableEffect(lifecycleOwner, settings.appLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && settings.appLockEnabled && settings.appLockPin.isNotBlank()) {
                isLocked = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Auto-trigger Biometrics on launch if locked and enabled
    fun triggerBiometrics() {
        if (SecurityManager.canAuthenticateBiometric(context)) {
            SecurityManager.showBiometricPrompt(
                activity = activity,
                onSuccess = { isLocked = false },
                onError = { /* User can fall back to PIN */ }
            )
        }
    }

    LaunchedEffect(isLocked) {
        if (isLocked && settings.biometricEnabled) {
            triggerBiometrics()
        }
    }

    LaunchedEffect(Unit) {
        if (!PermissionHelper.hasAllPermissions(context)) {
            ActivityCompat.requestPermissions(
                activity,
                PermissionHelper.REQUIRED_PERMISSIONS,
                1001
            )
        }
    }

    if (isLocked) {
        LockScreen(
            storedPinHash = settings.appLockPin,
            canBiometric = settings.biometricEnabled && SecurityManager.canAuthenticateBiometric(context),
            onUnlocked = { isLocked = false },
            onBiometricRequested = { triggerBiometrics() }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                BottomNavBar(
                    currentScreen = currentScreen,
                    onScreenSelected = { currentScreen = it }
                )
            }
        ) { innerPadding ->
            Modifier.padding(innerPadding)
            when (currentScreen) {
                Screen.DASHBOARD -> DashboardScreen(smsRepo = smsRepo, settingsRepo = settingsRepo)
                Screen.OUTBOX -> OutboxScreen(smsRepo = smsRepo, settingsRepo = settingsRepo)
                Screen.RULES -> RulesScreen(settingsRepo = settingsRepo)
                Screen.SETTINGS -> SettingsScreen(settingsRepo = settingsRepo)
            }
        }
    }
}
