package com.example.ui.screens.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.PrayerStatus
import com.example.data.local.PrayerType
import androidx.compose.foundation.layout.PaddingValues
import com.example.ui.components.GlassCard
import com.example.ui.components.GlossyButton
import com.example.ui.components.GoldenCelebrationOverlay
import com.example.ui.components.GoldenMarkBadge
import com.example.ui.components.PrayerStatusChip
import com.example.ui.components.SadiHomeTopBar
import com.example.ui.components.StylishIconBox
import com.example.ui.components.rememberEdgeLightSweepAngle
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.GoldDark
import com.example.ui.theme.StatusMissedLight
import com.example.ui.theme.StatusPerformedLight
import com.example.ui.theme.StatusQadaLight
import com.example.ui.util.BanglaUtil
import com.example.ui.util.CalendarUtil
import com.example.ui.util.PrayerTimeUtil
import com.example.ui.util.WorshipRatingCalculator
import com.example.ui.viewmodels.MainViewModel
import com.example.ui.viewmodels.PrayerViewModel
import com.example.ui.viewmodels.QadaViewModel
import com.example.ui.viewmodels.ReportsViewModel
import com.example.ui.viewmodels.TasbihViewModel
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

@Composable
fun HomeScreen(
    mainViewModel: MainViewModel,
    prayerViewModel: PrayerViewModel,
    qadaViewModel: QadaViewModel,
    tasbihViewModel: TasbihViewModel,
    reportsViewModel: ReportsViewModel,
    onNavigateToPrayers: () -> Unit,
    onNavigateToQada: () -> Unit,
    onNavigateToTasbih: () -> Unit,
    onNavigateToDiary: () -> Unit,
    onNavigateToStatsDashboard: () -> Unit,
    onNavigateToQibla: () -> Unit,
    onNavigateToPrayerTimes: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToAllFeatures: () -> Unit,
    onNavigateToZakat: () -> Unit,
    onNavigateToQuran: () -> Unit,
    onNavigateToDeveloperGift: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    userPhotoUrl: String? = null,
    userDisplayName: String? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
    val hasShownGoldenGreeting by mainViewModel.hasShownGoldenGreetingThisSession.collectAsStateWithLifecycle()
    var nowDateTime by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowDateTime = LocalDateTime.now()
        }
    }

    val todayDate = nowDateTime.toLocalDate()
    val todaySummary by prayerViewModel.dayPrayerSummary.collectAsStateWithLifecycle()
    val qadaSummary by qadaViewModel.qadaSummary.collectAsStateWithLifecycle()
    val tasbihCount by tasbihViewModel.count.collectAsStateWithLifecycle()
    val tasbihTarget by tasbihViewModel.target.collectAsStateWithLifecycle()
    val currentDhikr by tasbihViewModel.currentDhikr.collectAsStateWithLifecycle()
    val dashboard by reportsViewModel.statsDashboard.collectAsStateWithLifecycle()
    val dhikrSessionsCount by reportsViewModel.dhikrSessionsCount.collectAsStateWithLifecycle()
    val diaryEntriesCount by reportsViewModel.diaryEntriesCount.collectAsStateWithLifecycle()

    val worshipRating = remember(
        dashboard,
        prefs.practiceTrackerDate,
        prefs.completedPracticeIds,
        dhikrSessionsCount,
        diaryEntriesCount
    ) {
        WorshipRatingCalculator.calculate(
            dashboard = dashboard,
            prefs = prefs,
            dhikrSessionsCount = dhikrSessionsCount,
            diaryEntriesCount = diaryEntriesCount
        )
    }

    var showGoldenCelebration by remember { mutableStateOf(false) }
    LaunchedEffect(worshipRating.isTopGoldenCelebration, hasShownGoldenGreeting) {
        if (worshipRating.isTopGoldenCelebration && !hasShownGoldenGreeting) {
            showGoldenCelebration = true
            delay(3800L)
            showGoldenCelebration = false
            mainViewModel.markGoldenGreetingShown()
        }
    }

    val useBangla = prefs.useBanglaNumerals
    val tripleDate = remember(todayDate, prefs.hijriDayOffset, useBangla) {
        CalendarUtil.getTripleCalendarDate(
            date = todayDate,
            hijriOffsetDays = prefs.hijriDayOffset,
            useBanglaNumerals = useBangla
        )
    }
    val prayerSchedule = remember(
        nowDateTime,
        prefs.latitude,
        prefs.longitude,
        prefs.selectedCityName,
        prefs.useHanafiAsr,
        useBangla
    ) {
        PrayerTimeUtil.computeSchedule(
            now = nowDateTime,
            latitude = prefs.latitude,
            longitude = prefs.longitude,
            cityName = prefs.selectedCityName,
            useHanafiAsr = prefs.useHanafiAsr,
            useBanglaNumerals = useBangla
        )
    }

    val effectiveName = prefs.customProfileName.ifBlank { userDisplayName ?: strings.defaultUserName }
    val effectiveBio = prefs.customProfileBio.ifBlank { strings.defaultUserBio }
    val effectivePhoto = remember(prefs.customProfilePhotoPath, userPhotoUrl) {
        val localPath = prefs.customProfilePhotoPath
        if (localPath.isNotBlank() && File(localPath).exists()) {
            "file://$localPath"
        } else {
            userPhotoUrl
        }
    }

    val systemDark = isSystemInDarkTheme()
    val isDarkMode = when (prefs.darkModeOption) {
        "LIGHT" -> false
        "DARK" -> true
        else -> systemDark
    }
    val sweepAngle = rememberEdgeLightSweepAngle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            SadiHomeTopBar(
                displayName = effectiveName,
                bio = effectiveBio,
                photoSource = effectivePhoto,
                onEditProfile = { name, bio, photoPath ->
                    mainViewModel.updateCustomProfile(name, bio, photoPath)
                },
                onNotificationsClick = onNavigateToNotifications,
                onLockClick = if (prefs.isAppLockEnabled) { { mainViewModel.lock() } } else null,
                isDarkMode = isDarkMode,
                onToggleDayNight = { mainViewModel.toggleDayNightMode(isDarkMode) }
            )

            // Prominent Corner Golden Mark badge for high-rated worshippers
            if (worshipRating.hasGoldenMark) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    GoldenMarkBadge(
                        label = strings.goldenMarkBadge,
                        ratingText = String.format(Locale.US, "%.1f", worshipRating.starsOutOfFive),
                        onClick = onNavigateToProfile,
                        modifier = Modifier.testTag("home_golden_mark_badge")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .testTag("home_lazy_list"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Slim Top Banner featuring Quran & Hadith Quotes with Attractive Imagery
                item(key = "home_quote_banner") {
                    Spacer(modifier = Modifier.height(4.dp))
                    SlimQuranHadithBanner(
                        bookmarkedIds = prefs.bookmarkedItemIds,
                        onToggleBookmark = { mainViewModel.toggleBookmark(it) },
                        onOpenNotificationsFeed = onNavigateToNotifications
                    )
                }

                // 2. Triple Calendar + Weekday + Sun Position + 5 Prayer Times + Remaining % Header
                item(key = "home_header_calendar") {
                    HomeSolarAndTripleCalendarHeaderCard(
                        tripleDate = tripleDate,
                        schedule = prayerSchedule,
                        useBangla = useBangla,
                        isAutoLocation = prefs.autoLocationEnabled,
                        onOpenPrayerTimes = onNavigateToPrayerTimes
                    )
                }

                // 3. Prominent Qada (Missed Prayer) Hero Card
                item(key = "home_qada_prominent") {
                    ProminentQadaHeroCard(
                        qadaSummary = qadaSummary,
                        useBangla = useBangla,
                        onOpenQadaLedger = onNavigateToQada
                    )
                }

                // 4. Quick Companion Action Strip (Qibla, Quran, Zakat, All Features)
                item(key = "home_quick_companion_strip") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeQuickChipTile(
                            title = strings.quickQibla,
                            icon = Icons.Default.Explore,
                            accentColor = Color(0xFF0284C7),
                            sweepAngleDeg = sweepAngle,
                            onClick = onNavigateToQibla,
                            testTag = "home_quick_qibla",
                            modifier = Modifier.weight(1f)
                        )
                        HomeQuickChipTile(
                            title = strings.quickQuran,
                            icon = Icons.Default.MenuBook,
                            accentColor = Color(0xFF059669),
                            sweepAngleDeg = sweepAngle,
                            onClick = onNavigateToQuran,
                            testTag = "home_quick_quran",
                            modifier = Modifier.weight(1f)
                        )
                        HomeQuickChipTile(
                            title = strings.quickZakat,
                            icon = Icons.Default.Calculate,
                            accentColor = GoldDark,
                            sweepAngleDeg = sweepAngle,
                            onClick = onNavigateToZakat,
                            testTag = "home_quick_zakat",
                            modifier = Modifier.weight(1f)
                        )
                        HomeQuickChipTile(
                            title = strings.quickAllFeatures,
                            icon = Icons.Default.Apps,
                            accentColor = MaterialTheme.colorScheme.primary,
                            sweepAngleDeg = sweepAngle,
                            onClick = onNavigateToAllFeatures,
                            testTag = "home_quick_all_features",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

            // 5. Total Prayer Statistics Card
            item(key = "home_total_prayer_stats") {
                val allStats = dashboard.allTime
                val pctText = allStats.overallCompletionPercentage?.let {
                    "${BanglaUtil.toBangla(String.format(Locale.US, "%.1f", it), useBangla)}%"
                } ?: "—"

                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_total_stats_card"),
                    shape = RoundedCornerShape(22.dp),
                    onClick = onNavigateToStatsDashboard
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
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
                                        .size(38.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Assessment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = strings.totalStatsTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = strings.totalStatsSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = pctText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = strings.viewDetails,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            HomeStatColumn(
                                label = strings.statRecorded,
                                value = BanglaUtil.toBangla(allStats.totalRecorded, useBangla),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            HomeStatColumn(
                                label = strings.statOnTime,
                                value = BanglaUtil.toBangla(allStats.performedOnTime, useBangla),
                                color = StatusPerformedLight,
                                modifier = Modifier.weight(1f)
                            )
                            HomeStatColumn(
                                label = strings.statQadaDone,
                                value = BanglaUtil.toBangla(allStats.completedQaza, useBangla),
                                color = StatusQadaLight,
                                modifier = Modifier.weight(1f)
                            )
                            HomeStatColumn(
                                label = strings.statQadaLeft,
                                value = BanglaUtil.toBangla(allStats.remainingQaza, useBangla),
                                color = StatusMissedLight,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 6. Today's Obligatory Prayers Card
            item(key = "home_today_prayers") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = strings.todayPrayersTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${BanglaUtil.toBangla(todaySummary.totalRecorded, useBangla)}${strings.todayRecordedSuffix}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = onNavigateToPrayers,
                                modifier = Modifier.testTag("home_view_all_prayers_button")
                            ) {
                                Text(strings.viewDetails)
                            }
                        }

                        val recordedCount = todaySummary.totalRecorded
                        val targetProgress = (recordedCount / 5f).coerceIn(0f, 1f)
                        val animatedProgress by animateFloatAsState(
                            targetValue = targetProgress,
                            animationSpec = tween(durationMillis = 650),
                            label = "today_prayer_progress"
                        )
                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        PrayerType.entries.forEach { prayer ->
                            val record = when (prayer) {
                                PrayerType.FAJR -> todaySummary.fajr
                                PrayerType.DHUHR -> todaySummary.dhuhr
                                PrayerType.ASR -> todaySummary.asr
                                PrayerType.MAGHRIB -> todaySummary.maghrib
                                PrayerType.ISHA -> todaySummary.isha
                            }
                            val status = PrayerStatus.fromName(record?.status)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onNavigateToPrayers() }
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = BanglaUtil.toBangla(prayer.orderIndex, useBangla),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = prayer.banglaName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${prayer.arabicName} • ${BanglaUtil.toBangla(prayer.fardRakat, useBangla)} রাকাত ফরজ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                PrayerStatusChip(status = status)
                            }
                        }
                    }
                }
            }

            // 7. Quick Tasbih Card
            item(key = "home_quick_tasbih") {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = strings.quickTasbihTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = onNavigateToTasbih,
                                modifier = Modifier.testTag("home_tasbih_full_button")
                            ) {
                                Text(strings.fullTasbih)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = currentDhikr.nameBangla,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = currentDhikr.textArabic,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (tasbihTarget > 0)
                                        "${strings.targetPrefix}: ${BanglaUtil.toBangla(tasbihTarget, useBangla)}"
                                    else strings.infiniteCount,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            GlossyButton(
                                onClick = {
                                    tasbihViewModel.increment(
                                        vibrationEnabled = prefs.vibrationEnabled,
                                        soundEnabled = prefs.soundEnabled
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("home_quick_tasbih_tap_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TouchApp,
                                        contentDescription = "জিকির গণনা"
                                    )
                                    Text(
                                        text = BanglaUtil.toBangla(tasbihCount, useBangla),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 8. Quick Diary Shortcut Card
            item(key = "home_diary_shortcut") {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_diary_shortcut_card"),
                    shape = RoundedCornerShape(22.dp),
                    onClick = onNavigateToDiary
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            StylishIconBox(
                                icon = Icons.Default.Book,
                                contentDescription = null,
                                accentColor = MaterialTheme.colorScheme.primary,
                                sweepAngleDeg = sweepAngle,
                                boxSize = 44.dp,
                                iconSize = 22.dp,
                                cornerRadius = 14.dp
                            )
                            Column {
                                Text(
                                    text = strings.dailyDiaryTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.dailyDiarySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = strings.dailyDiaryTitle,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 9. Become Sadi's Companion Native Promotional Card (At Bottom of Home -> DeveloperGift)
            item(key = "home_companion_banner") {
                BecomeCompanionBannerCard(
                    onNavigateToDeveloperGift = onNavigateToDeveloperGift,
                    testTag = "home_companion_banner_card"
                )
            }

            // Helpful information footer
            item(key = "home_footer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.homeFooterNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
        }

        GoldenCelebrationOverlay(
            visible = showGoldenCelebration,
            title = strings.goldenCelebrationTitle,
            body = strings.goldenCelebrationBody,
            ratingText = String.format(Locale.US, "%.1f", worshipRating.starsOutOfFive),
            onDismiss = {
                showGoldenCelebration = false
                mainViewModel.markGoldenGreetingShown()
            }
        )
    }
}

@Composable
private fun HomeQuickChipTile(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    sweepAngleDeg: Float,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassCard(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 0.dp,
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            StylishIconBox(
                icon = icon,
                contentDescription = title,
                accentColor = accentColor,
                sweepAngleDeg = sweepAngleDeg,
                boxSize = 42.dp,
                iconSize = 21.dp,
                cornerRadius = 13.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun HomeStatColumn(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
