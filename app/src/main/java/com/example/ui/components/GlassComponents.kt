package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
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
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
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
 * Multi-layered iOS-inspired atmospheric backdrop behind transparent Scaffolds.
 * Uses a static GPU-blurred color mesh on Android 12+ (cached once in a RenderNode so
 * LazyColumn scrolling stays silky-smooth at full frame rate) with a radial-gradient
 * fallback on older devices.
 */
@Composable
fun SadiAmbientGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f

    val topGlow = scheme.primary.copy(alpha = if (isDark) 0.30f else 0.22f)
    val goldGlow = GoldBase.copy(alpha = if (isDark) 0.20f else 0.20f)
    val accentGlow = scheme.secondary.copy(alpha = if (isDark) 0.24f else 0.18f)
    val midGlow = lerp(scheme.primary, GoldBase, 0.42f).copy(alpha = if (isDark) 0.17f else 0.15f)
    val bgBrush = remember(scheme.background, scheme.primary, scheme.secondary, isDark) {
        val baseBgTop = if (isDark) scheme.background else lerp(scheme.background, scheme.primary, 0.09f)
        val baseBgMid = if (isDark) lerp(scheme.background, scheme.primary, 0.05f) else lerp(scheme.background, scheme.secondary, 0.07f)
        val baseBgBottom = if (isDark) lerp(scheme.background, scheme.primary, 0.12f) else lerp(scheme.background, scheme.primary, 0.13f)
        Brush.verticalGradient(colors = listOf(baseBgTop, baseBgMid, baseBgBottom))
    }

    val staticBlurModifier = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(26.dp, BlurredEdgeTreatment.Rectangle)
        } else {
            Modifier
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        // Static atmospheric color mesh layer (cached by RenderNode; zero scroll overhead)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(staticBlurModifier)
                .drawWithCache {
                    val w = size.width.coerceAtLeast(1f)
                    val h = size.height.coerceAtLeast(1f)
                    val c1 = Offset(w * 0.20f, h * 0.11f)
                    val r1 = w * 0.78f
                    val b1 = Brush.radialGradient(colors = listOf(topGlow, Color.Transparent), center = c1, radius = r1)

                    val c2 = Offset(w * 0.85f, h * 0.36f)
                    val r2 = w * 0.68f
                    val b2 = Brush.radialGradient(colors = listOf(goldGlow, Color.Transparent), center = c2, radius = r2)

                    val c3 = Offset(w * 0.15f, h * 0.58f)
                    val r3 = w * 0.58f
                    val b3 = Brush.radialGradient(colors = listOf(midGlow, Color.Transparent), center = c3, radius = r3)

                    val c4 = Offset(w * 0.42f, h * 0.88f)
                    val r4 = w * 0.76f
                    val b4 = Brush.radialGradient(colors = listOf(accentGlow, Color.Transparent), center = c4, radius = r4)

                    onDrawBehind {
                        drawCircle(brush = b1, radius = r1, center = c1)
                        drawCircle(brush = b2, radius = r2, center = c2)
                        drawCircle(brush = b3, radius = r3, center = c3)
                        drawCircle(brush = b4, radius = r4, center = c4)
                    }
                }
        )
        content()
    }
}

/**
 * Applies an iPhone-inspired translucent frosted glass surface with luminous top specular reflection,
 * soft milky depth, and directional glass edge rim.
 * Avoids heavy per-card RenderNode drop shadows inside scrolling lists to maintain 60/120fps smoothness.
 */
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(22.dp),
    tintColor: Color? = null,
    shadowElevation: Dp = 0.dp,
    borderWidth: Dp = 1.dp,
    glassAlpha: Float? = null,
    borderColor: Color? = null,
    cornerRadiusDp: Dp = 22.dp
): Modifier = composed {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f
    val base = tintColor ?: scheme.surface
    val alphaTop = glassAlpha ?: if (isDark) 0.64f else 0.78f
    val alphaBottom = (alphaTop - 0.14f).coerceAtLeast(0.42f)

    val fillBrush = remember(isDark, base, alphaTop, alphaBottom, scheme.primary) {
        Brush.linearGradient(
            colors = if (isDark) {
                listOf(
                    lerp(base, Color.White, 0.10f).copy(alpha = alphaTop),
                    base.copy(alpha = alphaBottom)
                )
            } else {
                listOf(
                    lerp(base, Color.White, 0.58f).copy(alpha = alphaTop),
                    lerp(base, scheme.primary, 0.05f).copy(alpha = alphaBottom)
                )
            }
        )
    }
    val resolvedBorderBrush = remember(isDark, borderColor, scheme.primary, scheme.outline) {
        when {
            borderColor == Color.Transparent -> null
            borderColor != null -> Brush.linearGradient(
                colors = listOf(borderColor.copy(alpha = 0.92f), borderColor.copy(alpha = 0.45f))
            )
            isDark -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.30f),
                    scheme.primary.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
            else -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    scheme.primary.copy(alpha = 0.22f),
                    scheme.outline.copy(alpha = 0.26f)
                )
            )
        }
    }

    val shadowMod = if (shadowElevation > 0.dp) {
        this.shadow(
            elevation = shadowElevation,
            shape = shape,
            ambientColor = scheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f),
            spotColor = scheme.primary.copy(alpha = if (isDark) 0.24f else 0.16f)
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
                    Color.White.copy(alpha = if (isDark) 0.10f else 0.34f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.32f
            )
            val radiusPx = cornerRadiusDp.toPx().coerceAtMost(size.minDimension / 2f)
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
 * Drop-in frosted glass container card with content-color propagation and scroll-safe bounce click.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tintColor: Color? = null,
    shadowElevation: Dp = 0.dp,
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
        val interactionSource = remember { MutableInteractionSource() }
        Modifier
            .bounceOnPress(interactionSource = interactionSource, scaleDown = 0.985f)
            .clickable(
                interactionSource = interactionSource,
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
 * upper glossy dome reflection, bright top specular rim, ripple & scroll-safe tactile spring bounce.
 */
@Composable
fun GlossyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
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
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(if (enabled) Modifier.bounceOnPress(interactionSource, scaleDown = 0.95f) else Modifier)
            .shadow(
                elevation = if (enabled) 6.dp else 0.dp,
                shape = shape,
                ambientColor = actualContainer.copy(alpha = 0.30f),
                spotColor = actualContainer.copy(alpha = 0.42f)
            )
            .clip(shape)
            .background(bodyBrush)
            .drawWithCache {
                val domeBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.38f else 0.14f),
                        Color.White.copy(alpha = 0.04f)
                    ),
                    startY = 0f,
                    endY = size.height * 0.52f
                )
                val rimBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (enabled) 0.65f else 0.25f),
                        Color.Transparent
                    )
                )
                val domeSize = Size(size.width, size.height * 0.52f)
                val cr = 16.dp.toPx().coerceAtMost(size.minDimension / 2f)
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
                interactionSource = interactionSource,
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
    shape: Shape = RoundedCornerShape(16.dp),
    tintColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.3f
    val bodyBrush = remember(tintColor, isDark) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(tintColor, Color.White, if (isDark) 0.10f else 0.42f).copy(alpha = 0.78f),
                tintColor.copy(alpha = 0.58f)
            )
        )
    }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(if (enabled) Modifier.bounceOnPress(interactionSource, scaleDown = 0.95f) else Modifier)
            .clip(shape)
            .background(bodyBrush)
            .drawWithCache {
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.12f else 0.32f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.45f
                )
                val rimBrush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.32f else 0.85f),
                        contentColor.copy(alpha = 0.32f)
                    )
                )
                val domeSize = Size(size.width, size.height * 0.45f)
                val cr = 16.dp.toPx().coerceAtMost(size.minDimension / 2f)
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
                interactionSource = interactionSource,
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
 * Snappy non-blocking launch animation overlay featuring the 3D glossy Sadi icon
 * and soft luminous radial aura that settles quickly for immediate responsiveness.
 */
@Composable
fun SadiLaunchSplashOverlay(
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.3f

    var visible by remember { mutableStateOf(true) }
    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.72f) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(durationMillis = 150))
        }
        launch {
            ringScale.animateTo(1.30f, animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
        }
        delay(190L)
        visible = false
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(70)),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 1.05f, animationSpec = tween(150)),
        modifier = modifier
    ) {
        // Non-blocking overlay so user taps and UI tests are never obstructed
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            scheme.primaryContainer.copy(alpha = if (isDark) 0.90f else 0.92f),
                            scheme.background.copy(alpha = 0.96f)
                        )
                    )
                )
                .testTag("sadi_launch_animation_overlay")
        ) {
            Box(
                modifier = Modifier
                    .size(156.dp)
                    .graphicsLayer {
                        scaleX = ringScale.value
                        scaleY = ringScale.value
                        alpha = ((1.36f - ringScale.value) * 1.1f).coerceIn(0f, 0.42f)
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha.value
                }
            ) {
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = GoldBase.copy(alpha = 0.40f),
                            spotColor = scheme.primary.copy(alpha = 0.45f)
                        )
                        .clip(RoundedCornerShape(28.dp))
                        .drawWithContent {
                            drawContent()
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
                    shape = RoundedCornerShape(18.dp),
                    color = scheme.surface.copy(alpha = 0.72f),
                    tonalElevation = 0.dp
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
