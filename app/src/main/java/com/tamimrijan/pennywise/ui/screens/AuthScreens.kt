package com.tamimrijan.pennywise.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tamimrijan.pennywise.domain.PinVerifyOutcome
import com.tamimrijan.pennywise.domain.SecurityConfig
import com.tamimrijan.pennywise.domain.SecurityEngine
import com.tamimrijan.pennywise.ui.components.PennywiseLogo
import com.tamimrijan.pennywise.ui.components.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class UnlockMethod {
    PIN,
    FINGERPRINT
}

/**
 * Unified, Material 3 Expressive authentication success transition (~1050 ms) shared by both
 * 4-digit PIN verification and Fingerprint unlock:
 * 1. Morphs the auth icon (Fingerprint or PIN) into a mint-green checkmark with spring motion.
 * 2. Expands a subtle Pennywise mint/teal circular ripple.
 * 3. Fades in "Welcome back" before transitioning smoothly into the Home Dashboard.
 * Respects Android reduced motion by finishing immediately with a clean fade.
 */
@Composable
fun AuthSuccessScreen(
    method: UnlockMethod,
    onComplete: () -> Unit
) {
    val animationsEnabled = rememberAnimationsEnabled()
    var showCheckmark by remember { mutableStateOf(false) }
    val badgeScale = remember { Animatable(0.88f) }
    val rippleProgress = remember { Animatable(0f) }
    val welcomeAlpha = remember { Animatable(0f) }
    val welcomeOffsetY = remember { Animatable(12f) }

    LaunchedEffect(Unit) {
        if (!animationsEnabled) {
            showCheckmark = true
            welcomeAlpha.snapTo(1f)
            welcomeOffsetY.snapTo(0f)
            delay(180L)
            onComplete()
            return@LaunchedEffect
        }

        // Phase 1: Morph auth indicator into mint-green checkmark with soft spring
        delay(80L)
        showCheckmark = true
        launch {
            badgeScale.animateTo(
                targetValue = 1.05f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }

        // Phase 2: Subtle expanding mint & deep-teal ripple
        launch {
            delay(90L)
            rippleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }

        // Phase 3: Gentle "Welcome back" fade + slide
        launch {
            delay(200L)
            launch {
                welcomeAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
                )
            }
            launch {
                welcomeOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }

        // Hold calmly, then hand off smoothly to Home Dashboard (~1050 ms total)
        delay(970L)
        onComplete()
    }

    val mintBrand = Color(0xFF82D5CE)
    val deepTealBrand = Color(0xFF006A65)
    val p = rippleProgress.value

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                PennywiseLogo(size = 56.dp)
                Spacer(Modifier.height(32.dp))

                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle expanding mint & dark teal ripple
                    if (p > 0f && p < 1f) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val maxRadius = size.minDimension * 0.5f
                            val outerRadius = maxRadius * (0.48f + 0.52f * p)
                            val innerRadius = maxRadius * (0.42f + 0.44f * p)
                            val outerAlpha = (1f - p) * 0.28f
                            val innerAlpha = (1f - p) * 0.20f

                            drawCircle(
                                color = deepTealBrand.copy(alpha = innerAlpha),
                                radius = innerRadius
                            )
                            drawCircle(
                                color = mintBrand.copy(alpha = outerAlpha),
                                radius = outerRadius,
                                style = Stroke(width = 3.dp.toPx() * (1f - p * 0.5f))
                            )
                        }
                    }

                    // Transforming badge: Auth icon -> Mint-green checkmark
                    val badgeBg by animateColorAsState(
                        targetValue = if (showCheckmark) deepTealBrand else MaterialTheme.colorScheme.surfaceContainerHigh,
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                        label = "authSuccessBadgeBg"
                    )
                    Surface(
                        modifier = Modifier
                            .size(84.dp)
                            .scale(badgeScale.value),
                        shape = CircleShape,
                        color = badgeBg,
                        border = BorderStroke(
                            width = 2.dp,
                            color = if (showCheckmark) mintBrand.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = showCheckmark,
                                transitionSpec = {
                                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.65f, animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))) togetherWith
                                        (fadeOut(tween(130)) + scaleOut(targetScale = 0.72f, animationSpec = tween(130)))
                                },
                                label = "authIconToCheckmark"
                            ) { verified ->
                                if (verified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Unlocked",
                                        tint = mintBrand,
                                        modifier = Modifier.size(44.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (method == UnlockMethod.FINGERPRINT) {
                                            Icons.Rounded.Fingerprint
                                        } else {
                                            Icons.Rounded.Pin
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Welcome back",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .alpha(welcomeAlpha.value)
                        .offset { IntOffset(0, welcomeOffsetY.value.roundToInt()) }
                )
            }
        }
    }
}

enum class PinSetupMode {
    FIRST_TIME,
    CHANGE_PIN,
    RECOVERY_RESET
}

@Composable
fun PinSetupScreen(
    mode: PinSetupMode,
    biometricAvailable: Boolean,
    onVerifyBiometricEnrollment: ((Boolean) -> Unit) -> Unit,
    onComplete: (pin: String, enableBiometric: Boolean) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    var step by remember { mutableIntStateOf(0) } // 0 = create, 1 = confirm, 2 = fingerprint
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var enrollingBiometric by remember { mutableStateOf(false) }

    val activePin = if (step == 0) firstPin else confirmPin

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step > 0) {
                        IconButton(onClick = {
                            errorText = null
                            if (step == 1) {
                                confirmPin = ""
                                step = 0
                            } else if (step == 2) {
                                step = 1
                                confirmPin = ""
                            }
                        }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    } else if (onCancel != null) {
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    val stepTotal = if (biometricAvailable) 3 else 2
                    Text(
                        text = "Step ${step + 1} of $stepTotal",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(48.dp))
                }

                Spacer(Modifier.height(16.dp))

                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "pin_setup_step"
                ) { currentStep ->
                    if (currentStep == 2) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(88.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Fingerprint,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(46.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(22.dp))
                            Text(
                                text = "Enable fingerprint unlock",
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "You can unlock Pennywise with your fingerprint anytime from the unlock screen, or use your 4-digit PIN.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (errorText != null) {
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = errorText!!,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                            Spacer(Modifier.height(36.dp))
                            Button(
                                onClick = {
                                    if (!enrollingBiometric) {
                                        enrollingBiometric = true
                                        errorText = null
                                        onVerifyBiometricEnrollment { verified ->
                                            enrollingBiometric = false
                                            if (verified) {
                                                onComplete(firstPin, true)
                                            } else {
                                                errorText = "Fingerprint wasn't verified. Try again or skip for now."
                                            }
                                        }
                                    }
                                },
                                enabled = !enrollingBiometric,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shapes = ButtonDefaults.shapes()
                            ) {
                                Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Enable fingerprint")
                            }
                            Spacer(Modifier.height(10.dp))
                            TextButton(
                                onClick = { onComplete(firstPin, false) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Skip for now")
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PennywiseLogo(size = 56.dp)
                            Spacer(Modifier.height(18.dp))
                            val heading = when {
                                currentStep == 1 -> "Confirm your PIN"
                                mode == PinSetupMode.CHANGE_PIN -> "Create a new 4-digit PIN"
                                mode == PinSetupMode.RECOVERY_RESET -> "Set a new 4-digit PIN"
                                else -> "Create your 4-digit PIN"
                            }
                            val subtitle = when {
                                currentStep == 1 -> "Enter the same 4 digits again"
                                mode == PinSetupMode.RECOVERY_RESET -> "Your financial records are safe. Pick a new 4-digit PIN."
                                else -> "Separate from your phone screen lock"
                            }
                            Text(
                                text = heading,
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(28.dp))

                            PinDotsRow(
                                totalDigits = SecurityEngine.PIN_LENGTH,
                                filledCount = activePin.length,
                                isError = errorText != null,
                                shakeTrigger = shakeTrigger
                            )

                            Spacer(Modifier.height(16.dp))
                            Box(
                                modifier = Modifier.height(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (errorText != null) {
                                    Text(
                                        text = errorText!!,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            Spacer(Modifier.height(20.dp))

                            PinKeypad(
                                enabled = true,
                                onDigit = { digit ->
                                    errorText = null
                                    if (currentStep == 0 && firstPin.length < SecurityEngine.PIN_LENGTH) {
                                        firstPin += digit
                                        if (firstPin.length == SecurityEngine.PIN_LENGTH) {
                                            confirmPin = ""
                                            step = 1
                                        }
                                    } else if (currentStep == 1 && confirmPin.length < SecurityEngine.PIN_LENGTH) {
                                        confirmPin += digit
                                        if (confirmPin.length == SecurityEngine.PIN_LENGTH) {
                                            if (confirmPin == firstPin) {
                                                if (biometricAvailable) {
                                                    step = 2
                                                } else {
                                                    onComplete(firstPin, false)
                                                }
                                            } else {
                                                errorText = "PINs didn't match. Try again."
                                                confirmPin = ""
                                                shakeTrigger++
                                            }
                                        }
                                    }
                                },
                                onBackspace = {
                                    errorText = null
                                    if (currentStep == 0 && firstPin.isNotEmpty()) {
                                        firstPin = firstPin.dropLast(1)
                                    } else if (currentStep == 1 && confirmPin.isNotEmpty()) {
                                        confirmPin = confirmPin.dropLast(1)
                                    }
                                },
                                onClear = {
                                    errorText = null
                                    if (currentStep == 0) firstPin = "" else confirmPin = ""
                                }
                            )
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LockScreen(
    config: SecurityConfig,
    biometricAvailable: Boolean,
    biometricPromptActive: Boolean,
    deviceCredentialAvailable: Boolean,
    biometricErrorMessage: String?,
    onVerifyPin: (String) -> PinVerifyOutcome,
    onTriggerBiometric: () -> Unit,
    onStartForgotPinRecovery: () -> Unit,
    onOpenDeviceSecuritySettings: () -> Unit,
    onUnlocked: () -> Unit
) {
    val expectedLength = config.pinLength
    var pin by remember(expectedLength) { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val remainingLockout = SecurityEngine.remainingLockoutSeconds(config.lockoutUntilMillis, nowMillis)
    val isLockedOut = remainingLockout > 0L

    LaunchedEffect(config.lockoutUntilMillis) {
        while (true) {
            val now = System.currentTimeMillis()
            nowMillis = now
            if (SecurityEngine.remainingLockoutSeconds(config.lockoutUntilMillis, now) <= 0L) {
                break
            }
            delay(500L)
        }
    }

    val canUseBiometric = config.biometricEnabled && biometricAvailable

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PennywiseLogo(size = 64.dp)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Enter your PIN",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                if (expectedLength != SecurityEngine.PIN_LENGTH) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Enter your previous $expectedLength-digit PIN to switch to 4 digits",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(Modifier.height(26.dp))

                PinDotsRow(
                    totalDigits = expectedLength,
                    filledCount = pin.length,
                    isError = errorText != null || isLockedOut,
                    shakeTrigger = shakeTrigger
                )

                Spacer(Modifier.height(16.dp))

                Box(
                    modifier = Modifier.height(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLockedOut -> {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = "Too many wrong PINs. Wait ${formatCooldown(remainingLockout)}.",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                        errorText != null -> {
                            Text(
                                text = errorText!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                        }
                        biometricErrorMessage != null -> {
                            Text(
                                text = biometricErrorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                PinKeypad(
                    enabled = !isLockedOut && !biometricPromptActive,
                    onDigit = { digit ->
                        if (isLockedOut || biometricPromptActive || pin.length >= expectedLength) return@PinKeypad
                        errorText = null
                        val next = pin + digit
                        pin = next
                        if (next.length == expectedLength) {
                            when (val outcome = onVerifyPin(next)) {
                                PinVerifyOutcome.Success -> {
                                    pin = ""
                                    onUnlocked()
                                }
                                is PinVerifyOutcome.LockedOut -> {
                                    pin = ""
                                    nowMillis = System.currentTimeMillis()
                                    shakeTrigger++
                                }
                                is PinVerifyOutcome.Incorrect -> {
                                    pin = ""
                                    nowMillis = System.currentTimeMillis()
                                    shakeTrigger++
                                    errorText = if (outcome.lockoutSeconds > 0L) {
                                        "Incorrect PIN. Try again in ${formatCooldown(outcome.lockoutSeconds)}."
                                    } else {
                                        "Incorrect PIN. Try again."
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (pin.isNotEmpty()) {
                            pin = pin.dropLast(1)
                            errorText = null
                        }
                    },
                    onClear = {
                        pin = ""
                        errorText = null
                    }
                )

                // Dedicated Fingerprint Button completely separate from the numeric keypad
                if (canUseBiometric) {
                    Spacer(Modifier.height(24.dp))
                    FilledTonalButton(
                        onClick = {
                            errorText = null
                            onTriggerBiometric()
                        },
                        enabled = !biometricPromptActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Unlock with Fingerprint",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                TextButton(
                    onClick = { showForgotDialog = true },
                    enabled = !biometricPromptActive
                ) {
                    Text("Forgot PIN?")
                }
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            icon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
            title = { Text("Reset Pennywise PIN") },
            text = {
                if (deviceCredentialAvailable) {
                    Text(
                        "Verify your phone's screen lock (PIN, pattern, or password) to set a new 4-digit Pennywise PIN. All your financial records will stay intact.\n\n" +
                            "Note: anyone who knows your phone's screen lock can reset your Pennywise PIN using this option."
                    )
                } else {
                    Text(
                        "PIN recovery uses your phone's screen lock so your data stays protected. " +
                            "No screen lock is currently set on this device.\n\n" +
                            "Set up a phone PIN, pattern, or password in Android Security Settings, then return here to reset your Pennywise PIN."
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotDialog = false
                        if (deviceCredentialAvailable) {
                            onStartForgotPinRecovery()
                        } else {
                            onOpenDeviceSecuritySettings()
                        }
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(if (deviceCredentialAvailable) "Verify phone lock" else "Security Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ReauthDialog(
    title: String,
    subtitle: String,
    config: SecurityConfig,
    biometricAvailable: Boolean,
    biometricPromptActive: Boolean,
    onVerifyPin: (String) -> PinVerifyOutcome,
    onTriggerBiometric: (onVerified: () -> Unit) -> Unit,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    val expectedLength = config.pinLength
    var pin by remember(expectedLength) { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val remainingLockout = SecurityEngine.remainingLockoutSeconds(config.lockoutUntilMillis, nowMillis)
    val isLockedOut = remainingLockout > 0L
    val canUseBiometric = config.biometricEnabled && biometricAvailable

    LaunchedEffect(config.lockoutUntilMillis) {
        while (true) {
            val now = System.currentTimeMillis()
            nowMillis = now
            if (SecurityEngine.remainingLockoutSeconds(config.lockoutUntilMillis, now) <= 0L) break
            delay(500L)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(20.dp))

                PinDotsRow(
                    totalDigits = expectedLength,
                    filledCount = pin.length,
                    isError = errorText != null || isLockedOut,
                    shakeTrigger = shakeTrigger
                )

                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier.height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLockedOut -> Text(
                            text = "Locked for ${formatCooldown(remainingLockout)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        errorText != null -> Text(
                            text = errorText!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))

                PinKeypad(
                    enabled = !isLockedOut && !biometricPromptActive,
                    keySize = 62.dp,
                    onDigit = { digit ->
                        if (isLockedOut || biometricPromptActive || pin.length >= expectedLength) return@PinKeypad
                        errorText = null
                        val next = pin + digit
                        pin = next
                        if (next.length == expectedLength) {
                            when (val outcome = onVerifyPin(next)) {
                                PinVerifyOutcome.Success -> {
                                    pin = ""
                                    onVerified()
                                }
                                is PinVerifyOutcome.LockedOut -> {
                                    pin = ""
                                    nowMillis = System.currentTimeMillis()
                                    shakeTrigger++
                                }
                                is PinVerifyOutcome.Incorrect -> {
                                    pin = ""
                                    nowMillis = System.currentTimeMillis()
                                    shakeTrigger++
                                    errorText = if (outcome.lockoutSeconds > 0L) {
                                        "Wrong PIN. Wait ${formatCooldown(outcome.lockoutSeconds)}."
                                    } else {
                                        "Incorrect PIN"
                                    }
                                }
                            }
                        }
                    },
                    onBackspace = {
                        if (pin.isNotEmpty()) {
                            pin = pin.dropLast(1)
                            errorText = null
                        }
                    },
                    onClear = {
                        pin = ""
                        errorText = null
                    }
                )

                if (canUseBiometric) {
                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(
                        onClick = { onTriggerBiometric(onVerified) },
                        enabled = !biometricPromptActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unlock with Fingerprint")
                    }
                }
            }
        }
    }
}

@Composable
private fun PinDotsRow(
    totalDigits: Int,
    filledCount: Int,
    isError: Boolean,
    shakeTrigger: Int
) {
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            listOf(-16f, 16f, -10f, 10f, -5f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(38))
            }
        }
    }

    Row(
        modifier = Modifier.offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(totalDigits) { index ->
            val filled = index < filledCount
            val scale by animateFloatAsState(
                targetValue = if (filled) 1.16f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "pin_dot_scale"
            )
            val fillColor by animateColorAsState(
                targetValue = when {
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surfaceContainerHighest
                },
                animationSpec = tween(140),
                label = "pin_dot_color"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    isError -> MaterialTheme.colorScheme.error
                    filled -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                animationSpec = tween(140),
                label = "pin_dot_border"
            )
            Surface(
                modifier = Modifier
                    .size(18.dp)
                    .scale(scale),
                shape = CircleShape,
                color = fillColor,
                border = BorderStroke(1.5.dp, borderColor)
            ) {}
        }
    }
}

@Composable
private fun PinKeypad(
    enabled: Boolean,
    keySize: Dp = 74.dp,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9')
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { digit ->
                    KeypadButton(
                        size = keySize,
                        enabled = enabled,
                        contentDescription = "Digit $digit",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigit(digit)
                        }
                    ) {
                        Text(
                            text = digit.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        // Bottom row: Clear, 0, Backspace
        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KeypadButton(
                size = keySize,
                enabled = enabled,
                subtle = true,
                contentDescription = "Clear PIN",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClear()
                }
            ) {
                Text(
                    text = "C",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            KeypadButton(
                size = keySize,
                enabled = enabled,
                contentDescription = "Digit 0",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigit('0')
                }
            ) {
                Text(
                    text = "0",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            KeypadButton(
                size = keySize,
                enabled = enabled,
                subtle = true,
                contentDescription = "Delete digit",
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackspace()
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun KeypadButton(
    size: Dp,
    enabled: Boolean,
    subtle: Boolean = false,
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "keypad_scale"
    )
    val bgColor = if (subtle) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    Surface(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        shape = CircleShape,
        color = if (enabled) bgColor else bgColor.copy(alpha = 0.45f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

private fun formatCooldown(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
}
