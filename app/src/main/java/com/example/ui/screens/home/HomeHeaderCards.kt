package com.example.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.shadow
import com.example.data.content.IslamicQuotesData
import com.example.data.local.PrayerType
import com.example.data.repository.QadaSummary
import com.example.ui.components.GlossyButton
import com.example.ui.components.bounceClick
import com.example.ui.components.glassSurface
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.Emerald200
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald600
import com.example.ui.theme.Emerald700
import com.example.ui.theme.Emerald800
import com.example.ui.theme.Emerald900
import com.example.ui.theme.GoldBase
import com.example.ui.theme.GoldDark
import com.example.ui.theme.GoldLight
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.StatusMissedLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.DailySolarAndPrayerSchedule
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.util.TripleCalendarDate
import com.saiddeveloper660.sadi.R
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SlimQuranHadithBanner(
    bookmarkedIds: Set<String>,
    onToggleBookmark: (String) -> Unit,
    onOpenNotificationsFeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val quotes = IslamicQuotesData.homeBannerQuotes
    val pagerState = rememberPagerState(pageCount = { quotes.size })

    LaunchedEffect(pagerState) {
        while (true) {
            delay(5500L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % quotes.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 7.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = Emerald700.copy(alpha = 0.25f),
                spotColor = Emerald800.copy(alpha = 0.30f)
            )
            .testTag("home_quote_banner"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clickable(onClick = onOpenNotificationsFeed)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val item = quotes[page]
                val drawableRes = if (page % 2 == 0) {
                    R.drawable.img_quran_banner
                } else {
                    R.drawable.img_quote_card_bg
                }
                val bookmarkKey = "quote:${item.id}"
                val isSaved = bookmarkKey in bookmarkedIds

                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = drawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE6062C22),
                                        Color(0xBF0B4333),
                                        Color(0x99062C22)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = GoldBase.copy(alpha = 0.25f),
                                border = BorderStroke(0.5.dp, GoldBase.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "${item.badgeBangla} • ${item.referenceBangla}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDE68A),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }

                            IconButton(
                                onClick = { onToggleBookmark(bookmarkKey) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                    contentDescription = "বুকমার্ক",
                                    tint = Color(0xFFFDE68A),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = item.arabicText,
                            fontFamily = NotoNaskhArabicFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = item.banglaText,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE2F5EE),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // Bottom subtle pager dots
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(quotes.size) { index ->
                    val active = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 14.dp else 5.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(if (active) GoldBase else Color.White.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
fun HomeSolarAndTripleCalendarHeaderCard(
    tripleDate: TripleCalendarDate,
    schedule: DailySolarAndPrayerSchedule,
    useBangla: Boolean,
    onOpenPrayerTimes: () -> Unit,
    modifier: Modifier = Modifier,
    isAutoLocation: Boolean = false
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .glassSurface(
                shape = RoundedCornerShape(18.dp),
                tintColor = MaterialTheme.colorScheme.primaryContainer,
                shadowElevation = 6.dp,
                glassAlpha = 0.86f
            )
            .bounceClick(scaleDown = 0.985f)
            .clickable(onClick = onOpenPrayerTimes)
            .testTag("home_triple_calendar_card")
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Compact City + Weekday Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = schedule.cityName,
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isAutoLocation) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = strings.autoBadgeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "${tripleDate.banglaWeekday} • ${tripleDate.arabicWeekday}",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Compact Triple Calendar Strip (English, Bengali, Hijri)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.76f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    CalendarRowBadge("English", tripleDate.englishWithWeekday, MaterialTheme.colorScheme.onSurface)
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    )
                    CalendarRowBadge("বাংলা", tripleDate.bengaliWithWeekday, MaterialTheme.colorScheme.primary)
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    )
                    CalendarRowBadge(
                        "Hijri",
                        "${tripleDate.hijriBanglaFormatted} • ${tripleDate.hijriArabicFormatted}",
                        MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Compact Dynamic Sun & Moon Arc + Active Prayer Countdown
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_sun_prayer_progress_box")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val activeLabel = schedule.currentPrayer?.let {
                                "${strings.currentPrayerPrefix}: ${it.banglaName}"
                            } ?: "${strings.nextPrayerPrefix}: ${schedule.nextPrayer.banglaName}"
                            Text(
                                text = activeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = schedule.sunElevationLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Remaining Time & Percentage Pill
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                val pctText = "${BanglaUtil.toBangla(schedule.activeRemainingPercent, useBangla)}% ${strings.remainingPercentSuffix}"
                                Text(
                                    text = pctText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = schedule.activeCountdownFormatted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.5.sp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }

                    // Dynamic Animated Sun & Moon Arc
                    SolarPositionArc(
                        sunProgress = schedule.sunProgressFraction,
                        moonProgress = schedule.moonProgressFraction,
                        isDaytime = schedule.isDaytime,
                        sunriseText = PrayerTimeUtil.formatTime12Hour(schedule.sunrise, useBangla),
                        sunsetText = PrayerTimeUtil.formatTime12Hour(schedule.sunset, useBangla),
                        compact = true
                    )

                    val animatedProgress by animateFloatAsState(
                        targetValue = (schedule.activeRemainingPercent / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(700),
                        label = "active_prayer_pct"
                    )
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = GoldBase,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            // Compact 5 Daily Prayers Strip with Time + Remaining %
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                schedule.slots.forEach { slot ->
                    val isCurrent = slot.isCurrent
                    val bgColor = when {
                        isCurrent -> MaterialTheme.colorScheme.primary
                        slot.isPassed -> MaterialTheme.colorScheme.surface.copy(alpha = 0.52f)
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    }
                    val textColor = if (isCurrent) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    val subTextColor = if (isCurrent) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bgColor,
                        border = if (isCurrent) BorderStroke(1.2.dp, GoldBase) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = slot.labelBangla,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = textColor,
                                maxLines = 1
                            )
                            Text(
                                text = slot.formattedStart.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = textColor,
                                maxLines = 1
                            )
                            Text(
                                text = "${BanglaUtil.toBangla(slot.remainingPercent, useBangla)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) Color(0xFFFDE68A) else subTextColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SolarPositionArc(
    sunProgress: Float,
    isDaytime: Boolean,
    sunriseText: String,
    sunsetText: String,
    modifier: Modifier = Modifier,
    moonProgress: Float = 0.5f,
    compact: Boolean = false
) {
    val arcTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val arcActiveColor = GoldBase
    val nightAccentColor = Color(0xFF60A5FA)
    val primaryColor = MaterialTheme.colorScheme.primary

    // Smooth launch entrance animation: Sun & Moon glide smoothly into their current positions on app open
    var hasAppeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        hasAppeared = true
    }

    val targetSun = if (hasAppeared) {
        if (isDaytime) sunProgress.coerceIn(0f, 1f) else 1f
    } else 0f

    val targetMoon = if (hasAppeared) {
        if (!isDaytime) moonProgress.coerceIn(0f, 1f) else 0.06f
    } else 0f

    val animatedSunProgress by animateFloatAsState(
        targetValue = targetSun,
        animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
        label = "sun_arc_entrance"
    )
    val animatedMoonProgress by animateFloatAsState(
        targetValue = targetMoon,
        animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
        label = "moon_arc_entrance"
    )

    // Continuous living motion: pulsing celestial aura, rotating sun rays, twinkling stars
    val infiniteTransition = rememberInfiniteTransition(label = "celestial_live_motion")
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_pulse"
    )
    val sunRayRotationDeg by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sun_ray_rotation"
    )
    val starTwinkle by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "star_twinkle"
    )

    val arcContainerHeight = if (compact) 48.dp else 64.dp

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(arcContainerHeight)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padX = 22.dp.toPx()
                val horizonY = size.height - 9.dp.toPx()
                val arcWidth = (size.width - padX * 2f).coerceAtLeast(40f)
                val radius = arcWidth / 2f
                val arcHeight = (horizonY - 10.dp.toPx()).coerceAtLeast(20f)
                val topLeft = Offset(padX, horizonY - arcHeight)
                val ovalSize = Size(arcWidth, arcHeight * 2f)

                // Subtle sky dome fill
                drawArc(
                    brush = Brush.verticalGradient(
                        colors = if (isDaytime) {
                            listOf(GoldBase.copy(alpha = 0.14f), Color.Transparent)
                        } else {
                            listOf(nightAccentColor.copy(alpha = 0.14f), Color.Transparent)
                        },
                        startY = horizonY - arcHeight,
                        endY = horizonY
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = topLeft,
                    size = ovalSize
                )

                // Horizon baseline
                drawLine(
                    color = arcTrackColor,
                    start = Offset(padX - 6.dp.toPx(), horizonY),
                    end = Offset(size.width - padX + 6.dp.toPx(), horizonY),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
                )

                // Full celestial arch track
                drawArc(
                    color = arcTrackColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = ovalSize,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Twinkling stars in night sky
                if (!isDaytime) {
                    val starCoords = listOf(
                        Triple(0.24f, 0.34f, 1.0f),
                        Triple(0.50f, 0.18f, 0.7f),
                        Triple(0.76f, 0.36f, 0.9f)
                    )
                    starCoords.forEachIndexed { idx, (xf, yf, phaseScale) ->
                        val alpha = if (idx % 2 == 0) starTwinkle else (1.25f - starTwinkle).coerceIn(0.2f, 1f)
                        drawCircle(
                            color = Color(0xFFBAE6FD).copy(alpha = alpha * phaseScale),
                            radius = 1.6.dp.toPx(),
                            center = Offset(size.width * xf, horizonY - arcHeight * (1f - yf))
                        )
                    }
                }

                // Active celestial sweep along arch
                val activeProgress = if (isDaytime) animatedSunProgress else animatedMoonProgress
                drawArc(
                    color = if (isDaytime) arcActiveColor else nightAccentColor.copy(alpha = 0.78f),
                    startAngle = 180f,
                    sweepAngle = 180f * activeProgress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = topLeft,
                    size = ovalSize,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Helper lambda for point along arch
                fun pointOnArc(progress: Float): Offset {
                    val clamped = progress.coerceIn(0f, 1f)
                    val angleRad = PI * (1.0 - clamped.toDouble())
                    val x = padX + radius + (radius * cos(angleRad)).toFloat()
                    val y = horizonY - (arcHeight * sin(angleRad)).toFloat()
                    return Offset(x, y)
                }

                if (isDaytime) {
                    // Subtle resting crescent Moon near horizon start (smoothly animated)
                    val moonRest = Offset(
                        x = padX + 4.dp.toPx() + (1f - animatedMoonProgress.coerceIn(0f, 1f)) * 0f,
                        y = horizonY - 2.dp.toPx() * animatedMoonProgress
                    )
                    drawCrescentMoon(
                        center = moonRest,
                        radius = 4.2.dp.toPx(),
                        color = primaryColor.copy(alpha = 0.45f)
                    )

                    // Active Sun with pulsing halo + rotating rays
                    val sunCenter = pointOnArc(animatedSunProgress)
                    drawCircle(
                        color = Color(0xFFF59E0B).copy(alpha = 0.22f),
                        radius = 11.dp.toPx() * haloPulse,
                        center = sunCenter
                    )
                    val rayInner = 7.2.dp.toPx()
                    val rayOuter = 9.6.dp.toPx()
                    for (i in 0 until 8) {
                        val rad = Math.toRadians((sunRayRotationDeg + i * 45f).toDouble())
                        drawLine(
                            color = Color(0xFFF59E0B).copy(alpha = 0.85f),
                            start = Offset(
                                sunCenter.x + (rayInner * cos(rad)).toFloat(),
                                sunCenter.y + (rayInner * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                sunCenter.x + (rayOuter * cos(rad)).toFloat(),
                                sunCenter.y + (rayOuter * sin(rad)).toFloat()
                            ),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(
                        color = Color(0xFFF59E0B),
                        radius = 5.6.dp.toPx(),
                        center = sunCenter
                    )
                    drawCircle(
                        color = Color(0xFFFEF08A),
                        radius = 2.8.dp.toPx(),
                        center = Offset(sunCenter.x - 1.dp.toPx(), sunCenter.y - 1.dp.toPx())
                    )
                } else {
                    // Dimmed resting Sun at sunset edge
                    val sunRest = Offset(
                        x = size.width - padX - 4.dp.toPx(),
                        y = horizonY - 1.dp.toPx()
                    )
                    drawCircle(
                        color = GoldBase.copy(alpha = 0.35f),
                        radius = 4.dp.toPx(),
                        center = sunRest
                    )

                    // Active Moon sweeping smoothly along night arch with pulsing glow
                    val moonCenter = pointOnArc(animatedMoonProgress)
                    drawCircle(
                        color = nightAccentColor.copy(alpha = 0.24f),
                        radius = 11.dp.toPx() * haloPulse,
                        center = moonCenter
                    )
                    drawCrescentMoon(
                        center = moonCenter,
                        radius = 6.2.dp.toPx(),
                        color = Color(0xFFFDE68A)
                    )
                }
            }
        }

        val strings = LocalAppStrings.current
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(imageVector = Icons.Default.WbSunny, contentDescription = null, tint = GoldDark, modifier = Modifier.size(11.dp))
                Text(
                    text = "${strings.sunrisePrefix}: $sunriseText",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(imageVector = Icons.Default.NightsStay, contentDescription = null, tint = primaryColor, modifier = Modifier.size(11.dp))
                Text(
                    text = "${strings.sunsetPrefix}: $sunsetText",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Draws a razor-sharp geometric crescent moon using two cubic arcs (no background cutout needed).
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCrescentMoon(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        val top = Offset(center.x + radius * 0.18f, center.y - radius)
        val bottom = Offset(center.x + radius * 0.18f, center.y + radius)
        moveTo(top.x, top.y)
        // Outer left-curving crescent arc
        cubicTo(
            center.x - radius * 1.05f, center.y - radius * 0.72f,
            center.x - radius * 1.05f, center.y + radius * 0.72f,
            bottom.x, bottom.y
        )
        // Inner concave return arc
        cubicTo(
            center.x - radius * 0.25f, center.y + radius * 0.45f,
            center.x - radius * 0.25f, center.y - radius * 0.45f,
            top.x, top.y
        )
        close()
    }
    drawPath(path = path, color = color)
}

@Composable
fun ProminentQadaHeroCard(
    qadaSummary: QadaSummary,
    useBangla: Boolean,
    onOpenQadaLedger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val hasOutstanding = qadaSummary.totalOutstanding > 0
    val cardGradient = if (hasOutstanding) {
        Brush.linearGradient(colors = listOf(Emerald800, Emerald700, Emerald900))
    } else {
        Brush.linearGradient(colors = listOf(Emerald700, Emerald600, Emerald800))
    }
    val borderColor = if (hasOutstanding) {
        GoldBase.copy(alpha = 0.65f)
    } else {
        Emerald400.copy(alpha = 0.5f)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Emerald700.copy(alpha = 0.28f),
                spotColor = Emerald900.copy(alpha = 0.35f)
            )
            .clickable(onClick = onOpenQadaLedger)
            .testTag("home_qada_prominent_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Emerald800),
        border = BorderStroke(1.5.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardGradient)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = if (hasOutstanding) GoldLight else Emerald200,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = strings.qadaTrackerTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (hasOutstanding)
                                "${strings.qadaRemainingPrefix}: ${BanglaUtil.toBangla(qadaSummary.totalOutstanding, useBangla)} • ${strings.qadaCompletedPrefix}: ${BanglaUtil.toBangla(qadaSummary.totalCompleted, useBangla)}"
                            else
                                "${strings.qadaAllClearPrefix} • ${strings.qadaCompletedPrefix}: ${BanglaUtil.toBangla(qadaSummary.totalCompleted, useBangla)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasOutstanding) GoldLight else Emerald200,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (hasOutstanding) Color(0xFF991B1B).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(
                        1.dp,
                        if (hasOutstanding) Color(0xFFFCA5A5).copy(alpha = 0.55f) else Emerald200.copy(alpha = 0.5f)
                    )
                ) {
                    Text(
                        text = BanglaUtil.toBangla(qadaSummary.totalOutstanding, useBangla),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (hasOutstanding) Color.White else Emerald200,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // 5-waqt breakdown chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val perPrayer: List<Pair<String, Int>> = listOf(
                    PrayerType.FAJR.banglaName to (qadaSummary.outstandingByPrayer[PrayerType.FAJR] ?: 0),
                    PrayerType.DHUHR.banglaName to (qadaSummary.outstandingByPrayer[PrayerType.DHUHR] ?: 0),
                    PrayerType.ASR.banglaName to (qadaSummary.outstandingByPrayer[PrayerType.ASR] ?: 0),
                    PrayerType.MAGHRIB.banglaName to (qadaSummary.outstandingByPrayer[PrayerType.MAGHRIB] ?: 0),
                    PrayerType.ISHA.banglaName to (qadaSummary.outstandingByPrayer[PrayerType.ISHA] ?: 0)
                )
                perPrayer.forEach { (name, count) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Text(
                                text = BanglaUtil.toBangla(count, useBangla),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (count > 0) StatusMissedLight else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            GlossyButton(
                onClick = onOpenQadaLedger,
                shape = RoundedCornerShape(12.dp),
                containerColor = if (hasOutstanding) GoldBase else Color.White.copy(alpha = 0.95f),
                contentColor = if (hasOutstanding) Color(0xFF1A1402) else Emerald900,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_open_qada_ledger_button")
            ) {
                Icon(imageVector = Icons.Default.Mosque, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.qadaManageCta, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun BecomeCompanionBannerCard(
    onNavigateToDeveloperGift: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "home_companion_banner_card"
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Emerald700.copy(alpha = 0.25f),
                spotColor = Emerald900.copy(alpha = 0.34f)
            )
            .clickable(onClick = onNavigateToDeveloperGift)
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, GoldBase.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_companion_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC063729),
                                Color(0xE6042219)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GoldBase.copy(alpha = 0.25f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "সাদির সাথী হোন (Become Sadi's Companion)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "সদকায়ে জারিয়াহ ও বিজ্ঞাপনমুক্ত দ্বীনি প্রচেষ্টার অংশ হোন",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFDE68A)
                        )
                    }
                }

                Text(
                    text = "সাদি সম্পূর্ণ বিনামূল্যে সবার জন্য উন্মুক্ত। আপনার সামান্য ভালোবাসা, দোয়া এবং স্বেচ্ছা সহযোগিতা অ্যাপটির মানোন্নয়নে শক্তি জোগাবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFDCEEE6),
                    lineHeight = 18.sp
                )

                GlossyButton(
                    onClick = onNavigateToDeveloperGift,
                    shape = RoundedCornerShape(12.dp),
                    containerColor = GoldBase,
                    contentColor = Color(0xFF1A1402),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTag}_cta")
                ) {
                    Text(
                        text = "সহযোগিতা ও হাদিয়া পেজে যান",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarRowBadge(
    badge: String,
    text: String,
    textColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(5.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
