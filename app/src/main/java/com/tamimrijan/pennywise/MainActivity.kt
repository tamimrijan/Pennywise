package com.tamimrijan.pennywise

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tamimrijan.pennywise.domain.BackupCodec
import com.tamimrijan.pennywise.domain.SecurityEngine
import com.tamimrijan.pennywise.reminders.ReminderScheduler
import com.tamimrijan.pennywise.security.BiometricAvailability
import com.tamimrijan.pennywise.security.BiometricHelper
import com.tamimrijan.pennywise.ui.PennywiseRoot
import com.tamimrijan.pennywise.ui.PennywiseViewModel
import com.tamimrijan.pennywise.ui.components.rememberAnimationsEnabled
import com.tamimrijan.pennywise.ui.screens.AuthSuccessScreen
import com.tamimrijan.pennywise.ui.screens.LockScreen
import com.tamimrijan.pennywise.ui.screens.OnboardingScreen
import com.tamimrijan.pennywise.ui.screens.PinSetupMode
import com.tamimrijan.pennywise.ui.screens.PinSetupScreen
import com.tamimrijan.pennywise.ui.screens.ReauthDialog
import com.tamimrijan.pennywise.ui.screens.UnlockMethod
import com.tamimrijan.pennywise.ui.theme.PennywiseTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class PendingReauth(
    val title: String,
    val subtitle: String,
    val onAuthorized: () -> Unit
)

class MainActivity : FragmentActivity() {
    private var backgroundedAtMillis: Long? = null
    private var suppressNextBackgroundLock: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val vm: PennywiseViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val securityConfig by vm.securityConfig.collectAsStateWithLifecycle()
            val isUnlocked by vm.isUnlocked.collectAsStateWithLifecycle()
            val needsLegacyPinMigration by vm.needsLegacyPinMigration.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val context = LocalContext.current

            var hasNotifPerm by remember {
                mutableStateOf(ReminderScheduler.hasNotificationPermission(context))
            }
            var notifRequestInFlight by remember { mutableStateOf(false) }
            var finishOnboardingOnPermResult by remember { mutableStateOf(false) }

            var inChangePin by remember { mutableStateOf(false) }
            var inRecoveryReset by remember { mutableStateOf(false) }
            var biometricPromptActive by remember { mutableStateOf(false) }
            var biometricErrorMessage by remember { mutableStateOf<String?>(null) }
            var unlockSuccessMethod by remember { mutableStateOf<UnlockMethod?>(null) }
            var pendingReauth by remember { mutableStateOf<PendingReauth?>(null) }
            var pendingDecodedBackup by remember { mutableStateOf<BackupCodec.DecodedBackup?>(null) }

            var biometricAvailable by remember {
                mutableStateOf(
                    BiometricHelper.checkBiometricAvailability(context) == BiometricAvailability.AVAILABLE
                )
            }
            var deviceCredentialAvailable by remember {
                mutableStateOf(BiometricHelper.isDeviceCredentialAvailable(context))
            }

            val latestConfig by rememberUpdatedState(securityConfig)
            val latestUnlocked by rememberUpdatedState(isUnlocked)

            // Lifecycle observer for 30-second (or configured) background auto-lock
            DisposableEffect(lifecycle) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            if (suppressNextBackgroundLock) {
                                suppressNextBackgroundLock = false
                            } else if (!isChangingConfigurations && latestUnlocked) {
                                backgroundedAtMillis = System.currentTimeMillis()
                            }
                        }
                        Lifecycle.Event.ON_START -> {
                            vm.syncDueRecurring(notifyWhenInserted = false)
                            hasNotifPerm = ReminderScheduler.hasNotificationPermission(context)
                            biometricAvailable =
                                BiometricHelper.checkBiometricAvailability(context) == BiometricAvailability.AVAILABLE
                            deviceCredentialAvailable =
                                BiometricHelper.isDeviceCredentialAvailable(context)
                            val cfg = latestConfig
                            if (cfg.pinConfigured && SecurityEngine.shouldLockAfterBackground(
                                    backgroundedAtMillis = backgroundedAtMillis,
                                    nowMillis = System.currentTimeMillis(),
                                    timeoutSeconds = cfg.lockTimeoutSeconds
                                )
                            ) {
                                vm.lockSession()
                                unlockSuccessMethod = null
                                biometricPromptActive = false
                                biometricErrorMessage = null
                                pendingReauth = null
                                inChangePin = false
                            }
                            backgroundedAtMillis = null
                        }
                        else -> Unit
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            val notifLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                notifRequestInFlight = false
                hasNotifPerm = granted || ReminderScheduler.hasNotificationPermission(context)
                if (hasNotifPerm) {
                    ReminderScheduler.ensureChannel(context)
                }
                if (finishOnboardingOnPermResult) {
                    finishOnboardingOnPermResult = false
                    vm.updateSettings { it.copy(onboardingCompleted = true) }
                }
                if (hasNotifPerm) {
                    vm.notifyMessage("Notifications enabled")
                } else {
                    vm.notifyMessage("Notifications off. You can enable them anytime in Settings.")
                }
            }

            fun requestNotificationPermissionSafely(completeOnboardingAfter: Boolean) {
                if (notifRequestInFlight) return
                val alreadyGranted = ReminderScheduler.hasNotificationPermission(context)
                hasNotifPerm = alreadyGranted
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || alreadyGranted) {
                    ReminderScheduler.ensureChannel(context)
                    if (completeOnboardingAfter) {
                        vm.updateSettings { it.copy(onboardingCompleted = true) }
                    }
                    return
                }
                notifRequestInFlight = true
                finishOnboardingOnPermResult = completeOnboardingAfter
                suppressNextBackgroundLock = true
                runCatching {
                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }.onFailure {
                    notifRequestInFlight = false
                    finishOnboardingOnPermResult = false
                    if (completeOnboardingAfter) {
                        vm.updateSettings { it.copy(onboardingCompleted = true) }
                    }
                    vm.notifyMessage("Could not open permission dialog. You can enable notifications in Settings.")
                }
            }

            val deviceCredentialLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == RESULT_OK) {
                    biometricErrorMessage = null
                    inRecoveryReset = true
                } else {
                    biometricErrorMessage = "Phone screen lock verification was cancelled."
                }
            }

            val exportLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                val json = vm.buildBackupJson()
                                contentResolver.openOutputStream(uri)?.use { out ->
                                    out.write(json.toByteArray(Charsets.UTF_8))
                                } ?: error("Could not open file for writing.")
                            }
                        }.onSuccess {
                            vm.notifyMessage("Backup exported successfully")
                        }.onFailure { err ->
                            vm.notifyMessage("Backup failed: ${err.message ?: "unknown error"}")
                        }
                    }
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    scope.launch {
                        val decodedResult = withContext(Dispatchers.IO) {
                            runCatching {
                                val json = contentResolver.openInputStream(uri)?.use { input ->
                                    input.bufferedReader(Charsets.UTF_8).readText()
                                } ?: error("Could not open backup file.")
                                BackupCodec.decode(json).getOrThrow()
                            }
                        }
                        decodedResult.onSuccess { decoded ->
                            pendingDecodedBackup = decoded
                        }.onFailure { err ->
                            vm.notifyMessage("Oops, that backup file isn't valid: ${err.message ?: "invalid file"}")
                        }
                    }
                }
            }

            fun beginUnlockSuccess(method: UnlockMethod) {
                if (unlockSuccessMethod != null || isUnlocked) return
                biometricErrorMessage = null
                unlockSuccessMethod = method
            }

            fun triggerUnlockBiometric() {
                if (!biometricAvailable || biometricPromptActive || unlockSuccessMethod != null) return
                biometricPromptActive = true
                biometricErrorMessage = null
                BiometricHelper.showBiometricPrompt(
                    activity = this@MainActivity,
                    title = "Unlock Pennywise",
                    subtitle = "Confirm your fingerprint to continue",
                    negativeButtonText = "Use PIN",
                    onSuccess = {
                        biometricPromptActive = false
                        vm.onBiometricUnlockSuccess()
                        beginUnlockSuccess(UnlockMethod.FINGERPRINT)
                    },
                    onErrorOrCancel = { err ->
                        biometricPromptActive = false
                        if (!err.isNullOrBlank()) {
                            biometricErrorMessage = err
                        }
                    }
                )
            }

            LaunchedEffect(Unit) {
                vm.messages.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            val animationsEnabled = rememberAnimationsEnabled()
            val screenStage = when {
                !state.settings.onboardingCompleted -> "onboarding"
                !securityConfig.pinConfigured -> "pin_setup"
                inRecoveryReset -> "recovery_reset"
                unlockSuccessMethod != null -> "unlock_success"
                !isUnlocked -> "lock"
                inChangePin || needsLegacyPinMigration -> "change_pin"
                else -> "dashboard"
            }

            PennywiseTheme(
                themeMode = state.settings.themeMode,
                dynamicColor = state.settings.dynamicColor
            ) {
                AnimatedContent(
                    targetState = screenStage,
                    transitionSpec = {
                        if (!animationsEnabled) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else if (initialState == "unlock_success" && targetState == "dashboard") {
                            (fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it / 28 }) togetherWith
                                fadeOut(tween(220, easing = FastOutSlowInEasing))
                        } else {
                            fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(180, easing = FastOutSlowInEasing))
                        }
                    },
                    label = "rootAuthTransition"
                ) { stage ->
                    when (stage) {
                    "onboarding" -> {
                        OnboardingScreen(
                            hasNotificationPermission = hasNotifPerm,
                            requestInProgress = notifRequestInFlight,
                            onRequestNotificationAndContinue = {
                                requestNotificationPermissionSafely(completeOnboardingAfter = true)
                            },
                            onContinueWithoutPermission = {
                                vm.updateSettings { it.copy(onboardingCompleted = true) }
                            }
                        )
                    }

                    "pin_setup" -> {
                        PinSetupScreen(
                            mode = PinSetupMode.FIRST_TIME,
                            biometricAvailable = biometricAvailable,
                            onVerifyBiometricEnrollment = { onResult ->
                                BiometricHelper.showBiometricPrompt(
                                    activity = this@MainActivity,
                                    title = "Enable fingerprint unlock",
                                    subtitle = "Verify your fingerprint to turn on biometric unlock",
                                    negativeButtonText = "Cancel",
                                    onSuccess = { onResult(true) },
                                    onErrorOrCancel = { onResult(false) }
                                )
                            },
                            onComplete = { pin, enableBiometric ->
                                vm.setNewPin(pin, enableBiometric)
                                vm.markUnlocked()
                            }
                        )
                    }

                    "recovery_reset" -> {
                        PinSetupScreen(
                            mode = PinSetupMode.RECOVERY_RESET,
                            biometricAvailable = biometricAvailable,
                            onVerifyBiometricEnrollment = { onResult ->
                                BiometricHelper.showBiometricPrompt(
                                    activity = this@MainActivity,
                                    title = "Enable fingerprint unlock",
                                    subtitle = "Verify your fingerprint to turn on biometric unlock",
                                    negativeButtonText = "Cancel",
                                    onSuccess = { onResult(true) },
                                    onErrorOrCancel = { onResult(false) }
                                )
                            },
                            onComplete = { pin, enableBiometric ->
                                vm.setNewPin(pin, enableBiometric)
                                inRecoveryReset = false
                                vm.markUnlocked()
                                vm.notifyMessage("App PIN reset successfully")
                            },
                            onCancel = {
                                inRecoveryReset = false
                            }
                        )
                    }

                    "unlock_success" -> {
                        AuthSuccessScreen(
                            method = unlockSuccessMethod ?: UnlockMethod.PIN,
                            onComplete = {
                                if (unlockSuccessMethod != null) {
                                    unlockSuccessMethod = null
                                    vm.markUnlocked()
                                }
                            }
                        )
                    }

                    "lock" -> {
                        LockScreen(
                            config = securityConfig,
                            biometricAvailable = biometricAvailable,
                            biometricPromptActive = biometricPromptActive || unlockSuccessMethod != null,
                            deviceCredentialAvailable = deviceCredentialAvailable,
                            biometricErrorMessage = biometricErrorMessage,
                            onVerifyPin = vm::verifyPin,
                            onTriggerBiometric = ::triggerUnlockBiometric,
                            onStartForgotPinRecovery = {
                                if (biometricPromptActive) return@LockScreen
                                biometricPromptActive = true
                                BiometricHelper.showDeviceCredentialRecovery(
                                    activity = this@MainActivity,
                                    onLaunchLegacyIntent = { intent ->
                                        biometricPromptActive = false
                                        suppressNextBackgroundLock = true
                                        deviceCredentialLauncher.launch(intent)
                                    },
                                    onSuccess = {
                                        biometricPromptActive = false
                                        biometricErrorMessage = null
                                        inRecoveryReset = true
                                    },
                                    onErrorOrCancel = { err ->
                                        biometricPromptActive = false
                                        if (!err.isNullOrBlank()) {
                                            biometricErrorMessage = err
                                        }
                                    }
                                )
                            },
                            onOpenDeviceSecuritySettings = {
                                runCatching {
                                    suppressNextBackgroundLock = true
                                    startActivity(Intent(AndroidSettings.ACTION_SECURITY_SETTINGS))
                                }.onFailure {
                                    biometricErrorMessage = "Open Android Settings > Security to set a phone screen lock."
                                }
                            },
                            onUnlocked = {
                                beginUnlockSuccess(UnlockMethod.PIN)
                            }
                        )
                    }

                    "change_pin" -> {
                        PinSetupScreen(
                            mode = PinSetupMode.CHANGE_PIN,
                            biometricAvailable = biometricAvailable,
                            onVerifyBiometricEnrollment = { onResult ->
                                BiometricHelper.showBiometricPrompt(
                                    activity = this@MainActivity,
                                    title = "Keep fingerprint unlock",
                                    subtitle = "Verify your fingerprint to keep biometric unlock active",
                                    negativeButtonText = "Cancel",
                                    onSuccess = { onResult(true) },
                                    onErrorOrCancel = { onResult(false) }
                                )
                            },
                            onComplete = { pin, enableBiometric ->
                                vm.setNewPin(pin, enableBiometric)
                                inChangePin = false
                                vm.notifyMessage("4-digit App PIN updated")
                            },
                            onCancel = if (needsLegacyPinMigration) null else ({ inChangePin = false })
                        )
                    }

                    else -> {
                        PennywiseRoot(
                            state = state,
                            snackbarHostState = snackbarHostState,
                            hasNotificationPermission = hasNotifPerm,
                            securityConfig = securityConfig,
                            biometricAvailable = biometricAvailable,
                            onShiftDashboardMonth = vm::shiftDashboardMonth,
                            onUpdateFilter = vm::updateFilter,
                            onResetFilter = vm::resetFilter,
                            onToggleYearly = vm::setReportYearly,
                            onShiftPeriod = vm::shiftReportPeriod,
                            onSaveTransaction = vm::saveTransaction,
                            onDeleteTransaction = vm::deleteTransaction,
                            onSavePerson = vm::savePerson,
                            onDeletePerson = vm::deletePerson,
                            onSaveDebtWithPerson = vm::saveDebtWithOptionalNewPerson,
                            onDeleteDebt = vm::deleteDebt,
                            onRecordRepayment = vm::recordRepayment,
                            onDeleteRepayment = vm::deleteRepayment,
                            onSaveRecurringRule = vm::saveRecurringRule,
                            onDeleteRecurringRule = vm::deleteRecurringRule,
                            onConfirmRecurringOccurrence = vm::confirmRecurringOccurrence,
                            onSkipRecurringOccurrence = vm::skipNextRecurringOccurrence,
                            onToggleRecurringActive = vm::setRecurringRuleActive,
                            onSaveBudget = vm::saveBudget,
                            onDeleteBudget = vm::deleteBudget,
                            onAddCustomPaymentMethod = vm::addCustomPaymentMethod,
                            onDeleteCustomPaymentMethod = vm::deleteCustomPaymentMethod,
                            onUpdateSettings = vm::updateSettings,
                            onRequestNotificationPermission = {
                                requestNotificationPermissionSafely(completeOnboardingAfter = false)
                            },
                            onSendTestNotification = vm::sendTestReminder,
                            onExportBackup = {
                                pendingReauth = PendingReauth(
                                    title = "Verify to export backup",
                                    subtitle = "Confirm your identity before exporting your financial records.",
                                    onAuthorized = {
                                        suppressNextBackgroundLock = true
                                        runCatching {
                                            exportLauncher.launch("pennywise-backup-${LocalDate.now()}.json")
                                        }.onFailure {
                                            vm.notifyMessage("Could not open file picker.")
                                        }
                                    }
                                )
                            },
                            onImportBackup = {
                                pendingReauth = PendingReauth(
                                    title = "Verify to restore backup",
                                    subtitle = "Confirm your identity to choose a Pennywise backup file.",
                                    onAuthorized = {
                                        suppressNextBackgroundLock = true
                                        runCatching {
                                            importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                        }.onFailure {
                                            vm.notifyMessage("Could not open file picker.")
                                        }
                                    }
                                )
                            },
                            onClearAllData = {
                                pendingReauth = PendingReauth(
                                    title = "Verify to reset all data",
                                    subtitle = "Confirm your identity before deleting local financial records.",
                                    onAuthorized = { vm.clearAllData() }
                                )
                            },
                            onToggleBiometric = { enable ->
                                pendingReauth = PendingReauth(
                                    title = if (enable) "Enable fingerprint unlock" else "Disable fingerprint unlock",
                                    subtitle = if (enable) {
                                        "Confirm your App PIN before enabling fingerprint unlock."
                                    } else {
                                        "Confirm your identity. Your 4-digit App PIN will remain active."
                                    },
                                    onAuthorized = {
                                        if (enable) {
                                            BiometricHelper.showBiometricPrompt(
                                                activity = this@MainActivity,
                                                title = "Verify fingerprint",
                                                subtitle = "Confirm your fingerprint to enable biometric unlock",
                                                negativeButtonText = "Cancel",
                                                onSuccess = { vm.setBiometricEnabled(true) },
                                                onErrorOrCancel = { err ->
                                                    if (!err.isNullOrBlank()) vm.notifyMessage(err)
                                                }
                                            )
                                        } else {
                                            vm.setBiometricEnabled(false)
                                        }
                                    }
                                )
                            },
                            onChangeAppPin = {
                                pendingReauth = PendingReauth(
                                    title = "Change App PIN",
                                    subtitle = "Verify your current identity to set a new 4-digit PIN.",
                                    onAuthorized = { inChangePin = true }
                                )
                            },
                            onUpdateLockTimeout = { sec ->
                                pendingReauth = PendingReauth(
                                    title = "Update auto-lock",
                                    subtitle = "Confirm your identity to change the background lock timer.",
                                    onAuthorized = {
                                        vm.setLockTimeoutSeconds(sec)
                                        val label = when (sec) {
                                            0 -> "immediately"
                                            30 -> "after 30 seconds"
                                            60 -> "after 1 minute"
                                            else -> "after ${sec / 60} minutes"
                                        }
                                        vm.notifyMessage("Auto-lock set to lock $label")
                                    }
                                )
                            },
                            onLockNow = {
                                vm.lockSession()
                                unlockSuccessMethod = null
                                biometricPromptActive = false
                                biometricErrorMessage = null
                                pendingReauth = null
                            },
                            onNotifyMessage = vm::notifyMessage
                        )
                    }
                    }
                }

                pendingReauth?.let { req ->
                    ReauthDialog(
                        title = req.title,
                        subtitle = req.subtitle,
                        config = securityConfig,
                        biometricAvailable = biometricAvailable,
                        biometricPromptActive = biometricPromptActive,
                        onVerifyPin = vm::verifyPin,
                        onTriggerBiometric = { onVerified ->
                            if (biometricPromptActive) return@ReauthDialog
                            biometricPromptActive = true
                            BiometricHelper.showBiometricPrompt(
                                activity = this@MainActivity,
                                title = req.title,
                                subtitle = req.subtitle,
                                negativeButtonText = "Use PIN",
                                onSuccess = {
                                    biometricPromptActive = false
                                    vm.onBiometricUnlockSuccess()
                                    onVerified()
                                },
                                onErrorOrCancel = {
                                    biometricPromptActive = false
                                }
                            )
                        },
                        onVerified = {
                            val action = req.onAuthorized
                            pendingReauth = null
                            action()
                        },
                        onDismiss = { pendingReauth = null }
                    )
                }

                pendingDecodedBackup?.let { decoded ->
                    val snap = decoded.snapshot
                    AlertDialog(
                        onDismissRequest = { pendingDecodedBackup = null },
                        title = { Text("Restore backup?") },
                        text = {
                            Text(
                                "This will replace your current local records with:\n\n" +
                                    "• ${snap.transactions.size} transactions\n" +
                                    "• ${snap.people.size} contacts & ${snap.debts.size} lending/borrowing records\n" +
                                    "• ${snap.recurringRules.size} recurring rules\n" +
                                    "• ${snap.budgets.size} budgets"
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    val toRestore = decoded
                                    pendingDecodedBackup = null
                                    vm.restoreDecodedBackup(toRestore)
                                },
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Text("Restore")
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingDecodedBackup = null }) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}
