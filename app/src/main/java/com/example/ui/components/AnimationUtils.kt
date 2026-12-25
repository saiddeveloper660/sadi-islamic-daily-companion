package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Scroll-safe tactile spring bounce driven by an existing [InteractionSource]
 * (automatically respects scrollable container touch-slop so LazyColumn scrolling stays lag-free).
 */
fun Modifier.bounceOnPress(
    interactionSource: InteractionSource,
    scaleDown: Float = 0.96f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = 950f
        ),
        label = "press_bounce_scale"
    )
    this.graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Adds a subtle, tactile spring bounce animation when the user taps a standalone interactive element.
 */
fun Modifier.bounceClick(
    scaleDown: Float = 0.95f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val coroutineScope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }

    val pointerMod = this.pointerInput(onClick) {
        awaitPointerEventScope {
            while (true) {
                awaitFirstDown(requireUnconsumed = false)
                val quickUp = withTimeoutOrNull(42L) {
                    waitForUpOrCancellation()
                }
                if (quickUp != null) {
                    coroutineScope.launch {
                        scale.animateTo(scaleDown, animationSpec = tween(durationMillis = 45))
                        scale.animateTo(
                            1f,
                            animationSpec = spring(
                                dampingRatio = 0.56f,
                                stiffness = 920f
                            )
                        )
                    }
                    if (onClick != null) {
                        onClick()
                    }
                } else {
                    coroutineScope.launch {
                        scale.animateTo(scaleDown, animationSpec = tween(durationMillis = 55))
                    }
                    val up = waitForUpOrCancellation()
                    coroutineScope.launch {
                        scale.animateTo(
                            1f,
                            animationSpec = spring(
                                dampingRatio = 0.56f,
                                stiffness = 920f
                            )
                        )
                    }
                    if (up != null && onClick != null) {
                        onClick()
                    }
                }
            }
        }
    }

    pointerMod.graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}

/**
 * Infinite gentle breathing pulse for celebration banners or highlighted badges.
 */
@Composable
fun rememberBreathingScale(minScale: Float = 0.98f, maxScale: Float = 1.02f): Float {
    val infiniteTransition = rememberInfiniteTransition(label = "breathing_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = minScale,
        targetValue = maxScale,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    return scale
}
