package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch

/**
 * Adds a subtle, tactile spring bounce animation when the user presses and releases a button or card.
 */
fun Modifier.bounceClick(
    scaleDown: Float = 0.95f,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    val scale = remember { Animatable(1f) }

    val pointerMod = this.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitFirstDown(requireUnconsumed = false)
                coroutineScope.launch {
                    scale.animateTo(scaleDown, animationSpec = tween(durationMillis = 55))
                }
                val up = waitForUpOrCancellation()
                coroutineScope.launch {
                    scale.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = 0.55f,
                            stiffness = 850f
                        )
                    )
                }
                if (up != null && onClick != null) {
                    onClick()
                }
            }
        }
    }

    pointerMod.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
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
