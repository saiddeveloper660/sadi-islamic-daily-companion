package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 3D Glossy App Icon Style + Soft Shadow + Glassmorphism with sleek rotating edge-light shimmer.
 */
@Composable
fun StylishIconBox(
    icon: ImageVector,
    contentDescription: String?,
    accentColor: Color,
    sweepAngleDeg: Float,
    modifier: Modifier = Modifier,
    boxSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 14.dp
) {
    val surfaceBase = MaterialTheme.colorScheme.surface
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val shape = RoundedCornerShape(cornerRadius)
    val bodyBrush = remember(accentColor, surfaceBase, isDark) {
        val topGlossColor = lerp(accentColor, Color.White, if (isDark) 0.12f else 0.36f).copy(alpha = if (isDark) 0.26f else 0.22f)
        val midGlassColor = surfaceBase.copy(alpha = if (isDark) 0.44f else 0.56f)
        val bottomDepthColor = accentColor.copy(alpha = if (isDark) 0.18f else 0.12f)
        Brush.verticalGradient(colors = listOf(topGlossColor, midGlassColor, bottomDepthColor))
    }
    val glowBrush = remember(accentColor, isDark) {
        Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isDark) 0.30f else 0.20f),
                Color.Transparent
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(boxSize)
            .clip(shape)
            .background(bodyBrush)
            .drawWithCache {
                val cr = cornerRadius.toPx()
                val domeBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.18f else 0.48f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.54f
                )
                val edgeBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.40f else 0.62f),
                        accentColor.copy(alpha = if (isDark) 0.50f else 0.36f),
                        Color.Transparent
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                val strokeWidthPx = 1.1.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    drawRoundRect(brush = domeBrush, cornerRadius = CornerRadius(cr, cr))
                    drawRoundRect(
                        brush = edgeBrush,
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = strokeWidthPx)
                    )
                }
            }
    ) {
        // Soft jewel glow behind icon
        Box(
            modifier = Modifier
                .size(boxSize * 0.68f)
                .clip(CircleShape)
                .background(glowBrush)
        )
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (isDark) lerp(accentColor, Color.White, 0.22f) else accentColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun rememberEdgeLightSweepAngle(
    durationMillis: Int = 4200,
    animate: Boolean = false
): Float {
    if (!animate) return 38f
    val transition = rememberInfiniteTransition(label = "edge_light_sweep")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )
    return angle
}

/**
 * Prominent Golden Mark corner badge displayed for high-rated worshippers.
 */
@Composable
fun GoldenMarkBadge(
    label: String,
    ratingText: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "golden_badge_sweep")
    val sweepAngleState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Emerald900.copy(alpha = 0.88f),
        shadowElevation = 2.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .drawWithCache {
                val cr = 16.dp.toPx()
                val strokeWidthPx = 1.6.dp.toPx()
                val pivotOffset = Offset(size.width / 2f, size.height / 2f)
                val sweepBrush = Brush.sweepGradient(
                    colors = listOf(
                        GoldBase.copy(alpha = 0.3f),
                        GoldLight,
                        Color.White.copy(alpha = 0.95f),
                        GoldBase,
                        GoldBase.copy(alpha = 0.3f)
                    ),
                    center = pivotOffset
                )
                onDrawWithContent {
                    drawContent()
                    rotate(degrees = sweepAngleState.value, pivot = pivotOffset) {
                        drawRoundRect(
                            brush = sweepBrush,
                            cornerRadius = CornerRadius(cr, cr),
                            style = Stroke(width = strokeWidthPx)
                        )
                    }
                }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = label,
                tint = GoldLight,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "$label • $ratingText ★",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFFEF08A)
            )
        }
    }
}

/**
 * Celebratory golden animation overlay shown on launch for users with the highest worship ratings.
 */
@Composable
fun GoldenCelebrationOverlay(
    visible: Boolean,
    title: String,
    body: String,
    ratingText: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sparkleStarted by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            sparkleStarted = true
        }
    }

    val burstProgress by animateFloatAsState(
        targetValue = if (sparkleStarted) 1f else 0f,
        animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
        label = "golden_burst"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "golden_celebration_shimmer")
    val pulse by shimmerTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "golden_pulse"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.88f, animationSpec = tween(420)),
        exit = fadeOut(tween(500)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .clickable(onClick = onDismiss)
                .testTag("home_golden_celebration_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Animated radiating golden stars canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.44f
                val maxSpread = size.minDimension * 0.44f * burstProgress
                val sparkleCount = 14
                for (i in 0 until sparkleCount) {
                    val angle = (2.0 * PI * i) / sparkleCount + burstProgress * 0.55
                    val dist = maxSpread * (0.55f + (i % 3) * 0.2f)
                    val sx = cx + (dist * cos(angle)).toFloat()
                    val sy = cy + (dist * sin(angle)).toFloat()
                    val r = (4.dp.toPx() + (i % 3) * 2.dp.toPx()) * (1.15f - burstProgress * 0.25f)
                    val starPath = Path().apply {
                        moveTo(sx, sy - r)
                        lineTo(sx + r * 0.32f, sy - r * 0.32f)
                        lineTo(sx + r, sy)
                        lineTo(sx + r * 0.32f, sy + r * 0.32f)
                        lineTo(sx, sy + r)
                        lineTo(sx - r * 0.32f, sy + r * 0.32f)
                        lineTo(sx - r, sy)
                        lineTo(sx - r * 0.32f, sy - r * 0.32f)
                        close()
                    }
                    drawPath(
                        path = starPath,
                        color = if (i % 2 == 0) GoldLight.copy(alpha = 0.9f) else Color(0xFFFEF08A).copy(alpha = 0.85f)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(2.dp, GoldLight),
                colors = CardDefaults.cardColors(containerColor = Emerald900),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Emerald800, Emerald700, Emerald900)
                            )
                        )
                        .padding(22.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = GoldLight.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(GoldLight.copy(alpha = 0.4f), GoldBase.copy(alpha = 0.14f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = title,
                                tint = Color(0xFFFEF08A),
                                modifier = Modifier.size(40.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = GoldBase.copy(alpha = 0.25f),
                            border = BorderStroke(1.dp, GoldLight.copy(alpha = 0.7f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = GoldLight, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "$ratingText / 5.0",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFFEF08A)
                                )
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldLight, modifier = Modifier.size(14.dp))
                            }
                        }

                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD1FAE5),
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}
