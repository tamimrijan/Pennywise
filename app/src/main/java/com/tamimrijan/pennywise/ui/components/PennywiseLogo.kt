package com.tamimrijan.pennywise.ui.components

import android.provider.Settings as AndroidSettings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tamimrijan.pennywise.R

/**
 * Checks Android's animator_duration_scale so custom animations respect reduced motion.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            AndroidSettings.Global.getFloat(
                context.contentResolver,
                AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
}

/**
 * Tracks whether the host lifecycle is currently RESUMED so continuous animations
 * pause automatically when the screen is backgrounded or inactive.
 */
@Composable
fun rememberIsLifecycleResumed(): Boolean {
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return resumed
}

/**
 * Single source of truth for the Pennywise brand emblem across Home Dashboard, Lock Screen,
 * About, and Onboarding. Uses the exact Logo 2 scalloped teal flower + mint rim + minted P coin
 * proportions and colors.
 *
 * When [animateFlower] is true (e.g., on the Home Dashboard hero card), the outer flower badge
 * rotates slowly and continuously while the inner minted-P emblem stays completely steady.
 * Automatically pauses when the screen is not RESUMED or when reduced motion is enabled.
 */
@Composable
fun PennywiseLogo(
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    animateFlower: Boolean = false,
    interactive: Boolean = false,
    onTap: (() -> Unit)? = null
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val isResumed = rememberIsLifecycleResumed()
    val shouldRotate = animateFlower && animationsEnabled && isResumed

    val flowerRotation: Float = if (shouldRotate) {
        val infinite = rememberInfiniteTransition(label = "pennywiseFlowerRotation")
        val angle by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 26_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "flowerAngle"
        )
        angle
    } else {
        0f
    }

    var tapPulse by remember { mutableIntStateOf(0) }
    val tapScale = remember { Animatable(1f) }
    val fastSpring = MaterialTheme.motionScheme.fastSpatialSpec<Float>()

    LaunchedEffect(tapPulse) {
        if (tapPulse == 0 || !animationsEnabled) return@LaunchedEffect
        tapScale.animateTo(1.08f, animationSpec = fastSpring)
        tapScale.animateTo(1.0f, animationSpec = fastSpring)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val baseModifier = modifier
        .size(size)
        .scale(tapScale.value)
        .semantics { contentDescription = "Pennywise logo" }

    Box(
        modifier = if (interactive) {
            baseModifier.clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                tapPulse++
                onTap?.invoke()
            }
        } else {
            baseModifier
        },
        contentAlignment = Alignment.Center
    ) {
        // Outer 6-sided scalloped flower emblem (rotates smoothly when animateFlower = true)
        Image(
            painter = painterResource(id = R.drawable.ic_pennywise_flower_outer),
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .scale(1.48f)
                .graphicsLayer { rotationZ = flowerRotation }
        )
        // Inner minted-P coin symbol (stays visually stable and aligned)
        Image(
            painter = painterResource(id = R.drawable.ic_pennywise_inner_symbol),
            contentDescription = null,
            modifier = Modifier
                .size(size)
                .scale(1.48f)
        )
    }
}
