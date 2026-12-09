package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldLight
import com.saiddeveloper660.sadi.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Multi-layered ambient backdrop behind transparent Scaffolds so glassmorphic surfaces
 * reveal soft atmospheric depth across Light and Dark modes without GPU blur overhead.
 */
@Composable
fun SadiAmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f

    val topGlow = scheme.primary.copy(alpha = if (isDark) 0.24f else 0.18f)
    val goldGlow = GoldBase.copy(alpha = if (isDark) 0.15f else 0.16f)
    val accentGlow = scheme.secondary.copy(alpha = if (isDark) 0.18f else 0.14f)
    val midGlow = lerp(scheme.primary, GoldBase, 0.42f).copy(alpha = if (isDark) 0.13f else 0.12f)
    val bgBrush = remember(scheme.background, scheme.primary, scheme.secondary, isDark) {
        val baseBgTop = if (isDark) scheme.background else lerp(scheme.background, scheme.primary, 0.08f)
        val baseBgMid = if (isDark) lerp(scheme.background, scheme.primary, 0.04f) else lerp(scheme.background, scheme.secondary, 0.06f)
        val baseBgBottom = if (isDark) lerp(scheme.background, scheme.primary, 0.10f) else lerp(scheme.background, scheme.primary, 0.11f)
        Brush.verticalGradient(colors = listOf(baseBgTop, baseBgMid, baseBgBottom))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawWithCache {
                val w = size.width.coerceAtLeast(1f)
                val h = size.height.coerceAtLeast(1f)
                val c1 = Offset(w * 0.22f, h * 0.12f)
                val r1 = w * 0.85f
                val b1 = Brush.radialGradient(colors = listOf(topGlow, Color.Transparent), center = c1, radius = r1)

                val c2 = Offset(w * 0.84f, h * 0.40f)
                val r2 = w * 0.72f
                val b2 = Brush.radialGradient(colors = listOf(goldGlow, Color.Transparent), center = c2, radius = r2)

                val c3 = Offset(w * 0.16f, h * 0.56f)
                val r3 = w * 0.60f
                val b3 = Brush.radialGradient(colors = listOf(midGlow, Color.Transparent), center = c3, radius = r3)

                val c4 = Offset(w * 0.35f, h * 0.86f)
                val r4 = w * 0.78f
                val b4 = Brush.radialGradient(colors = listOf(accentGlow, Color.Transparent), center = c4, radius = r4)

                onDrawBehind {
                    drawCircle(brush = b1, radius = r1, center = c1)
                    drawCircle(brush = b2, radius = r2, center = c2)
                    drawCircle(brush = b3, radius = r3, center = c3)
                    drawCircle(brush = b4, radius = r4, center = c4)
                }
            }
    ) {
        content()
    }
}

/**
 * Applies a frosted translucent glassmorphic surface with soft colored elevation shadow,
 * subtle top-inner gloss reflection, and luminous directional edge highlight.
 */
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(20.dp),
    tintColor: Color? = null,
    shadowElevation: Dp = 5.dp,
    borderWidth: Dp = 1.dp,
    glassAlpha: Float? = null,
    borderColor: Color? = null
): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f
    val base = tintColor ?: scheme.surface
    val alphaTop = glassAlpha ?: if (isDark) 0.74f else 0.86f
    val alphaBottom = (alphaTop - 0.14f).coerceAtLeast(0.46f)

    val fillBrush = remember(isDark, base, alphaTop, alphaBottom, scheme.primary) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    lerp(base, Color.White, 0.07f).copy(alpha = alphaTop),
                    base.copy(alpha = alphaBottom)
                )
            } else {
                listOf(
                    lerp(base, Color.White, 0.48f).copy(alpha = alphaTop),
                    lerp(base, scheme.primary, 0.04f).copy(alpha = alphaBottom)
                )
            }
        )
    }
    val resolvedBorderBrush = remember(isDark, borderColor, scheme.primary, scheme.outline) {
        when {
            borderColor == Color.Transparent -> null
            borderColor != null -> Brush.linearGradient(
                colors = listOf(borderColor, borderColor.copy(alpha = 0.55f))
            )
            isDark -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    scheme.primary.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.08f)
                )
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    scheme.primary.copy(alpha = 0.26f),
                    scheme.outline.copy(alpha = 0.34f)
                )
            )
        }
    }

    val shadowMod = if (shadowElevation > 0.dp) {
        this.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = scheme.primary.copy(alpha = if (isDark) 0.22f else 0.14f),
            spotColor = scheme.primary.copy(alpha = if (isDark) 0.28f else 0.18f)
        )
    } else {
        this
    }

    shadowMod
        .clip(shape)
        .background(fillBrush)
        .drawWithCache {
            val sheenBrush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.07f else 0.28f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.28f
            )
            val radiusPx = 20.dp.toPx().coerceAtMost(size.minDimension / 2f)
            val strokeWidthPx = borderWidth.toPx()
            onDrawWithContent {
                drawContent()
                drawRect(brush = sheenBrush)
                if (resolvedBorderBrush != null && borderWidth > 0.dp) {
                    drawRoundRect(
                        brush = resolvedBorderBrush,
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = strokeWidthPx)
                    )
                }
            }
        }
}

/**
 * Drop-in glassmorphic container card with soft shadow, content-color propagation,
 * and optional tactile ripple click.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tintColor: Color? = null,
    shadowElevation: Dp = 5.dp,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val resolvedContentColor = if (tintColor == scheme.primaryContainer) {
        scheme.onPrimaryContainer
    } else {
        scheme.onSurface
    }
    val clickableMod = if (onClick != null) {
        Modifier
            .bounceClick(scaleDown = 0.985f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(),
                role = Role.Button,
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .glassSurface(
                shape = shape,
                tintColor = tintColor,
                shadowElevation = shadowElevation,
                borderColor = borderColor
            )
            .then(clickableMod)
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
            content()
        }
    }
}

/**
 * Visually striking 3D Glossy CTA Button with soft colored shadow, multi-stop gradient body,
 * upper glossy dome reflection, bright top specular rim, ripple & tactile spring bounce.
 */
@Composable
fun GlossyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val actualContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.42f)
    val actualContent = if (enabled) contentColor else contentColor.copy(alpha = 0.65f)
    val bodyBrush = remember(actualContainer) {
        val topColor = lerp(actualContainer, Color.White, 0.20f)
        val bottomColor = lerp(actualContainer, Color.Black, 0.18f)
        Brush.verticalGradient(colors = listOf(topColor, actualContainer, bottomColor))
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(if (enabled) Modifier.bounceClick(scaleDown = 0.95f) else Modifier)
            .shadow(
                elevation = if (enabled) 8.dp else 0.dp,
                shape = shape,
                ambientColor = actualContainer.copy(alpha = 0.35f),
                spotColor = actualContainer.copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(bodyBrush)
            .drawWithCache {
                val domeBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.36f else 0.14f),
                        Color.White.copy(alpha = 0.04f)
                    ),
                    startY = 0f,
                    endY = size.height * 0.52f
                )
                val rimBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.62f else 0.25f),
                        Color.Transparent
                    )
                )
                val domeSize = Size(size.width, size.height * 0.52f)
                val cr = 14.dp.toPx().coerceAtMost(size.minDimension / 2f)
                val strokeW = 1.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = domeBrush, size = domeSize)
                    drawRoundRect(
                        brush = rimBrush,
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = strokeW)
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = Color.White),
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides actualContent) {
            ProvideTextStyle(
                value = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = content
                )
            }
        }
    }
}

/**
 * Translucent glass-glossy secondary/tonal button for secondary actions.
 */
@Composable
fun GlossyTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    tintColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val bodyBrush = remember(tintColor, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(tintColor, Color.White, if (isDark) 0.08f else 0.38f).copy(alpha = 0.82f),
                tintColor.copy(alpha = 0.65f)
            )
        )
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(if (enabled) Modifier.bounceClick(scaleDown = 0.95f) else Modifier)
            .shadow(
                elevation = if (enabled) 4.dp else 0.dp,
                shape = shape,
                ambientColor = contentColor.copy(alpha = 0.16f),
                spotColor = contentColor.copy(alpha = 0.20f)
            )
            .clip(shape)
            .background(bodyBrush)
            .drawWithCache {
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.10f else 0.30f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f
                )
                val rimBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.28f else 0.80f),
                        contentColor.copy(alpha = 0.35f)
                    )
                )
                val domeSize = Size(size.width, size.height * 0.45f)
                val cr = 14.dp.toPx().coerceAtMost(size.minDimension / 2f)
                val strokeW = 1.dp.toPx()
                onDrawWithContent {
                    drawContent()
                    drawRect(brush = sheenBrush, size = domeSize)
                    drawRoundRect(
                        brush = rimBrush,
                        cornerRadius = CornerRadius(cr, cr),
                        style = Stroke(width = strokeW)
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = onClick
            )
            .padding(contentPadding)
    ) {
        val finalContent = if (enabled) contentColor else contentColor.copy(alpha = 0.45f)
        CompositionLocalProvider(LocalContentColor provides finalContent) {
            ProvideTextStyle(
                value = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = content
                )
            }
        }
    }
}

/**
 * Elegant non-blocking launch animation overlay featuring the 3D glossy Sadi icon,
 * soft luminous radial aura, and smooth scale/fade entrance that auto-dismisses cleanly.
 */
@Composable
fun SadiLaunchSplashOverlay(
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f

    var visible by remember { mutableStateOf(true) }
    val logoScale = remember { Animatable(0.70f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.65f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 220))
        }
        launch {
            ringScale.animateTo(1.36f, animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
        delay(320L)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(90)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 1.06f, animationSpec = tween(180)),
        modifier = modifier
    ) {
        // Non-blocking overlay (no clickable/pointerInput) so user taps and UI tests are never obstructed
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            scheme.primaryContainer.copy(alpha = if (isDark) 0.94f else 0.96f),
                            scheme.background.copy(alpha = 0.98f)
                        )
                    )
                )
                .testTag("sadi_launch_animation_overlay")
        ) {
            // Expanding golden/emerald aura ring
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = ringScale.value
                        scaleY = ringScale.value
                        alpha = ((1.4f - ringScale.value) * 1.1f).coerceIn(0f, 0.45f)
                    }
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(GoldLight.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                    }
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha.value
                }
            ) {
                // 3D Glossy Launcher Art Container with Soft Shadow
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = GoldBase.copy(alpha = 0.40f),
                            spotColor = scheme.primary.copy(alpha = 0.45f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .drawWithContent {
                            drawContent()
                            // Glossy top dome highlight
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.36f),
                                        Color.Transparent
                                    ),
                                    startY = 0f,
                                    endY = size.height * 0.45f
                                )
                            )
                            val cr = 28.dp.toPx()
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.85f),
                                        GoldLight.copy(alpha = 0.55f)
                                    )
                                ),
                                cornerRadius = CornerRadius(cr, cr),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_sadi_launcher_art),
                        contentDescription = strings.brandName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = scheme.surface.copy(alpha = 0.72f),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = strings.brandName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = scheme.primary
                        )
                        Text(
                            text = strings.appInfoSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
