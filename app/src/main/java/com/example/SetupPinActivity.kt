package com.example

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.data.IntruderSelfieManager
import com.example.data.PinSecurityManager
import com.example.data.VaultDatabase
import com.example.data.VaultRepository
import com.example.ui.calculator.CalculatorUnlockScreen
import com.example.ui.calculator.PinSetupMode
import com.example.ui.calculator.SetupPinScreen
import com.example.ui.calculator.SmartToolsScreen
import com.example.ui.theme.CalcVaultTheme
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.VaultCyan
import com.example.ui.vault.LoginScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class Screen { LOGIN, SETUP_PIN, CALCULATOR, VAULT, TOOLS }

/**
 * LAUNCHER Activity for CalcVault.
 * - Routes cleanly via Screen { SETUP_PIN, CALCULATOR, VAULT, TOOLS }.
 * - Real PIN opens the real vault; Decoy PIN opens an empty decoy vault.
 * - Security question recovery lets users reset their PIN without losing data.
 */
class SetupPinActivity : ComponentActivity() {

    companion object {
        const val EXTRA_CHANGE_PIN = "extra_change_pin"
        const val EXTRA_FORCE_CALCULATOR = "extra_force_calculator"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val securityManager = PinSecurityManager(applicationContext)
        val repository = VaultRepository(
            context = applicationContext,
            dao = VaultDatabase.getInstance(applicationContext).vaultDao()
        )
        val isChangePinFlow = intent.getBooleanExtra(EXTRA_CHANGE_PIN, false)
        val startInCalculatorPreview = intent.getBooleanExtra(EXTRA_FORCE_CALCULATOR, false)

        setContent {
            CalcVaultTheme {
                val scope = rememberCoroutineScope()
                val settings by securityManager.settingsFlow.collectAsState(initial = null)
                var forceCalculatorPreview by remember { mutableStateOf(startInCalculatorPreview) }
                var activeScreenOverride by remember { mutableStateOf<Screen?>(null) }
                var errorText by remember { mutableStateOf<String?>(null) }
                var lockoutSeconds by remember { mutableLongStateOf(0L) }
                var wrongPinAttempts by remember { mutableIntStateOf(0) }

                val currentSettings = settings
                LaunchedEffect(currentSettings?.privacyScreenEnabled) {
                    if (currentSettings?.privacyScreenEnabled == true) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                LaunchedEffect(currentSettings?.lockoutUntilMillis) {
                    val until = currentSettings?.lockoutUntilMillis ?: 0L
                    while (until > System.currentTimeMillis()) {
                        lockoutSeconds = ((until - System.currentTimeMillis()) + 999L) / 1000L
                        delay(500L)
                    }
                    lockoutSeconds = 0L
                }

                if (currentSettings == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = VaultCyan)
                    }
                } else {
                    val defaultScreen = when {
                        !isChangePinFlow && Firebase.auth.currentUser == null -> Screen.LOGIN
                        currentSettings.isPinSet &&
                            !isChangePinFlow &&
                            (currentSettings.disguiseAsCalculator || forceCalculatorPreview) -> Screen.CALCULATOR
                        else -> Screen.SETUP_PIN
                    }

                    val currentScreen = activeScreenOverride ?: defaultScreen

                    when (currentScreen) {
                        Screen.LOGIN -> LoginScreen(
                            currentUser = Firebase.auth.currentUser,
                            accountProfile = null,
                            cloudNotes = emptyList(),
                            localNotesCount = 0,
                            isDecoyMode = false,
                            allowSkip = false,
                            onSuppressAutoLock = {},
                            onLoginSuccess = {
                                val user = Firebase.auth.currentUser
                                scope.launch {
                                    if (user != null) {
                                        securityManager.saveAccountCache(
                                            user.displayName ?: "CalcVault User",
                                            user.email.orEmpty()
                                        )
                                    }
                                    securityManager.setHasSeenLoginPrompt(true)
                                    activeScreenOverride = if (currentSettings.isPinSet) Screen.CALCULATOR else Screen.SETUP_PIN
                                }
                            },
                            onBackupNotes = { onDone -> onDone("Open the vault to back up notes") },
                            onRestoreNotes = { onDone -> onDone("Open the vault to restore notes") },
                            onSignOutComplete = {}
                        )

                        Screen.CALCULATOR -> CalculatorUnlockScreen(
                            expectedPinLength = currentSettings.pinLength,
                            decoyPinLength = if (currentSettings.hasDecoyPin) currentSettings.decoyPinLength else 0,
                            recoveryQuestion = if (currentSettings.hasRecoveryConfigured) currentSettings.recoveryQuestion else null,
                            onTryUnlock = { candidate ->
                                when (securityManager.verifyPin(candidate)) {
                                    is PinSecurityManager.VerifyResult.Success -> {
                                        wrongPinAttempts = 0
                                        activeScreenOverride = Screen.VAULT
                                        openMainVault(decoyMode = false)
                                        true
                                    }
                                    is PinSecurityManager.VerifyResult.DecoySuccess -> {
                                        wrongPinAttempts = 0
                                        activeScreenOverride = Screen.VAULT
                                        openMainVault(decoyMode = true)
                                        true
                                    }
                                    is PinSecurityManager.VerifyResult.Invalid -> {
                                        if (candidate.length in 4..6 && candidate.all(Char::isDigit)) {
                                            wrongPinAttempts++
                                            if (wrongPinAttempts >= 3) {
                                                if (currentSettings.intruderSelfieEnabled) {
                                                    IntruderSelfieManager.captureSilently(
                                                        this@SetupPinActivity,
                                                        this@SetupPinActivity
                                                    )
                                                }
                                                wrongPinAttempts = 0
                                            }
                                        }
                                        false
                                    }
                                    else -> false
                                }
                            },
                            onVerifyRecoveryAnswer = { answer ->
                                val ok = securityManager.verifyRecoveryAnswer(answer)
                                if (ok) {
                                    forceCalculatorPreview = false
                                    activeScreenOverride = Screen.SETUP_PIN
                                    errorText = null
                                }
                                ok
                            },
                            onOpenTools = { activeScreenOverride = Screen.TOOLS },
                            onResetVault = {
                                repository.clearAllVaultData()
                                securityManager.clearPinAndPreferences()
                                forceCalculatorPreview = false
                                activeScreenOverride = Screen.SETUP_PIN
                                errorText = null
                            }
                        )

                        Screen.TOOLS -> SmartToolsScreen(
                            onBack = { activeScreenOverride = Screen.CALCULATOR }
                        )

                        Screen.VAULT -> {
                            LaunchedEffect(Unit) { openMainVault(decoyMode = false) }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(ObsidianBackground),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = VaultCyan)
                            }
                        }

                        Screen.SETUP_PIN -> {
                            val mode = when {
                                isChangePinFlow && currentSettings.isPinSet -> PinSetupMode.CHANGE_PIN
                                !currentSettings.isPinSet -> PinSetupMode.INITIAL_SETUP
                                else -> PinSetupMode.DIRECT_UNLOCK
                            }

                            SetupPinScreen(
                                mode = mode,
                                expectedPinLength = currentSettings.pinLength,
                                lockoutSeconds = lockoutSeconds,
                                errorText = errorText,
                                onClearError = { errorText = null },
                                onVerifyPin = { pin ->
                                    when (val result = securityManager.verifyPin(pin)) {
                                        is PinSecurityManager.VerifyResult.Success -> {
                                            wrongPinAttempts = 0
                                            errorText = null
                                            true
                                        }
                                        is PinSecurityManager.VerifyResult.DecoySuccess -> {
                                            wrongPinAttempts = 0
                                            if (!isChangePinFlow) {
                                                openMainVault(decoyMode = true)
                                            }
                                            false
                                        }
                                        is PinSecurityManager.VerifyResult.Invalid -> {
                                            errorText = "Wrong PIN (${result.attemptsRemaining} tries left)"
                                            wrongPinAttempts++
                                            if (wrongPinAttempts >= 3) {
                                                if (currentSettings.intruderSelfieEnabled) {
                                                    IntruderSelfieManager.captureSilently(
                                                        this@SetupPinActivity,
                                                        this@SetupPinActivity
                                                    )
                                                }
                                                wrongPinAttempts = 0
                                            }
                                            false
                                        }
                                        is PinSecurityManager.VerifyResult.LockedOut -> {
                                            lockoutSeconds = result.secondsRemaining
                                            errorText = null
                                            false
                                        }
                                        is PinSecurityManager.VerifyResult.NotConfigured -> false
                                    }
                                },
                                onSavePin = { newPin ->
                                    securityManager.savePin(newPin)
                                },
                                onOpenVault = {
                                    if (isChangePinFlow) {
                                        finish()
                                    } else {
                                        activeScreenOverride = Screen.VAULT
                                        openMainVault(decoyMode = false)
                                    }
                                },
                                onSwitchToCalculator = {
                                    scope.launch {
                                        securityManager.setDisguiseAsCalculator(true)
                                        forceCalculatorPreview = true
                                        activeScreenOverride = Screen.CALCULATOR
                                    }
                                },
                                onBack = if (isChangePinFlow) ({ finish() }) else null
                            )
                        }
                    }
                }
            }
        }
    }

    private fun openMainVault(decoyMode: Boolean) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra(MainActivity.EXTRA_DECOY_MODE, decoyMode)
        }
        startActivity(intent)
        finish()
    }
}
